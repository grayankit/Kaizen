package me.ankitgrai.kaizen.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import me.ankitgrai.kaizen.AppGraph
import me.ankitgrai.kaizen.MainActivity
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.data.reel.ReelRepository
import me.ankitgrai.kaizen.domain.categorizeApp
import me.ankitgrai.kaizen.domain.formatGoalDuration
import me.ankitgrai.kaizen.settings.GoalAlertSettings
import me.ankitgrai.kaizen.settings.GoalSettings
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.ui.categoryDisplayName
import me.ankitgrai.kaizen.ui.goalDurationText

internal data class GoalAlertTrigger(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val textRes: Int,
    val titleArgs: List<Any> = emptyList(),
    val textArgs: List<Any> = emptyList(),
    val textQuantity: Int? = null,
)

/**
 * Works out which opt-in thresholds were crossed today.
 * Pure so the non-judgmental copy and threshold edges stay unit-tested.
 */
internal fun evaluateGoalAlerts(
    settings: GoalAlertSettings,
    todayMillis: Long,
    targetMillis: Long,
    reelCount: Int,
    categoryUsage: Map<String, Long>,
    categoryGoals: Map<String, Int>,
    durationText: (Long) -> String = ::formatGoalDuration,
): List<GoalAlertTrigger> {
    if (!settings.alertsEnabled) return emptyList()
    val triggers = buildList {
        if (settings.screenTimeAlert && targetMillis > 0L && todayMillis >= targetMillis) {
            add(
                GoalAlertTrigger(
                    key = "screen_time",
                    titleRes = R.string.alert_screen_time_title,
                    textRes = R.string.alert_screen_time_text,
                    textArgs = listOf(
                        durationText(todayMillis),
                        durationText(targetMillis),
                    ),
                )
            )
        }
        if (settings.reelAlert && settings.reelTargetSwipes > 0 &&
            reelCount >= settings.reelTargetSwipes
        ) {
            add(
                GoalAlertTrigger(
                    key = "reel_swipes",
                    titleRes = R.string.alert_reel_title,
                    textRes = R.plurals.alert_reel_text,
                    textArgs = listOf(reelCount, settings.reelTargetSwipes),
                    textQuantity = reelCount,
                )
            )
        }
        if (settings.categoryAlert) {
            categoryGoals.toSortedMap().forEach { (category, goalMinutes) ->
                val goalMillis = goalMinutes * 60_000L
                val usedMillis = categoryUsage[category] ?: 0L
                if (goalMillis > 0L && usedMillis >= goalMillis) {
                    add(
                        GoalAlertTrigger(
                            key = "category:$category",
                            titleRes = R.string.alert_category_title,
                            textRes = R.string.alert_category_text,
                            titleArgs = listOf(category),
                            textArgs = listOf(
                                category,
                                durationText(usedMillis),
                                durationText(goalMillis),
                            ),
                        )
                    )
                }
            }
        }
    }
    return triggers
}

object GoalAlertScheduler {
    private const val PERIODIC_WORK = "kaizen.goal.alerts.periodic"
    private const val CHECK_WORK = "kaizen.goal.alerts.check"

    fun sync(context: Context) {
        val appContext = context.applicationContext
        val settings = GoalSettings.readAlerts(appContext)
        val workManager = WorkManager.getInstance(appContext)
        if (!settings.alertsEnabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK)
            workManager.cancelUniqueWork(CHECK_WORK)
            return
        }
        val periodic = PeriodicWorkRequestBuilder<GoalAlertWorker>(
            30,
            TimeUnit.MINUTES,
        ).build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodic,
        )
        checkNow(appContext)
    }

    fun checkNow(context: Context) {
        val appContext = context.applicationContext
        if (!GoalSettings.readAlerts(appContext).alertsEnabled) return
        val request = OneTimeWorkRequestBuilder<GoalAlertWorker>().build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            CHECK_WORK,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}

class GoalAlertWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val appContext = applicationContext
        val settings = GoalSettings.readAlerts(appContext)
        if (!settings.alertsEnabled) return Result.success()
        if (!hasNotificationPermission(appContext)) return Result.success()
        val categoryGoals = GoalSettings.readCategoryGoals(appContext)
        val usageRepository = AppGraph.usageRepository(appContext)
        val todayMillis = if (usageRepository.hasUsageAccess()) {
            runCatching {
                usageRepository.refreshUsage(force = true, publishWidget = false)
                usageRepository.todayDeviceUsageMillis()
            }.getOrDefault(0L)
        } else {
            0L
        }
        val reelRepository = ReelRepository(appContext)
        val reelCount = runCatching {
            reelRepository.todayTotal(ScreenTimeSettings.readReelApps(appContext))
        }.getOrDefault(0)
        val categoryUsage = if (categoryGoals.isNotEmpty() && usageRepository.hasUsageAccess()) {
            runCatching {
                val overrides = AppGraph.categoryRepository(appContext).getAppCategoryOverrides()
                usageRepository.getTodayApps()
                    .groupBy { app ->
                        overrides[app.packageName]
                            ?: categorizeApp(app.packageName, app.appName)
                    }
                    .mapValues { (_, apps) -> apps.sumOf { it.totalTimeInForeground } }
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        val triggers = evaluateGoalAlerts(
            settings = settings,
            todayMillis = todayMillis,
            targetMillis = ScreenTimeSettings.readTargetMillis(appContext),
            reelCount = reelCount,
            categoryUsage = categoryUsage,
            categoryGoals = categoryGoals,
            durationText = { appContext.goalDurationText(it) },
        )
        val today = LocalDate.now().toString()
        triggers.forEach { trigger ->
            GoalAlertNotifier.notifyOnce(appContext, trigger, today)
        }
        return Result.success()
    }
}

object GoalAlertNotifier {
    private const val CHANNEL_ID = "kaizen_daily_goals"
    private const val LOG_PREFS = "kaizen_goal_alert_log"

    internal fun notifyOnce(
        context: Context,
        trigger: GoalAlertTrigger,
        today: String,
    ) {
        if (!hasNotificationPermission(context)) return
        val log = context.getSharedPreferences(LOG_PREFS, Context.MODE_PRIVATE)
        if (log.getString(trigger.key, null) == today) return
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val titleArgs = trigger.titleArgs.map { arg ->
            if (arg is String) context.categoryDisplayName(arg) else arg
        }
        val textArgs = trigger.textArgs.map { arg ->
            if (arg is String) context.categoryDisplayName(arg) else arg
        }
        val title = context.getString(trigger.titleRes, *titleArgs.toTypedArray())
        val text = trigger.textQuantity?.let { quantity ->
            context.resources.getQuantityString(
                trigger.textRes,
                quantity,
                *textArgs.toTypedArray(),
            )
        } ?: context.getString(trigger.textRes, *textArgs.toTypedArray())
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(notificationId(trigger.key), notification)
            log.edit().putString(trigger.key, today).apply()
        }
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_daily_goals),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_daily_goals_desc)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun notificationId(key: String): Int =
        (key.hashCode() and 0x7fffffff).let { if (it == 0) 1 else it }
}

fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}
