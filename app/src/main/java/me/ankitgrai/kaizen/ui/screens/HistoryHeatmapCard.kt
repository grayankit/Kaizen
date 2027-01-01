package me.ankitgrai.kaizen.ui.screens

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.ui.durationText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowLeft
import androidx.compose.material.icons.automirrored.outlined.ArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import me.ankitgrai.kaizen.data.usage.DailyDeviceUsage
import me.ankitgrai.kaizen.domain.canPageToMonth
import me.ankitgrai.kaizen.domain.formatMonthYear
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.heatmapLevel
import me.ankitgrai.kaizen.domain.heatmapMonthWeeks
import me.ankitgrai.kaizen.domain.heatmapWeeks
import me.ankitgrai.kaizen.ui.components.roundedClickable
import me.ankitgrai.kaizen.ui.design.CenteredProgress
import me.ankitgrai.kaizen.ui.design.SelectableChip
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.ui.theme.heatmapContentColor
import me.ankitgrai.kaizen.ui.theme.heatmapEmptyBorderColor
import me.ankitgrai.kaizen.ui.theme.heatmapFillColor

private val CalendarWeekdays = listOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY,
)

private val WeekWeekdayLabels = setOf(
    DayOfWeek.MONDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.FRIDAY,
)

private val MonthCellHeight = 48.dp
// Slight headroom above 48dp keeps pixel-rounded cells at the 48dp minimum.
private val MinHeatmapCellWidth = 48.2.dp
private val HeatmapCellGap = 1.dp

@Composable
internal fun HistoryHeatmapCard(
    days: List<DailyDeviceUsage>,
    selectedDate: LocalDate,
    today: LocalDate,
    locale: Locale,
    onDaySelected: (LocalDate) -> Unit,
    isLoading: Boolean = false,
    error: String? = null,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showMonth by rememberSaveable { mutableStateOf(false) }
    var visibleMonthText by rememberSaveable {
        mutableStateOf(YearMonth.from(selectedDate).toString())
    }
    val visibleMonth = runCatching { YearMonth.parse(visibleMonthText) }
        .getOrDefault(YearMonth.from(selectedDate))
    LaunchedEffect(selectedDate) {
        visibleMonthText = YearMonth.from(selectedDate).toString()
    }

    val historyByDate = remember(days) { days.associateBy { it.date } }
    val earliestMonth = remember(days, today) {
        days.minOfOrNull { YearMonth.from(it.date) } ?: YearMonth.from(today)
    }.coerceAtMost(YearMonth.from(today))
    val weeks = remember(today) { heatmapWeeks(today) }
    val monthWeeks = remember(visibleMonth) { heatmapMonthWeeks(visibleMonth) }

    val activeDates = if (showMonth) {
        monthWeeks.flatten().filter { YearMonth.from(it) == visibleMonth && !it.isAfter(today) }
    } else {
        weeks.flatten().filter { !it.isAfter(today) }
    }
    val maxUsage = activeDates.maxOfOrNull { date ->
        historyByDate[date]
            ?.takeIf { it.recorded }
            ?.totalUsageMillis
            ?: 0L
    } ?: 0L

    val scheme = MaterialTheme.colorScheme
    val loadingDescription = stringResource(R.string.history_loading_heatmap)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chartSurfaceColor())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.history_calendar),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                color = scheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!isLoading && error == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectableChip(
                        label = stringResource(R.string.history_12_weeks),
                        selected = !showMonth,
                        onClick = { showMonth = false },
                        role = Role.Tab,
                        selectedContainer = scheme.primary,
                        unselectedContainer = scheme.surfaceContainerHigh,
                        selectedContent = scheme.onPrimary,
                        unselectedContent = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        selectedFontWeight = FontWeight.SemiBold,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    )
                    SelectableChip(
                        label = stringResource(R.string.history_month),
                        selected = showMonth,
                        onClick = { showMonth = true },
                        role = Role.Tab,
                        selectedContainer = scheme.primary,
                        unselectedContainer = scheme.surfaceContainerHigh,
                        selectedContent = scheme.onPrimary,
                        unselectedContent = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        selectedFontWeight = FontWeight.SemiBold,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        when {
            isLoading -> CenteredProgress(
                modifier = Modifier.semantics {
                    contentDescription = loadingDescription
                },
                height = 160.dp,
            )
            error != null -> Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = error,
                    color = scheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            else -> {
                if (showMonth) {
                    MonthNavigation(
                        month = visibleMonth,
                        canGoPrevious = visibleMonth.isAfter(earliestMonth),
                        canGoNext = canPageToMonth(visibleMonth.plusMonths(1), today),
                        locale = locale,
                        onPrevious = { visibleMonthText = visibleMonth.minusMonths(1).toString() },
                        onNext = { visibleMonthText = visibleMonth.plusMonths(1).toString() },
                    )
                    MonthHeatmap(
                        month = visibleMonth,
                        weeks = monthWeeks,
                        historyByDate = historyByDate,
                        maxUsage = maxUsage,
                        selectedDate = selectedDate,
                        today = today,
                        locale = locale,
                        onDaySelected = onDaySelected,
                    )
                } else {
                    WeekHeatmap(
                        weeks = weeks,
                        historyByDate = historyByDate,
                        maxUsage = maxUsage,
                        selectedDate = selectedDate,
                        today = today,
                        locale = locale,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HeatmapLegend()
                    if (showMonth) {
                        Text(
                            text = stringResource(R.string.history_tap_a_day),
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        TextButton(
                            onClick = { showMonth = true },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.history_pick_a_day),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthNavigation(
    month: YearMonth,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    locale: Locale,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeatmapNavButton(
            icon = Icons.AutoMirrored.Outlined.ArrowLeft,
            description = stringResource(R.string.period_previous_month),
            enabled = canGoPrevious,
            onClick = onPrevious,
        )
        Text(
            text = month.atDay(1).formatMonthYear(locale),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        HeatmapNavButton(
            icon = Icons.AutoMirrored.Outlined.ArrowRight,
            description = stringResource(R.string.period_next_month),
            enabled = canGoNext,
            onClick = onNext,
        )
    }
}

@Composable
private fun HeatmapNavButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(scheme.surfaceContainerHigh)
            .roundedClickable(CircleShape, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = scheme.onSurface.copy(alpha = if (enabled) 0.9f else 0.38f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun WeekHeatmap(
    weeks: List<List<LocalDate>>,
    historyByDate: Map<LocalDate, DailyDeviceUsage>,
    maxUsage: Long,
    selectedDate: LocalDate,
    today: LocalDate,
    locale: Locale,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                collectionInfo = CollectionInfo(
                    rowCount = CalendarWeekdays.size,
                    columnCount = weeks.size,
                )
            },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CalendarWeekdays.forEachIndexed { rowIndex, weekday ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (weekday in WeekWeekdayLabels) {
                        weekday.getDisplayName(TextStyle.NARROW, locale)
                    } else {
                        ""
                    },
                    modifier = Modifier.width(16.dp),
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                weeks.forEachIndexed { weekIndex, week ->
                    WeekHeatmapCell(
                        day = heatmapDay(week[rowIndex], historyByDate, maxUsage, today),
                        selected = week[rowIndex] == selectedDate,
                        locale = locale,
                        rowIndex = rowIndex,
                        columnIndex = weekIndex,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekHeatmapCell(
    day: HeatmapDay,
    selected: Boolean,
    locale: Locale,
    rowIndex: Int,
    columnIndex: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val description = heatmapDescription(day, locale)
    val shape = RoundedCornerShape(4.dp)
    val level = day.level
    val emptyBorder = heatmapEmptyBorderColor(scheme)
    val selectedBorder = if (level != null) {
        heatmapContentColor(scheme, level)
    } else {
        scheme.primary
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .then(
                if (day.future) {
                    Modifier
                } else if (level != null) {
                    Modifier.background(heatmapFillColor(scheme, level))
                } else if (!selected) {
                    Modifier.border(1.dp, emptyBorder, shape)
                } else {
                    Modifier
                },
            )
            .then(
                if (selected && !day.future) {
                    Modifier.border(2.dp, selectedBorder, shape)
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) {
                contentDescription = description
                this.selected = selected
                collectionItemInfo = CollectionItemInfo(
                    rowIndex = rowIndex,
                    rowSpan = 1,
                    columnIndex = columnIndex,
                    columnSpan = 1,
                )
            },
    )
}

@Composable
private fun MonthHeatmap(
    month: YearMonth,
    weeks: List<List<LocalDate>>,
    historyByDate: Map<LocalDate, DailyDeviceUsage>,
    maxUsage: Long,
    selectedDate: LocalDate,
    today: LocalDate,
    locale: Locale,
    onDaySelected: (LocalDate) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                collectionInfo = CollectionInfo(
                    rowCount = weeks.size,
                    columnCount = CalendarWeekdays.size,
                )
            },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gridWidth = maxOf(
                maxWidth,
                MinHeatmapCellWidth * 7 + HeatmapCellGap * 6,
            )
            val scrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
            ) {
                Column(
                    modifier = Modifier.width(gridWidth),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(HeatmapCellGap),
                    ) {
                        CalendarWeekdays.forEach { weekday ->
                            Text(
                                text = weekday.getDisplayName(TextStyle.SHORT, locale),
                                modifier = Modifier.weight(1f),
                                color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                    weeks.forEachIndexed { weekIndex, week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(HeatmapCellGap),
                        ) {
                            week.forEachIndexed { columnIndex, date ->
                                if (YearMonth.from(date) != month) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(MonthCellHeight),
                                    )
                                } else {
                                    MonthHeatmapCell(
                                        day = heatmapDay(date, historyByDate, maxUsage, today),
                                        selected = date == selectedDate,
                                        locale = locale,
                                        rowIndex = weekIndex,
                                        columnIndex = columnIndex,
                                        onDaySelected = onDaySelected,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeatmapCell(
    day: HeatmapDay,
    selected: Boolean,
    locale: Locale,
    rowIndex: Int,
    columnIndex: Int,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val description = heatmapDescription(day, locale)
    val shape = RoundedCornerShape(8.dp)
    val level = day.level
    val future = day.future
    val clickable = !future
    val emptyBorder = heatmapEmptyBorderColor(scheme)
    val selectedBorder = if (level != null) {
        heatmapContentColor(scheme, level)
    } else {
        scheme.primary
    }
    val cellModifier = modifier
        .height(MonthCellHeight)
        .clip(shape)
        .then(
            when {
                future -> Modifier
                level != null -> Modifier.background(heatmapFillColor(scheme, level))
                !selected -> Modifier.border(1.dp, emptyBorder, shape)
                else -> Modifier
            },
        )
        .then(
            if (selected && !future) {
                Modifier.border(2.dp, selectedBorder, shape)
            } else {
                Modifier
            },
        )
        .then(
            if (clickable) {
                Modifier.roundedClickable(shape) { onDaySelected(day.date) }
            } else {
                Modifier
            },
        )
        .semantics(mergeDescendants = true) {
            contentDescription = description
            if (clickable) role = Role.Button
            this.selected = selected
            collectionItemInfo = CollectionItemInfo(
                rowIndex = rowIndex,
                rowSpan = 1,
                columnIndex = columnIndex,
                columnSpan = 1,
            )
        }

    Box(
        modifier = cellModifier,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.date.dayOfMonth.toString(),
            color = when {
                day.future -> scheme.onSurfaceVariant.copy(alpha = 0.38f)
                level != null -> heatmapContentColor(scheme, level)
                else -> scheme.onSurfaceVariant
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = when {
                day.isToday -> FontWeight.Bold
                selected -> FontWeight.SemiBold
                day.future -> FontWeight.Normal
                else -> FontWeight.Medium
            },
        )
    }
}

@Composable
private fun HeatmapLegend() {
    val scheme = MaterialTheme.colorScheme
    val emptyShape = RoundedCornerShape(3.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(emptyShape)
                .border(1.dp, heatmapEmptyBorderColor(scheme), emptyShape),
        )
        Text(
            text = stringResource(R.string.history_no_data),
            color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.history_less),
            color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        listOf(0, 1, 2, 3, 4).forEach { level ->
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(emptyShape)
                    .background(heatmapFillColor(scheme, level)),
            )
        }
        Text(
            text = stringResource(R.string.history_more),
            color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private data class HeatmapDay(
    val date: LocalDate,
    val isToday: Boolean,
    val usageMillis: Long,
    val recorded: Boolean,
    val level: Int?,
    val future: Boolean,
)

private fun heatmapDay(
    date: LocalDate,
    historyByDate: Map<LocalDate, DailyDeviceUsage>,
    maxUsage: Long,
    today: LocalDate,
): HeatmapDay {
    val future = date.isAfter(today)
    val usage = if (future) {
        null
    } else {
        historyByDate[date]?.takeIf { it.recorded }
    }
    return HeatmapDay(
        date = date,
        isToday = date == today,
        usageMillis = usage?.totalUsageMillis ?: 0L,
        recorded = usage != null,
        level = usage?.let { heatmapLevel(it.totalUsageMillis, maxUsage) },
        future = future,
    )
}

@Composable
private fun heatmapDescription(day: HeatmapDay, locale: Locale): String {
    val date = day.date.formatWeekdayDate(locale)
    return when {
        day.future -> stringResource(R.string.history_heatmap_day_future, date)
        day.recorded -> stringResource(
            R.string.history_heatmap_day_usage,
            date,
            durationText(day.usageMillis),
        )
        else -> stringResource(R.string.history_heatmap_day_no_data, date)
    }
}
