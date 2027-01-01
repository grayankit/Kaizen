package me.ankitgrai.kaizen.ui.theme

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.core.content.edit
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.widget.WidgetUpdater

enum class ThemeMode(
    val storageKey: String,
    @StringRes val labelRes: Int,
) {
    System("system", R.string.theme_mode_system),
    Light("light", R.string.theme_mode_light),
    Dark("dark", R.string.theme_mode_dark);

    companion object {
        fun fromKey(key: String) = entries.firstOrNull { it.storageKey == key } ?: System
    }
}

data class ThemeSelection(
    val themeId: AppThemeId,
    val mode: ThemeMode,
    val oled: Boolean,
)

object ThemeSettingsStore {
    private var loaded = false
    private var selection by mutableStateOf(
        ThemeSelection(
            themeId = AppThemeId.Material,
            mode = ThemeMode.System,
            oled = false,
        )
    )

    fun read(context: Context): ThemeSelection {
        ensureLoaded(context)
        return selection
    }

    fun save(context: Context, value: ThemeSelection) {
        ensureLoaded(context)
        Snapshot.withMutableSnapshot { selection = value }
        prefs(context).edit {
            putString(KEY_THEME, value.themeId.storageKey)
            putString(KEY_MODE, value.mode.storageKey)
            putBoolean(KEY_OLED, value.oled)
        }
    }

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = prefs(context)
            val stored = ThemeSelection(
                themeId = AppThemeId.fromKey(
                    prefs.getString(KEY_THEME, AppThemeId.Material.storageKey).orEmpty()
                ),
                mode = ThemeMode.fromKey(
                    prefs.getString(KEY_MODE, ThemeMode.System.storageKey).orEmpty()
                ),
                oled = prefs.getBoolean(KEY_OLED, false),
            )
            Snapshot.withMutableSnapshot { selection = stored }
            loaded = true
        }
    }

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private const val PREFS_NAME = "kaizen_theme"
    private const val KEY_THEME = "theme"
    private const val KEY_MODE = "mode"
    private const val KEY_OLED = "oled"
}

class ThemeSettings(context: Context) {
    private val appContext = context.applicationContext
    private val initial = ThemeSettingsStore.read(appContext)

    var themeId by mutableStateOf(initial.themeId)
        private set

    var mode by mutableStateOf(initial.mode)
        private set

    var oled by mutableStateOf(initial.oled)
        private set

    fun selectTheme(theme: AppThemeId) {
        themeId = theme
        save()
    }

    fun selectMode(value: ThemeMode) {
        mode = value
        save()
    }

    fun selectOled(enabled: Boolean) {
        oled = enabled
        save()
    }

    fun syncFromStore() {
        val stored = ThemeSettingsStore.read(appContext)
        themeId = stored.themeId
        mode = stored.mode
        oled = stored.oled
    }

    private fun save() {
        ThemeSettingsStore.save(
            appContext,
            ThemeSelection(themeId = themeId, mode = mode, oled = oled),
        )
        WidgetUpdater.publishAppearance(appContext)
    }
}
