package me.ankitgrai.kaizen.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ankitgrai.kaizen.settings.GraphStyle
import me.ankitgrai.kaizen.settings.LocalGraphSettings
import me.ankitgrai.kaizen.ui.components.roundedClickable
import me.ankitgrai.kaizen.ui.theme.chartAccentColor
import me.ankitgrai.kaizen.ui.theme.chartMutedColor
import me.ankitgrai.kaizen.ui.theme.chartSelectedColor
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor

data class LineEntry(
    val id: String,
    val label: String,
    val value: Float,
    val available: Boolean = true,
    val clickable: Boolean = true,
    val valueLabel: String? = null,
    val contentDescription: String? = null,
)

enum class LinePalette {
    Muted,
    Accent,
}

data class LineChartStyle(
    val palette: LinePalette,
    val chartHeight: Dp = 136.dp,
    val labelHeight: Dp = 22.dp,
    val lineWidth: Dp = 2.5.dp,
    val pointRadius: Dp = 2.75.dp,
    val selectedPointRadius: Dp = 5.dp,
    val labelFontSize: TextUnit = 12.sp,
) {
    companion object {
        val History = LineChartStyle(palette = LinePalette.Accent)
        val OverviewWeek = LineChartStyle(
            palette = LinePalette.Muted,
            chartHeight = 116.dp,
        )
        val Reels = LineChartStyle(
            palette = LinePalette.Muted,
            chartHeight = 152.dp,
        )
    }
}

@Composable
fun SelectableLineChart(
    entries: List<LineEntry>,
    selectedId: String?,
    modifier: Modifier = Modifier,
    onSelected: ((String) -> Unit)? = null,
    style: LineChartStyle = LineChartStyle.History,
    targetValue: Float? = null,
) {
    if (entries.isEmpty()) return

    val scheme = MaterialTheme.colorScheme
    val cardColor = chartSurfaceColor()
    val lineColor = when (style.palette) {
        LinePalette.Muted -> chartMutedColor(scheme, selected = false)
        LinePalette.Accent -> chartAccentColor(scheme, selected = false)
    }
    val selectedColor = chartSelectedColor(scheme)
    val selectedIndex = entries.indexOfFirst { it.id == selectedId }
    val dataMax = entries
        .filter { it.available }
        .maxOfOrNull { it.value }
        ?: 1f
    val maxValue = chartMaxValue(dataMax, targetValue)
    val target = targetValue?.takeIf { it > 0f }
    val targetColor = scheme.onSurfaceVariant.copy(alpha = 0.45f)
    val revealState = rememberChartReveal(
        key = entries.map { Triple(it.id, it.value, it.available) },
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val itemWidth = maxOf(maxWidth / entries.size, MinLineTarget)
        val contentWidth = itemWidth * entries.size
        val scrollState = rememberScrollState()
        val density = LocalDensity.current
        val itemWidthPx = with(density) { itemWidth.toPx() }
        val viewportPx = with(density) { maxWidth.toPx() }
        LaunchedEffect(
            selectedId,
            entries.size,
            scrollState.maxValue,
            itemWidthPx,
            viewportPx,
        ) {
            if (selectedIndex >= 0 && scrollState.maxValue > 0) {
                val target = (
                    itemWidthPx * selectedIndex -
                        (viewportPx - itemWidthPx) / 2f
                    ).toInt()
                scrollState.animateScrollTo(target.coerceIn(0, scrollState.maxValue))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
        ) {
            Box(modifier = Modifier.width(contentWidth)) {
                Canvas(
                    modifier = Modifier
                        .width(contentWidth)
                        .height(style.chartHeight),
                ) {
                    val reveal = revealState.value.coerceIn(0f, 1f)
                    val top = style.selectedPointRadius.toPx() + 4.dp.toPx()
                    val bottom = size.height - style.selectedPointRadius.toPx() - 6.dp.toPx()
                    val plotHeight = (bottom - top).coerceAtLeast(1f)
                    fun x(index: Int): Float =
                        (index + 0.5f) * itemWidthPx
                    fun y(value: Float): Float =
                        top + (1f - (value / maxValue).coerceIn(0f, 1f)) * plotHeight

                    if (selectedIndex in entries.indices) {
                        val highlightPad = 2.dp.toPx()
                        drawRoundRect(
                            color = scheme.primary.copy(alpha = 0.12f * reveal),
                            topLeft = Offset(
                                selectedIndex * itemWidthPx + highlightPad,
                                0f,
                            ),
                            size = Size(
                                (itemWidthPx - highlightPad * 2f).coerceAtLeast(1f),
                                size.height,
                            ),
                            cornerRadius = CornerRadius(12.dp.toPx()),
                        )
                    }

                    drawLine(
                        color = scheme.outline.copy(alpha = 0.18f),
                        start = Offset(0f, bottom),
                        end = Offset(size.width, bottom),
                        strokeWidth = 1.dp.toPx(),
                    )

                    val pointFadePx = itemWidthPx * 0.35f
                    val firstX = x(0)
                    val lastX = x(entries.lastIndex)
                    val cutoffX = firstX + (lastX - firstX + pointFadePx) * reveal

                    val segments = mutableListOf<List<Int>>()
                    var current = mutableListOf<Int>()
                    entries.forEachIndexed { index, entry ->
                        if (entry.available) {
                            current.add(index)
                        } else if (current.isNotEmpty()) {
                            segments.add(current)
                            current = mutableListOf()
                        }
                    }
                    if (current.isNotEmpty()) segments.add(current)

                    segments.forEach { segment ->
                        if (segment.size >= 2) {
                            val first = segment.first()
                            val firstPointX = x(first)
                            if (firstPointX > cutoffX) return@forEach
                            val linePath = Path()
                            linePath.moveTo(firstPointX, y(entries[first].value))
                            var endX = firstPointX
                            var done = false
                            for (i in 0 until segment.size - 1) {
                                if (done) break
                                val a = segment[i]
                                val b = segment[i + 1]
                                val ax = x(a)
                                val bx = x(b)
                                val ay = y(entries[a].value)
                                val by = y(entries[b].value)
                                if (bx <= cutoffX) {
                                    linePath.lineTo(bx, by)
                                    endX = bx
                                } else {
                                    val t = ((cutoffX - ax) / (bx - ax).coerceAtLeast(0.001f))
                                        .coerceIn(0f, 1f)
                                    if (t > 0f) {
                                        endX = ax + (bx - ax) * t
                                        linePath.lineTo(endX, ay + (by - ay) * t)
                                    }
                                    done = true
                                }
                            }
                            if (endX > firstPointX + 0.25f) {
                                val fillPath = Path().apply {
                                    addPath(linePath)
                                    lineTo(endX, bottom)
                                    lineTo(firstPointX, bottom)
                                    close()
                                }
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            lineColor.copy(alpha = 0.22f),
                                            lineColor.copy(alpha = 0.02f),
                                        ),
                                        startY = top,
                                        endY = bottom,
                                    ),
                                )
                                drawPath(
                                    path = linePath,
                                    color = lineColor,
                                    style = Stroke(
                                        width = style.lineWidth.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                    ),
                                )
                            }
                        }
                    }

                    if (target != null) {
                        drawTargetLine(
                            y = y(target),
                            color = targetColor,
                        )
                    }

                    if (selectedIndex in entries.indices && entries[selectedIndex].available) {
                        val selectedX = x(selectedIndex)
                        val selectedReveal =
                            ((cutoffX - selectedX) / pointFadePx).coerceIn(0f, 1f)
                        if (selectedReveal > 0f) {
                            drawLine(
                                color = selectedColor.copy(alpha = 0.35f * selectedReveal),
                                start = Offset(selectedX, top),
                                end = Offset(selectedX, bottom),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    }

                    entries.forEachIndexed { index, entry ->
                        if (!entry.available) return@forEachIndexed
                        val pointX = x(index)
                        val pointReveal =
                            ((cutoffX - pointX) / pointFadePx).coerceIn(0f, 1f)
                        if (pointReveal <= 0f) return@forEachIndexed
                        val selected = index == selectedIndex
                        val point = Offset(pointX, y(entry.value))
                        val fullRadius = if (selected) {
                            style.selectedPointRadius.toPx()
                        } else {
                            style.pointRadius.toPx()
                        }
                        val radius = fullRadius * (0.55f + 0.45f * pointReveal)
                        if (selected) {
                            drawCircle(
                                color = cardColor.copy(alpha = pointReveal),
                                radius = radius + 2.dp.toPx(),
                                center = point,
                            )
                        }
                        drawCircle(
                            color = (if (selected) selectedColor else lineColor)
                                .copy(alpha = pointReveal),
                            radius = radius,
                            center = point,
                        )
                    }
                }

                Row(modifier = Modifier.width(contentWidth)) {
                    entries.forEachIndexed { index, entry ->
                        val selected = index == selectedIndex
                        val clickable = onSelected != null && entry.clickable
                        val labelColor = when (style.palette) {
                            LinePalette.Muted -> if (selected) {
                                scheme.primary
                            } else {
                                scheme.onSurfaceVariant
                            }
                            LinePalette.Accent -> if (selected) {
                                scheme.onSurface
                            } else {
                                scheme.onSurfaceVariant
                            }
                        }
                        Column(
                            modifier = Modifier
                                .width(itemWidth)
                                .then(
                                    if (clickable) {
                                        Modifier.roundedClickable(RoundedCornerShape(12.dp)) {
                                            onSelected.invoke(entry.id)
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                .semantics(mergeDescendants = true) {
                                    entry.contentDescription?.let { contentDescription = it }
                                    if (clickable) role = Role.Button
                                    this.selected = selected
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(modifier = Modifier.height(style.chartHeight))
                            Text(
                                text = entry.label,
                                modifier = Modifier.heightIn(min = style.labelHeight),
                                color = labelColor,
                                fontSize = style.labelFontSize,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelectableUsageChart(
    entries: List<LineEntry>,
    selectedId: String?,
    modifier: Modifier = Modifier,
    onSelected: ((String) -> Unit)? = null,
    lineStyle: LineChartStyle = LineChartStyle.History,
    barStyle: BarChartStyle = BarChartStyle.HistoryDays,
    targetValue: Float? = null,
) {
    val style = LocalGraphSettings.current?.style ?: GraphStyle.Line
    if (style == GraphStyle.Line) {
        SelectableLineChart(
            entries = entries,
            selectedId = selectedId,
            modifier = modifier,
            onSelected = onSelected,
            style = lineStyle,
            targetValue = targetValue,
        )
    } else {
        SelectableBarChart(
            entries = entries.map { entry ->
                BarEntry(
                    id = entry.id,
                    label = entry.label,
                    value = entry.value,
                    showBar = entry.available && entry.value > 0f,
                    clickable = entry.clickable,
                    valueLabel = entry.valueLabel,
                    contentDescription = entry.contentDescription,
                )
            },
            selectedId = selectedId,
            modifier = modifier,
            onSelected = onSelected,
            style = barStyle,
            targetValue = targetValue,
        )
    }
}

private val MinLineTarget = 48.dp
