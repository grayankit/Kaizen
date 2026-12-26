package me.ankitgrai.kaizen

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import me.ankitgrai.kaizen.navigation.AppNavigation
import me.ankitgrai.kaizen.navigation.ShortcutTarget
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.ui.theme.LocalThemeSettings
import me.ankitgrai.kaizen.ui.theme.ThemeSettings

class MainActivity : ComponentActivity() {
    private var requestedShortcut by mutableStateOf<ShortcutTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called BEFORE super.onCreate and setContent
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            requestedShortcut = shortcutTarget(intent)
        }

        setContent {
            val themeSettings = remember { ThemeSettings(this) }
            val screenTimeSettings = remember { ScreenTimeSettings(this) }
            CompositionLocalProvider(
                LocalThemeSettings provides themeSettings,
                LocalScreenTimeSettings provides screenTimeSettings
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

    private fun shortcutTarget(intent: Intent?): ShortcutTarget? {
        return ShortcutTarget.fromKey(intent?.getStringExtra(EXTRA_SHORTCUT_DESTINATION))
    }

    companion object {
        const val EXTRA_SHORTCUT_DESTINATION =
            "me.ankitgrai.kaizen.extra.SHORTCUT_DESTINATION"
    }
}
