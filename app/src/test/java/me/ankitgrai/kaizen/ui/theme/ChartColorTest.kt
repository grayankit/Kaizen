package me.ankitgrai.kaizen.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import me.ankitgrai.kaizen.ui.mapping.appFallbackPalette
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartColorTest {
    private enum class Mode { Light, Dark, Oled }

    private fun resolved(themeId: AppThemeId, mode: Mode): ColorScheme {
        val raw = themeId.colorScheme(mode != Mode.Light)
        return when (mode) {
            Mode.Light -> applyKaizenLightSurfaceLift(raw)
            Mode.Dark -> applyKaizenDarkSurfaceLift(raw)
            Mode.Oled -> applyKaizenOledScheme(raw)
        }
    }

    private fun assertThemeColors(themeName: String, scheme: ColorScheme) {
        val card = chartSurfaceColor(scheme)
        val background = scheme.background

        assertTrue(
            "$themeName muted line contrast",
            contrastRatio(chartMutedColor(scheme, selected = false), card) >=
                CHART_MIN_NON_TEXT_CONTRAST,
        )
        assertTrue(
            "$themeName muted selected contrast",
            contrastRatio(chartMutedColor(scheme, selected = true), card) >=
                CHART_SELECTED_CONTRAST,
        )
        assertTrue(
            "$themeName accent line contrast",
            contrastRatio(chartAccentColor(scheme, selected = false), card) >=
                CHART_MIN_NON_TEXT_CONTRAST,
        )
        assertTrue(
            "$themeName accent selected contrast",
            contrastRatio(chartAccentColor(scheme, selected = true), card) >=
                CHART_SELECTED_CONTRAST,
        )
        assertTrue(
            "$themeName usage track contrast",
            contrastRatio(chartUsageTrackColor(scheme), card) >= CHART_MIN_NON_TEXT_CONTRAST,
        )
        val ringTrack = ringTrackColor(scheme)
        assertTrue(
            "$themeName ring track must stay visible against page",
            ringTrack != background && contrastRatio(ringTrack, background) >= 1.05f,
        )
        for (overTarget in listOf(false, true)) {
            val progress = ringProgressColor(scheme, overTarget)
            assertTrue(
                "$themeName ring progress $overTarget contrast vs page",
                contrastRatio(progress, background) >= CHART_MIN_NON_TEXT_CONTRAST,
            )
            assertTrue(
                "$themeName ring progress $overTarget contrast vs track",
                contrastRatio(progress, ringTrack) >= CHART_MIN_NON_TEXT_CONTRAST,
            )
        }
        assertTrue(
            "$themeName heatmap empty border contrast",
            contrastRatio(heatmapEmptyBorderColor(scheme), card) >= CHART_MIN_NON_TEXT_CONTRAST,
        )

        var previousContrast = 0f
        for (level in 0..4) {
            val fill = heatmapFillColor(scheme, level)
            val contrast = contrastRatio(fill, card)
            assertTrue(
                "$themeName heatmap level $level contrast was $contrast",
                contrast >= CHART_MIN_NON_TEXT_CONTRAST,
            )
            assertTrue(
                "$themeName heatmap levels must increase in contrast",
                contrast >= previousContrast - 0.01f,
            )
            previousContrast = contrast
            val textContrast = contrastRatio(heatmapContentColor(scheme, level), fill)
            assertTrue(
                "$themeName heatmap level $level text contrast was $textContrast",
                textContrast >= HEATMAP_MIN_TEXT_CONTRAST,
            )
        }
        assertTrue(
            "$themeName heatmap level 0 must differ from empty border",
            contrastRatio(
                heatmapFillColor(scheme, 0),
                heatmapEmptyBorderColor(scheme),
            ) > 1.05f || heatmapFillColor(scheme, 0) != heatmapEmptyBorderColor(scheme),
        )
    }

    @Test
    fun everyCuratedThemeMeetsChartContrastTargets() {
        for (themeId in AppThemeId.entries) {
            for (mode in Mode.entries) {
                val scheme = resolved(themeId, mode)
                assertThemeColors("${themeId.label} $mode", scheme)
            }
        }
    }

    @Test
    fun fallbackAppAccentsMeetContrastInEveryTheme() {
        val safeCardRatio = chartSafeAccentRatio()
        val safeTextRatio = 4.5f
        for (themeId in AppThemeId.entries) {
            for (mode in Mode.entries) {
                val scheme = resolved(themeId, mode)
                val card = chartSurfaceColor(scheme)
                for (seed in appFallbackPalette) {
                    val safeAccent = appAccentColor(scheme, seed, safeCardRatio)
                    assertTrue(
                        "${themeId.label} $mode fallback accent contrast",
                        contrastRatio(safeAccent, card) >= safeCardRatio - 0.01f,
                    )
                    val safeInitials = ensureContrast(seed, scheme.surfaceVariant, safeTextRatio)
                    assertTrue(
                        "${themeId.label} $mode fallback initials contrast",
                        contrastRatio(safeInitials, scheme.surfaceVariant) >= safeTextRatio - 0.01f,
                    )
                }
            }
        }
    }

    private fun chartSafeAccentRatio(): Float = CHART_MIN_NON_TEXT_CONTRAST

    @Test
    fun baselineMaterialSchemesMeetChartContrastTargets() {
        assertThemeColors("Material light", applyKaizenLightSurfaceLift(lightColorScheme()))
        assertThemeColors(
            "Material dark",
            applyKaizenDarkSurfaceLift(darkColorScheme()),
        )
    }

    @Test
    fun darkCardsStandOffThePage() {
        for (themeId in AppThemeId.entries) {
            val dark = applyKaizenDarkSurfaceLift(themeId.colorScheme(dark = true))
            val contrast = contrastRatio(dark.surfaceContainerLow, dark.background)
            assertTrue(
                "${themeId.label} dark card/page contrast was $contrast",
                contrast >= 1.10f,
            )
            val oled = applyKaizenOledScheme(themeId.colorScheme(dark = true))
            val oledContrast = contrastRatio(oled.surfaceContainerLow, oled.background)
            assertTrue(
                "${themeId.label} OLED card/page contrast was $oledContrast",
                oledContrast >= 1.05f,
            )
        }
        val material = applyKaizenDarkSurfaceLift(darkColorScheme())
        assertTrue(
            "Material dark card/page contrast",
            contrastRatio(material.surfaceContainerLow, material.background) >= 1.10f,
        )
    }

    @Test
    fun lightCardsStandOffThePage() {
        for (themeId in AppThemeId.entries) {
            val light = applyKaizenLightSurfaceLift(themeId.colorScheme(dark = false))
            val contrast = contrastRatio(light.surfaceContainerLow, light.background)
            assertTrue(
                "${themeId.label} light card/page contrast was $contrast",
                contrast >= 1.10f,
            )
        }
        val material = applyKaizenLightSurfaceLift(lightColorScheme())
        assertTrue(
            "Material light card/page contrast",
            contrastRatio(material.surfaceContainerLow, material.background) >= 1.10f,
        )
    }
}
