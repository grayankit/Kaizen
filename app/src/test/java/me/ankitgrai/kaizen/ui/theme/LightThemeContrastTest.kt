package me.ankitgrai.kaizen.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

class LightThemeContrastTest {
    @Test
    fun lightThemesHaveReadableTextAndAccents() {
        for (theme in AppThemeId.entries) {
            val scheme = theme.colorScheme(dark = false)
            assertScheme(theme.label, scheme)
        }
    }

    private fun assertScheme(name: String, scheme: ColorScheme) {
        assertContrast(name, "onBackground/background", scheme.onBackground, scheme.background, 7.0)
        assertContrast(name, "onBackground/surfaceVariant", scheme.onBackground, scheme.surfaceVariant, 4.5)
        assertContrast(
            name,
            "onBackground/surfaceContainerHighest",
            scheme.onBackground,
            scheme.surfaceContainerHighest,
            4.5,
        )

        for (surfaceName in listOf(
            "background" to scheme.background,
            "surfaceVariant" to scheme.surfaceVariant,
            "surfaceContainerLow" to scheme.surfaceContainerLow,
            "surfaceContainerHigh" to scheme.surfaceContainerHigh,
            "surfaceContainerHighest" to scheme.surfaceContainerHighest,
        )) {
            val (surfaceLabel, surface) = surfaceName
            assertContrast(
                name,
                "onSurfaceVariant/$surfaceLabel",
                scheme.onSurfaceVariant,
                surface,
                4.5,
            )
            assertContrast(name, "primary/$surfaceLabel", scheme.primary, surface, 4.5)
        }
        assertContrast(
            name,
            "primary/primaryContainer",
            scheme.primary,
            scheme.primaryContainer,
            4.5,
        )
        assertContrast(name, "onPrimary/primary", scheme.onPrimary, scheme.primary, 4.5)
        assertContrast(
            name,
            "onPrimaryContainer/primaryContainer",
            scheme.onPrimaryContainer,
            scheme.primaryContainer,
            4.5,
        )

        assertContrast(name, "secondary/background", scheme.secondary, scheme.background, 4.5)
        assertContrast(
            name,
            "secondary/secondaryContainer",
            scheme.secondary,
            scheme.secondaryContainer,
            4.5,
        )
        assertContrast(name, "onSecondary/secondary", scheme.onSecondary, scheme.secondary, 4.5)
        assertContrast(
            name,
            "onSecondaryContainer/secondaryContainer",
            scheme.onSecondaryContainer,
            scheme.secondaryContainer,
            4.5,
        )

        assertContrast(name, "tertiary/background", scheme.tertiary, scheme.background, 4.5)
        assertContrast(
            name,
            "tertiary/tertiaryContainer",
            scheme.tertiary,
            scheme.tertiaryContainer,
            4.5,
        )
        assertContrast(name, "onTertiary/tertiary", scheme.onTertiary, scheme.tertiary, 4.5)
        assertContrast(
            name,
            "onTertiaryContainer/tertiaryContainer",
            scheme.onTertiaryContainer,
            scheme.tertiaryContainer,
            4.5,
        )

        assertContrast(name, "error/background", scheme.error, scheme.background, 4.5)
        assertContrast(name, "onError/error", scheme.onError, scheme.error, 4.5)
        assertContrast(
            name,
            "onErrorContainer/errorContainer",
            scheme.onErrorContainer,
            scheme.errorContainer,
            4.5,
        )

        assertContrast(name, "outline/background", scheme.outline, scheme.background, 3.0)
        assertContrast(name, "outline/surfaceVariant", scheme.outline, scheme.surfaceVariant, 3.0)
        assertContrast(
            name,
            "inverseOnSurface/inverseSurface",
            scheme.inverseOnSurface,
            scheme.inverseSurface,
            4.5,
        )
        assertContrast(
            name,
            "inversePrimary/inverseSurface",
            scheme.inversePrimary,
            scheme.inverseSurface,
            3.0,
        )
    }

    private fun assertContrast(
        theme: String,
        pair: String,
        foreground: Color,
        background: Color,
        minimum: Double,
    ) {
        val ratio = contrast(foreground, background)
        assertTrue(
            "$theme $pair contrast was ${"%.2f".format(ratio)}, expected >= $minimum",
            ratio >= minimum,
        )
    }

    private fun contrast(first: Color, second: Color): Double {
        val firstLuminance = relativeLuminance(first)
        val secondLuminance = relativeLuminance(second)
        val lighter = maxOf(firstLuminance, secondLuminance)
        val darker = minOf(firstLuminance, secondLuminance)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val v = value.toDouble()
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }
}
