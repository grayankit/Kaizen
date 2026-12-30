package me.ankitgrai.kaizen.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import me.ankitgrai.kaizen.ui.theme.MotionTokens

/**
 * Reveal progress shared by chart drawing: 0 before the trace, 1 once settled.
 * A new [key] replays the trace; selection changes should not change the key.
 */
@Composable
internal fun rememberChartReveal(key: Any?, enabled: Boolean = true): State<Float> {
    val reveal = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(key, enabled) {
        if (!enabled) {
            reveal.snapTo(1f)
            return@LaunchedEffect
        }
        reveal.snapTo(0f)
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = MotionTokens.EmphasizedMs,
                easing = MotionTokens.ArriveEasing,
            ),
        )
    }
    return reveal.asState()
}
