package me.ankitgrai.kaizen.data.reel

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.widget.WidgetUpdater

class ReelAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val detectors = ReelDetectors()
    private val gate = SwipeGate()
    private val repository by lazy { ReelRepository(this) }
    private var appsListener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    override fun onServiceConnected() {
        if (appsListener == null) {
            appsListener = ScreenTimeSettings.registerReelAppsListener(this) {
                applyPackageFilter()
            }
        }
        ScreenTimeSettings(this).syncReelApps(
            ReelApps.installedChoices(this).map { it.packageName }.toSet(),
        )
        applyPackageFilter()
        WidgetUpdater.publishReel(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return
        val packageName = event.packageName?.toString() ?: return
        if (Log.isLoggable(TAG, Log.DEBUG)) logRawScroll(packageName, event)
        if (packageName !in ScreenTimeSettings.readReelApps(this)) return
        val className = event.className?.toString() ?: return
        val viewId = scrollViewId(event)
        val now = SystemClock.elapsedRealtime()
        val sample = ScrollSample(
            className = className,
            scrollDeltaX = event.scrollDeltaX,
            scrollDeltaY = event.scrollDeltaY,
            scrollY = event.scrollY,
            fromIndex = event.fromIndex,
            toIndex = event.toIndex,
            eventTimeMs = now,
            screenHeightPx = resources.displayMetrics.heightPixels,
            viewId = viewId,
        )
        val detector = detectors.forPackage(packageName) ?: return
        val counted = detector.isPlayerSwipe(sample) && gate.allow(packageName, now)
        if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "counted=$counted")
        if (!counted) return
        scope.launch {
            runCatching {
                if (packageName in ScreenTimeSettings.readReelApps(applicationContext)) {
                    repository.recordSwipe(packageName)
                    WidgetUpdater.publishReel(applicationContext)
                }
            }.onFailure { error ->
                Log.w(TAG, "Could not save a reel swipe", error)
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        appsListener?.let { ScreenTimeSettings.unregisterReelAppsListener(this, it) }
        appsListener = null
        WidgetUpdater.publishReel(this)
        scope.cancel()
        super.onDestroy()
    }

    private fun applyPackageFilter() {
        val info = serviceInfo ?: return
        val enabled = ScreenTimeSettings.readReelApps(this)
        info.eventTypes = AccessibilityEvent.TYPE_VIEW_SCROLLED
        info.packageNames = if (enabled.isEmpty()) {
            arrayOf(packageName)
        } else {
            enabled.toTypedArray()
        }
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
        info.flags = info.flags or
            AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
            AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
        info.notificationTimeout = 0
        serviceInfo = info
    }

    private fun scrollViewId(event: AccessibilityEvent): String? {
        val source = event.source ?: return null
        return try {
            source.viewIdResourceName
        } finally {
            @Suppress("DEPRECATION")
            source.recycle()
        }
    }

    /** Off unless enabled with: adb shell setprop log.tag.ReelCounter DEBUG */
    private fun logRawScroll(packageName: String, event: AccessibilityEvent) {
        Log.d(
            TAG,
            "scroll package=$packageName enabled=${packageName in ScreenTimeSettings.readReelApps(this)} " +
                "class=${event.className} id=${scrollViewId(event)} " +
                "dx=${event.scrollDeltaX} dy=${event.scrollDeltaY} y=${event.scrollY} " +
                "from=${event.fromIndex} to=${event.toIndex}",
        )
    }

    private companion object {
        const val TAG = "ReelCounter"
    }
}
