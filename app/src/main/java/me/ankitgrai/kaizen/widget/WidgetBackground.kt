package me.ankitgrai.kaizen.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.fillMaxSize

internal val widgetCornerRadius = 20.dp

@Composable
internal fun widgetOpacity(): Float {
    return WidgetSettings.opacityPercent.coerceIn(
        WidgetSettings.MIN_OPACITY_PERCENT,
        WidgetSettings.MAX_OPACITY_PERCENT,
    ) / 100f
}

// Android 12+ paints its own plate behind a widget unless a view is marked as
// the background. That plate would hide the wallpaper even when our fill is translucent.
internal fun GlanceModifier.widgetBackground(
    opacity: Float,
    theme: WidgetTheme,
): GlanceModifier =
    fillMaxSize()
        .appWidgetBackground()
        .background(theme.background(opacity))
        .cornerRadius(widgetCornerRadius)
