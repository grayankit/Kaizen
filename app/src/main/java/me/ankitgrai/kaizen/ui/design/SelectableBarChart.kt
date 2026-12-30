package me.ankitgrai.kaizen.ui.design

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ankitgrai.kaizen.ui.components.roundedClickable
import me.ankitgrai.kaizen.ui.theme.MotionTokens
import me.ankitgrai.kaizen.ui.theme.chartAccentColor
import me.ankitgrai.kaizen.ui.theme.chartMutedColor

data class BarEntry(
    val id: String,
    val label: String,
    val value: Float,
    val showBar: Boolean = true,
    val clickable: Boolean = true,
    val valueLabel: String? = null,
    val contentDescription: String? = null,
)

enum class BarPalette {
    Muted,
    Accent,
}

enum class BarLayout {
    Stacked,
    Plot,
}

enum class BarLabelStyle {
    Medium,
    Small,
    Fixed,
}

data class BarChartStyle(
    val palette: BarPalette,
    val layout: BarLayout,
    val scrollable: Boolean = false,
    val chartHeight: Dp,
    val maxBarHeight: Dp,
    val barWidth: Dp,
    val barCorner: Dp = 8.dp,
    val minBarHeight: Dp = 4.dp,
    val enforceMinOnPositive: Boolean = true,
    val itemSpacing: Dp = 0.dp,
    val labelGap: Dp = 8.dp,
    val animate: Boolean = true,
    val equalWidthUpTo: Int? = null,
    val fixedItemWidth: Dp = 42.dp,
    val clickCorner: Dp = 12.dp,
    val labelStyle: BarLabelStyle = BarLabelStyle.Medium,
    val labelFontSize: TextUnit = 12.sp,
    val labelHeight: Dp = 14.dp,
) {
    companion object {
        val OverviewWeek = BarChartStyle(
            palette = BarPalette.Muted,
            layout = BarLayout.Stacked,
            chartHeight = 112.dp,
            maxBarHeight = 76.dp,
            barWidth = 22.dp,
            itemSpacing = 0.dp,
            labelGap = 10.dp,
        )
        val ReelMonth = BarChartStyle(
            palette = BarPalette.Muted,
            layout = BarLayout.Plot,
            scrollable = true,
            chartHeight = 130.dp,
            maxBarHeight = 130.dp,
            barWidth = 24.dp,
            barCorner = 7.dp,
            equalWidthUpTo = 7,
            fixedItemWidth = 48.dp,
            labelStyle = BarLabelStyle.Fixed,
            labelFontSize = 12.sp,
        )
        val ReelWeek = BarChartStyle(
            palette = BarPalette.Muted,
            layout = BarLayout.Stacked,
            chartHeight = 176.dp,
            maxBarHeight = 120.dp,
            barWidth = 22.dp,
            itemSpacing = 0.dp,
            labelGap = 8.dp,
        )
        val HistoryDays = BarChartStyle(
            palette = BarPalette.Accent,
            layout = BarLayout.Plot,
            scrollable = true,
            chartHeight = 130.dp,
            maxBarHeight = 130.dp,
            barWidth = 24.dp,
            barCorner = 7.dp,
            equalWidthUpTo = 7,
            fixedItemWidth = 48.dp,
            labelStyle = BarLabelStyle.Fixed,
            labelFontSize = 12.sp,
        )
        val HistoryHours = BarChartStyle(
            palette = BarPalette.Accent,
            layout = BarLayout.Plot,
            scrollable = true,
            chartHeight = 130.dp,
            maxBarHeight = 130.dp,
            barWidth = 16.dp,
            barCorner = 6.dp,
            fixedItemWidth = 48.dp,
            clickCorner = 10.dp,
            labelStyle = BarLabelStyle.Fixed,
            labelFontSize = 11.sp,
        )
        val AppWeek = BarChartStyle(
            palette = BarPalette.Accent,
            layout = BarLayout.Plot,
            chartHeight = 130.dp,
            maxBarHeight = 130.dp,
            barWidth = 26.dp,
            minBarHeight = 3.dp,
            enforceMinOnPositive = false,
            itemSpacing = 2.dp,
            animate = false,
            labelStyle = BarLabelStyle.Small,
        )
    }
}

@Composable
fun SelectableBarChart(
    entries: List<BarEntry>,
    selectedId: String?,
    modifier: Modifier = Modifier,
    onSelected: ((String) -> Unit)? = null,
    style: BarChartStyle = BarChartStyle.HistoryDays,
    targetValue: Float? = null,
) {
    val dataMax = entries.maxOfOrNull { it.value } ?: 1f
    val maxValue = chartMaxValue(dataMax, targetValue)
    val target = targetValue?.takeIf { it > 0f }
    val revealState = rememberChartReveal(key = Unit, enabled = style.animate)
    if (style.layout == BarLayout.Stacked) {
        StackedChart(
            entries,
            selectedId,
            onSelected,
            style,
            maxValue,
            target,
            revealState,
            modifier,
        )
    } else {
        PlotChart(
            entries,
            selectedId,
            onSelected,
            style,
            maxValue,
            target,
            revealState,
            modifier,
        )
    }
}

private val MinChartTarget = 48.dp

@Composable
private fun StackedChart(
    entries: List<BarEntry>,
    selectedId: String?,
    onSelected: ((String) -> Unit)?,
    style: BarChartStyle,
    maxValue: Float,
    targetValue: Float?,
    reveal: State<Float>,
    modifier: Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(style.chartHeight),
    ) {
        val spacing = style.itemSpacing
        val gapTotal = spacing * (entries.size - 1).coerceAtLeast(0)
        val itemWidth = (maxWidth - gapTotal) / entries.size.coerceAtLeast(1)
        val scrollable = itemWidth < MinChartTarget
        val scrollState = rememberScrollState()
        val selectedIndex = entries.indexOfFirst { it.id == selectedId }
        val density = LocalDensity.current
        val stridePx = with(density) { (MinChartTarget + spacing).toPx() }
        val itemWidthPx = with(density) { MinChartTarget.toPx() }
        val viewportPx = with(density) { maxWidth.toPx() }
        if (scrollable) {
            LaunchedEffect(
                selectedId,
                entries.size,
                scrollState.maxValue,
                stridePx,
                viewportPx,
            ) {
                if (selectedIndex >= 0 && scrollState.maxValue > 0) {
                    val target = (
                        stridePx * selectedIndex -
                            (viewportPx - itemWidthPx) / 2f
                        ).toInt()
                    scrollState.animateScrollTo(target.coerceIn(0, scrollState.maxValue))
                }
            }
        }
        val rowModifier = if (scrollable) {
            Modifier
                .fillMaxSize()
                .horizontalScroll(scrollState)
        } else {
            Modifier.fillMaxSize()
        }
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.Bottom,
        ) {
            entries.forEach { entry ->
                val itemModifier = if (scrollable) {
                    Modifier
                        .width(MinChartTarget)
                        .fillMaxHeight()
                } else {
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                }
                StackedBar(
                    entry = entry,
                    selected = entry.id == selectedId,
                    onSelected = onSelected,
                    style = style,
                    maxValue = maxValue,
                    reveal = reveal,
                    modifier = itemModifier,
                )
            }
        }
        if (targetValue != null) {
            val targetColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            val bottomInsetPx = with(density) {
                (style.labelGap + style.labelHeight).toPx()
            }
            val targetBarHeightPx = with(density) { style.maxBarHeight.toPx() } *
                (targetValue / maxValue).coerceIn(0f, 1f)
            Canvas(modifier = Modifier.matchParentSize()) {
                drawTargetLine(
                    y = (size.height - bottomInsetPx - targetBarHeightPx)
                        .coerceIn(0f, size.height),
                    color = targetColor,
                )
            }
        }
    }
}

@Composable
private fun StackedBar(
    entry: BarEntry,
    selected: Boolean,
    onSelected: ((String) -> Unit)?,
    style: BarChartStyle,
    maxValue: Float,
    reveal: State<Float>,
    modifier: Modifier = Modifier,
) {
    val barHeight = barHeight(entry, style, maxValue, reveal)
    val clickable = onSelected != null && entry.clickable
    Column(
        modifier = modifier
            .then(
                if (clickable) {
                    Modifier.roundedClickable(RoundedCornerShape(style.clickCorner)) {
                        onSelected.invoke(entry.id)
                    }
                } else {
                    Modifier
                },
            )
            .barSemantics(entry, selected, clickable),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (entry.valueLabel != null) {
            Text(
                text = entry.valueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
        if (entry.showBar && entry.value > 0f) {
            Box(
                modifier = Modifier
                    .width(style.barWidth)
                    .height(barHeight)
                    .clip(
                        RoundedCornerShape(
                            topStart = style.barCorner,
                            topEnd = style.barCorner,
                        ),
                    )
                    .background(barColor(selected, style.palette)),
            )
        } else {
            Spacer(modifier = Modifier.height(style.minBarHeight))
        }
        Spacer(modifier = Modifier.height(style.labelGap))
        BarLabel(entry.label, selected, style)
    }
}

@Composable
private fun PlotChart(
    entries: List<BarEntry>,
    selectedId: String?,
    onSelected: ((String) -> Unit)?,
    style: BarChartStyle,
    maxValue: Float,
    targetValue: Float?,
    reveal: State<Float>,
    modifier: Modifier,
) {
    if (!style.scrollable) {
        Box(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(style.itemSpacing),
                verticalAlignment = Alignment.Top,
            ) {
                entries.forEach { entry ->
                    PlotBar(
                        entry = entry,
                        selected = entry.id == selectedId,
                        onSelected = onSelected,
                        style = style,
                        maxValue = maxValue,
                        reveal = reveal,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            PlotTargetLine(
                style = style,
                maxValue = maxValue,
                targetValue = targetValue,
                modifier = Modifier.matchParentSize(),
            )
        }
        return
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val itemWidth = if (style.equalWidthUpTo != null && entries.size <= style.equalWidthUpTo) {
            maxOf(maxWidth / entries.size.coerceAtLeast(1), MinChartTarget)
        } else {
            maxOf(style.fixedItemWidth, MinChartTarget)
        }
        val scrollState = rememberScrollState()
        val selectedIndex = entries.indexOfFirst { it.id == selectedId }
        val density = LocalDensity.current
        val itemWidthPx = with(density) { itemWidth.toPx() }
        val viewportPx = with(density) { maxWidth.toPx() }
        LaunchedEffect(selectedId, entries.size, scrollState.maxValue, itemWidthPx, viewportPx) {
            if (selectedIndex >= 0 && scrollState.maxValue > 0) {
                val target = (itemWidthPx * selectedIndex -
                    (viewportPx - itemWidthPx) / 2f).toInt()
                scrollState.animateScrollTo(target.coerceIn(0, scrollState.maxValue))
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.Top,
            ) {
                entries.forEach { entry ->
                    PlotBar(
                        entry = entry,
                        selected = entry.id == selectedId,
                        onSelected = onSelected,
                        style = style,
                        maxValue = maxValue,
                        reveal = reveal,
                        modifier = Modifier.width(itemWidth),
                    )
                }
            }
            PlotTargetLine(
                style = style,
                maxValue = maxValue,
                targetValue = targetValue,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun PlotTargetLine(
    style: BarChartStyle,
    maxValue: Float,
    targetValue: Float?,
    modifier: Modifier = Modifier,
) {
    val target = targetValue ?: return
    val density = LocalDensity.current
    val targetColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val lineY = with(density) {
        (PlotTopPadding + style.chartHeight -
            style.maxBarHeight * (target / maxValue).coerceIn(0f, 1f)).toPx()
    }
    Canvas(modifier = modifier) {
        drawTargetLine(
            y = lineY.coerceIn(0f, size.height),
            color = targetColor,
        )
    }
}

private val PlotTopPadding = 6.dp

@Composable
private fun PlotBar(
    entry: BarEntry,
    selected: Boolean,
    onSelected: ((String) -> Unit)?,
    style: BarChartStyle,
    maxValue: Float,
    reveal: State<Float>,
    modifier: Modifier,
) {
    val barHeight = barHeight(entry, style, maxValue, reveal)
    val clickable = onSelected != null && entry.clickable
    val highlight = selected && style.palette == BarPalette.Accent
    Column(
        modifier = modifier
            .then(
                if (clickable) {
                    Modifier.roundedClickable(RoundedCornerShape(style.clickCorner)) {
                        onSelected.invoke(entry.id)
                    }
                } else {
                    Modifier
                },
            )
            .barSemantics(entry, selected, clickable)
            .background(
                if (highlight) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    Color.Transparent
                },
            )
            .padding(horizontal = 2.dp, vertical = PlotTopPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(style.chartHeight),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (entry.showBar && entry.value > 0f) {
                Box(
                    modifier = Modifier
                        .width(style.barWidth)
                        .height(barHeight)
                        .clip(
                            RoundedCornerShape(
                                topStart = style.barCorner,
                                topEnd = style.barCorner,
                            ),
                        )
                        .background(barColor(selected, style.palette)),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        BarLabel(entry.label, selected, style)
    }
}

private fun Modifier.barSemantics(
    entry: BarEntry,
    selected: Boolean,
    clickable: Boolean,
): Modifier = semantics(mergeDescendants = true) {
    entry.contentDescription?.let { contentDescription = it }
    if (clickable) role = Role.Button
    this.selected = selected
}

@Composable
private fun barHeight(
    entry: BarEntry,
    style: BarChartStyle,
    maxValue: Float,
    reveal: State<Float>,
): Dp {
    val fraction = (entry.value / maxValue).coerceIn(0f, 1f)
    val target = when {
        entry.value > 0f && style.enforceMinOnPositive ->
            (style.maxBarHeight.value * fraction).dp.coerceAtLeast(style.minBarHeight)
        entry.value > 0f -> (style.maxBarHeight.value * fraction).dp
        else -> style.minBarHeight
    }
    if (!style.animate) return target
    val animated by animateDpAsState(
        targetValue = target,
        animationSpec = tween(
            durationMillis = MotionTokens.StandardMs,
            easing = FastOutSlowInEasing,
        ),
        label = "usageBar",
    )
    return animated * reveal.value.coerceIn(0f, 1f)
}

@Composable
private fun barColor(selected: Boolean, palette: BarPalette): Color =
    when (palette) {
        BarPalette.Muted -> chartMutedColor(MaterialTheme.colorScheme, selected)
        BarPalette.Accent -> chartAccentColor(MaterialTheme.colorScheme, selected)
    }

@Composable
private fun BarLabel(
    label: String,
    selected: Boolean,
    style: BarChartStyle,
) {
    val primary = MaterialTheme.colorScheme.primary
    val color = when (style.palette) {
        BarPalette.Muted -> if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant
        BarPalette.Accent -> if (selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    }
    val weight = if (selected) FontWeight.Bold else FontWeight.Normal
    when (style.labelStyle) {
        BarLabelStyle.Medium -> Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = weight,
        )
        BarLabelStyle.Small -> Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = weight,
        )
        BarLabelStyle.Fixed -> Text(
            text = label,
            modifier = Modifier.heightIn(min = style.labelHeight),
            color = color,
            fontSize = style.labelFontSize,
            fontWeight = weight,
        )
    }
}
