package me.ankitgrai.kaizen.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import me.ankitgrai.kaizen.ui.theme.ThemeMode
import me.ankitgrai.kaizen.ui.theme.ThemeSelection
import me.ankitgrai.kaizen.ui.theme.ThemeSettingsStore
import me.ankitgrai.kaizen.ui.theme.resolveKaizenColorScheme

internal data class WidgetTheme(
    val backgroundDay: Color,
    val backgroundNight: Color,
    val contentDay: Color,
    val contentNight: Color,
    val mutedDay: Color,
    val mutedNight: Color,
    val accent: Color,
) {
    val content: GlanceColorProvider
        get() = ColorProvider(day = contentDay, night = contentNight)

    val muted: GlanceColorProvider
        get() = ColorProvider(day = mutedDay, night = mutedNight)

    fun background(alpha: Float): GlanceColorProvider {
        val value = alpha.coerceIn(0f, 1f)
        return ColorProvider(
            day = backgroundDay.copy(alpha = value),
            night = backgroundNight.copy(alpha = value),
        )
    }
}

internal fun widgetTheme(
    context: Context,
    selection: ThemeSelection = ThemeSettingsStore.read(context),
): WidgetTheme {
    val systemDark = (context.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val light = resolveKaizenColorScheme(
        context = context,
        dark = false,
        themeId = selection.themeId,
        oled = false,
    )
    val dark = resolveKaizenColorScheme(
        context = context,
        dark = true,
        themeId = selection.themeId,
        oled = selection.oled,
    )
    val effectiveDark = when (selection.mode) {
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
        ThemeMode.System -> systemDark
    }
    return when (selection.mode) {
        ThemeMode.Light -> WidgetTheme(
            backgroundDay = light.background,
            backgroundNight = light.background,
            contentDay = light.onSurface,
            contentNight = light.onSurface,
            mutedDay = light.onSurfaceVariant,
            mutedNight = light.onSurfaceVariant,
            accent = light.primary,
        )
        ThemeMode.Dark -> WidgetTheme(
            backgroundDay = dark.background,
            backgroundNight = dark.background,
            contentDay = dark.onSurface,
            contentNight = dark.onSurface,
            mutedDay = dark.onSurfaceVariant,
            mutedNight = dark.onSurfaceVariant,
            accent = dark.primary,
        )
        ThemeMode.System -> WidgetTheme(
            backgroundDay = light.background,
            backgroundNight = dark.background,
            contentDay = light.onSurface,
            contentNight = dark.onSurface,
            mutedDay = light.onSurfaceVariant,
            mutedNight = dark.onSurfaceVariant,
            accent = if (effectiveDark) dark.primary else light.primary,
        )
    }
}
