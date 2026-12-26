package me.ankitgrai.kaizen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

@Composable
fun chartSurfaceColor(strength: Float = 0.10f): Color {
    val scheme = MaterialTheme.colorScheme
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
