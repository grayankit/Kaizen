package me.ankitgrai.kaizen.ui.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

internal fun chartMaxValue(dataMax: Float, targetValue: Float?): Float {
    val base = dataMax.coerceAtLeast(1f)
    val target = targetValue?.takeIf { it > 0f } ?: return base
    return maxOf(base, target) * 1.08f
}

internal fun DrawScope.drawTargetLine(
    y: Float,
    color: Color,
) {
    val dash = 4.dp.toPx()
    drawLine(
        color = color,
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
    )
}
