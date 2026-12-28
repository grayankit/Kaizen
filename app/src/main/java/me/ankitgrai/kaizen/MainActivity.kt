package me.ankitgrai.kaizen

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import me.ankitgrai.kaizen.alerts.GoalAlertScheduler
import me.ankitgrai.kaizen.navigation.AppNavigation
import me.ankitgrai.kaizen.navigation.ShortcutTarget
import me.ankitgrai.kaizen.settings.GoalSettings
import me.ankitgrai.kaizen.settings.GraphSettings
import me.ankitgrai.kaizen.settings.LocalGoalSettings
import me.ankitgrai.kaizen.settings.LocalGraphSettings
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.ui.theme.LocalThemeSettings
import me.ankitgrai.kaizen.ui.theme.ThemeSelection
import me.ankitgrai.kaizen.ui.theme.ThemeSettings
import me.ankitgrai.kaizen.ui.theme.ThemeSettingsStore
import me.ankitgrai.kaizen.ui.theme.splashThemeRes

class MainActivity : ComponentActivity() {
    private var requestedShortcut by mutableStateOf<ShortcutTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called BEFORE super.onCreate and setContent
        val initialSelection = ThemeSettingsStore.read(applicationContext)
        setTheme(splashThemeRes(initialSelection, resources.configuration))
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            requestedShortcut = shortcutTarget(intent)
        }
        GoalAlertScheduler.sync(applicationContext)

        setContent {
            val themeSettings = remember { ThemeSettings(this) }
            val screenTimeSettings = remember { ScreenTimeSettings(this) }
            val graphSettings = remember { GraphSettings(this) }
            val goalSettings = remember { GoalSettings(this) }
            val configuration = LocalConfiguration.current
            val splashSelection = ThemeSelection(
                themeId = themeSettings.themeId,
                mode = themeSettings.mode,
                oled = themeSettings.oled,
            )
            LaunchedEffect(splashSelection, configuration.uiMode) {
                persistSplashTheme(splashSelection, configuration)
            }
            CompositionLocalProvider(
                LocalThemeSettings provides themeSettings,
                LocalScreenTimeSettings provides screenTimeSettings,
                LocalGraphSettings provides graphSettings,
                LocalGoalSettings provides goalSettings,
            ) {
                KaizenTheme {
                    AppNavigation(
                        requestedShortcut = requestedShortcut,
                        onShortcutHandled = { requestedShortcut = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedShortcut = shortcutTarget(intent)
    }

    private fun persistSplashTheme(selection: ThemeSelection, configuration: Configuration) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val style = splashThemeRes(selection, configuration)
        runCatching { getSplashScreen().setSplashScreenTheme(style) }
            .onFailure { Log.w(TAG, "Could not persist splash theme", it) }
    }

    private fun shortcutTarget(intent: Intent?): ShortcutTarget? {
        return ShortcutTarget.fromKey(intent?.getStringExtra(EXTRA_SHORTCUT_DESTINATION))
    }

    companion object {
        const val EXTRA_SHORTCUT_DESTINATION =
            "me.ankitgrai.kaizen.extra.SHORTCUT_DESTINATION"
        private const val TAG = "MainActivity"
    }
}
