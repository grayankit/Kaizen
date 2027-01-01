package me.ankitgrai.kaizen.ui.settings

import androidx.compose.ui.platform.LocalLocale
import java.time.DayOfWeek
import java.time.format.TextStyle
import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ankitgrai.kaizen.settings.GraphStyle
import me.ankitgrai.kaizen.ui.theme.MotionTokens
import me.ankitgrai.kaizen.ui.theme.chartAccentColor
import me.ankitgrai.kaizen.ui.theme.chartMutedColor
import me.ankitgrai.kaizen.ui.theme.chartSelectedColor
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor

@Composable
internal fun GraphStylePreviewCard(
    style: GraphStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val shape = RoundedCornerShape(14.dp)
    val styleLabel = stringResource(style.labelRes)
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            accent.copy(alpha = 0.12f)
        } else {
            scheme.surfaceContainerHighest.copy(alpha = 0.5f)
        },
        animationSpec = tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing),
        label = "graphCellContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else scheme.onSurface.copy(alpha = 0.1f),
        animationSpec = tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing),
        label = "graphCellBorder",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) accent else scheme.onSurface,
        animationSpec = tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing),
        label = "graphCellLabel",
    )
    Column(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = styleLabel
            },
    ) {
        GraphPreview(
            style = style,
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clearAndSetSemantics {}
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = styleLabel,
                modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.labelLarge,
                color = labelColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun GraphPreview(
    style: GraphStyle,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val surface = chartSurfaceColor()
    val accent = chartAccentColor(scheme, selected = false)
    val muted = chartMutedColor(scheme, selected = false)
    val selectedColor = chartSelectedColor(scheme)
    val values = listOf(0.38f, 0.27f, 0.56f, 0.47f, 0.7f, 0.6f, 0.9f)
    val locale = LocalLocale.current.platformLocale
    val labels = listOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY,
    ).map { it.getDisplayName(TextStyle.NARROW, locale) }

    Column(
        modifier = modifier
            .background(surface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val top = 5.dp.toPx()
            val bottom = size.height - 3.dp.toPx()
            val plotHeight = (bottom - top).coerceAtLeast(1f)
            val slot = size.width / values.size
            fun x(index: Int): Float = (index + 0.5f) * slot
            fun y(value: Float): Float = top + (1f - value) * plotHeight

            drawLine(
                color = scheme.outline.copy(alpha = 0.16f),
                start = Offset(0f, bottom),
                end = Offset(size.width, bottom),
                strokeWidth = 1.dp.toPx(),
            )

            if (style == GraphStyle.Line) {
                drawRoundRect(
                    color = scheme.primary.copy(alpha = 0.1f),
                    topLeft = Offset(values.lastIndex * slot + 2.dp.toPx(), 0f),
                    size = Size((slot - 4.dp.toPx()).coerceAtLeast(1f), size.height),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                )

                val linePath = Path().apply {
                    moveTo(x(0), y(values[0]))
                    values.indices.drop(1).forEach { index ->
                        lineTo(x(index), y(values[index]))
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(x(values.lastIndex), bottom)
                    lineTo(x(0), bottom)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.22f),
                            accent.copy(alpha = 0.02f),
                        ),
                        startY = top,
                        endY = bottom,
                    ),
                )
                drawPath(
                    path = linePath,
                    color = accent,
                    style = Stroke(
                        width = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                values.forEachIndexed { index, value ->
                    val selectedPoint = index == values.lastIndex
                    val point = Offset(x(index), y(value))
                    val radius = if (selectedPoint) 4.dp.toPx() else 2.dp.toPx()
                    if (selectedPoint) {
                        drawCircle(
                            color = surface,
                            radius = radius + 1.5.dp.toPx(),
                            center = point,
                        )
                    }
                    drawCircle(
                        color = if (selectedPoint) selectedColor else accent,
                        radius = radius,
                        center = point,
                    )
                }
            } else {
                values.forEachIndexed { index, value ->
                    val barWidth = slot * 0.42f
                    val barHeight = (bottom - y(value)).coerceAtLeast(2.dp.toPx())
                    drawRoundRect(
                        color = if (index == values.lastIndex) selectedColor else muted,
                        topLeft = Offset(x(index) - barWidth / 2f, bottom - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, label ->
                val selectedLabel = index == labels.lastIndex
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    color = if (selectedLabel) {
                        scheme.primary
                    } else {
                        scheme.onSurfaceVariant
                    },
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = if (selectedLabel) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
