package me.ankitgrai.kaizen.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.ui.theme.MotionTokens

@Suppress("UNUSED_PARAMETER")
@Composable
fun KaizenScrollItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { 8.dp.toPx() }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = MotionTokens.StandardMs,
                easing = FastOutSlowInEasing,
            ),
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val settled = progress.value
            alpha = settled
            val scale = 0.98f + 0.02f * settled
            scaleX = scale
            scaleY = scale
            translationY = offsetPx * (1f - settled)
        }
    ) {
        content()
    }
}
