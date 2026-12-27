package me.ankitgrai.kaizen.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

const val CHART_MIN_NON_TEXT_CONTRAST = 3.0f
const val CHART_SELECTED_CONTRAST = 4.5f
const val HEATMAP_MIN_TEXT_CONTRAST = 4.5f

private val HeatmapMinContrast = floatArrayOf(3.0f, 3.7f, 4.5f, 5.4f, 6.4f)
private val HeatmapMix = floatArrayOf(0.42f, 0.58f, 0.74f, 0.88f, 1.0f)
private val HeatmapContentDark = Color.Black
private val HeatmapContentLight = Color.White

@Composable
fun chartSurfaceColor(strength: Float = 0.10f): Color =
    chartSurfaceColor(MaterialTheme.colorScheme, strength)

fun chartSurfaceColor(scheme: ColorScheme, strength: Float = 0.10f): Color {
    val background = scheme.background
    return if (background.luminance() < 0.5f) {
        // Pure black needs a stronger lift or the card disappears into the page.
        val amount = if (background.red + background.green + background.blue < 0.04f) {
            strength.coerceAtLeast(0.16f)
        } else {
            strength
        }
        lerp(background, Color.White, amount)
    } else {
        // Light pages need a subtle step away from pure white/cream so cards
        // stay visible without breaking the palette.
        val amount = (strength * 0.65f).coerceAtLeast(0.055f)
        lerp(background, scheme.onSurfaceVariant, amount)
    }
}

fun contrastRatio(first: Color, second: Color): Float {
    val lighter = max(first.luminance(), second.luminance())
    val darker = min(first.luminance(), second.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

fun ensureContrast(color: Color, background: Color, minRatio: Float): Color {
    if (contrastRatio(color, background) >= minRatio) return color
    val toward = if (background.luminance() < 0.5f) Color.White else Color.Black
    for (step in 1..20) {
        val candidate = lerp(color, toward, step / 20f)
        if (contrastRatio(candidate, background) >= minRatio) return candidate
    }
    return toward
}

fun chartSelectedColor(scheme: ColorScheme): Color {
    val card = chartSurfaceColor(scheme)
    return ensureContrast(scheme.primary, card, CHART_SELECTED_CONTRAST)
}

fun chartMutedColor(scheme: ColorScheme, selected: Boolean): Color {
    val card = chartSurfaceColor(scheme)
    if (selected) return chartSelectedColor(scheme)
    val base = lerp(card, scheme.onSurfaceVariant, 0.58f)
    return ensureContrast(base, card, CHART_MIN_NON_TEXT_CONTRAST)
}

fun chartAccentColor(scheme: ColorScheme, selected: Boolean): Color {
    val card = chartSurfaceColor(scheme)
    if (selected) return chartSelectedColor(scheme)
    val base = lerp(card, scheme.primary, 0.72f)
    return ensureContrast(base, card, CHART_MIN_NON_TEXT_CONTRAST)
}

fun chartUsageTrackColor(scheme: ColorScheme): Color {
    val card = chartSurfaceColor(scheme)
    val base = lerp(card, scheme.outline, 0.85f)
    return ensureContrast(base, card, CHART_MIN_NON_TEXT_CONTRAST)
}

fun appAccentColor(
    scheme: ColorScheme,
    seed: Color,
    minimum: Float = CHART_MIN_NON_TEXT_CONTRAST,
): Color = ensureContrast(seed, chartSurfaceColor(scheme), minimum)

fun ringTrackColor(scheme: ColorScheme): Color =
    lerp(scheme.background, scheme.primary, 0.24f)

fun ringProgressColor(scheme: ColorScheme, overTarget: Boolean): Color {
    val track = ringTrackColor(scheme)
    val base = if (overTarget) scheme.tertiary else scheme.primary
    val progress = ensureContrast(base, scheme.background, CHART_MIN_NON_TEXT_CONTRAST)
    // Keep the filled arc distinguishable from the tinted track.
    return ensureContrast(progress, track, CHART_MIN_NON_TEXT_CONTRAST)
}

fun heatmapFillColor(scheme: ColorScheme, level: Int): Color {
    val card = chartSurfaceColor(scheme)
    val index = level.coerceIn(0, 4)
    val base = lerp(card, scheme.primary, HeatmapMix[index])
    return ensureContrast(base, card, HeatmapMinContrast[index])
}

fun heatmapEmptyBorderColor(scheme: ColorScheme): Color {
    val card = chartSurfaceColor(scheme)
    val base = lerp(card, scheme.outline, 0.85f)
    return ensureContrast(base, card, CHART_MIN_NON_TEXT_CONTRAST)
}

fun heatmapContentColor(scheme: ColorScheme, level: Int): Color {
    val fill = heatmapFillColor(scheme, level)
    val light = contrastRatio(fill, HeatmapContentLight)
    val dark = contrastRatio(fill, HeatmapContentDark)
    return if (light >= dark) HeatmapContentLight else HeatmapContentDark
}

fun heatmapContrastRatio(scheme: ColorScheme, level: Int): Float =
    contrastRatio(heatmapFillColor(scheme, level), chartSurfaceColor(scheme))
