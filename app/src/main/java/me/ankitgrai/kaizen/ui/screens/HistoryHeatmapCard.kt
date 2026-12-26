package me.ankitgrai.kaizen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowLeft
import androidx.compose.material.icons.automirrored.outlined.ArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import me.ankitgrai.kaizen.data.usage.DailyDeviceUsage
import me.ankitgrai.kaizen.domain.canPageToMonth
import me.ankitgrai.kaizen.domain.formatDuration
import me.ankitgrai.kaizen.domain.formatMonthYear
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.heatmapLevel
import me.ankitgrai.kaizen.domain.heatmapMonthWeeks
import me.ankitgrai.kaizen.domain.heatmapWeeks
import me.ankitgrai.kaizen.ui.design.SelectableChip
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor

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

@Composable
internal fun HistoryHeatmapCard(
    days: List<DailyDeviceUsage>,
    selectedDate: LocalDate,
    today: LocalDate,
    locale: Locale,
    onDaySelected: (LocalDate) -> Unit,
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chartSurfaceColor())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Calendar heatmap",
                    color = scheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (showMonth) "Monthly intensity" else "Last 12 weeks",
                    color = scheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SelectableChip(
                    label = "12 weeks",
                    selected = !showMonth,
                    onClick = { showMonth = false },
                    selectedContainer = scheme.primary,
                    unselectedContainer = scheme.surfaceContainerHigh,
                    selectedContent = scheme.onPrimary,
                    unselectedContent = scheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    selectedFontWeight = FontWeight.SemiBold,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                )
                SelectableChip(
                    label = "Month",
                    selected = showMonth,
                    onClick = { showMonth = true },
                    selectedContainer = scheme.primary,
                    unselectedContainer = scheme.surfaceContainerHigh,
                    selectedContent = scheme.onPrimary,
                    unselectedContent = scheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    selectedFontWeight = FontWeight.SemiBold,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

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
                onDaySelected = onDaySelected,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Tap a day to open it in History",
                modifier = Modifier.weight(1f),
                color = scheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HeatmapLegend()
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
            description = "Previous month",
            enabled = canGoPrevious,
            onClick = onPrevious,
        )
        Text(
            text = month.atDay(1).formatMonthYear(locale),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        HeatmapNavButton(
            icon = Icons.AutoMirrored.Outlined.ArrowRight,
            description = "Next month",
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
            .size(32.dp)
            .clip(CircleShape)
            .background(scheme.surfaceContainerHigh)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = scheme.onSurface.copy(alpha = if (enabled) 0.9f else 0.28f),
            modifier = Modifier.size(18.dp),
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
    onDaySelected: (LocalDate) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    modifier = Modifier.width(12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                weeks.forEach { week ->
                    WeekHeatmapCell(
                        day = heatmapDay(week[rowIndex], historyByDate, maxUsage, today),
                        selected = week[rowIndex] == selectedDate,
                        locale = locale,
                        onDaySelected = onDaySelected,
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
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(4.dp)
    val clickable = !day.future
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(heatmapCellColor(day))
            .then(
                if (selected) {
                    Modifier.border(1.5.dp, scheme.onSurface, shape)
                } else {
                    Modifier
                }
            )
            .then(
                if (clickable) {
                    Modifier.clickable { onDaySelected(day.date) }
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = true) {
                if (clickable) role = Role.Button
                contentDescription = heatmapDescription(day, locale)
                this.selected = selected
            }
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CalendarWeekdays.forEach { weekday ->
                Text(
                    text = weekday.getDisplayName(TextStyle.SHORT, locale),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        weeks.forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                week.forEach { date ->
                    if (YearMonth.from(date) != month) {
                        Spacer(modifier = Modifier.weight(1f).height(38.dp))
                    } else {
                        MonthHeatmapCell(
                            day = heatmapDay(date, historyByDate, maxUsage, today),
                            selected = date == selectedDate,
                            locale = locale,
                            onDaySelected = onDaySelected,
                            modifier = Modifier.weight(1f),
                        )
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
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    val clickable = !day.future
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(heatmapCellColor(day))
            .then(
                if (selected) {
                    Modifier.border(2.dp, scheme.onSurface, shape)
                } else {
                    Modifier
                }
            )
            .then(
                if (clickable) {
                    Modifier.clickable { onDaySelected(day.date) }
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = true) {
                if (clickable) role = Role.Button
                contentDescription = heatmapDescription(day, locale)
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.date.dayOfMonth.toString(),
            color = heatmapContentColor(day),
            fontSize = 12.sp,
            fontWeight = when {
                day.isToday -> FontWeight.Bold
                selected -> FontWeight.SemiBold
                else -> FontWeight.Medium
            },
        )
    }
}

@Composable
private fun HeatmapLegend() {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "Less",
            color = scheme.onSurfaceVariant,
            fontSize = 10.sp,
        )
        listOf(0, 1, 2, 3, 4).forEach { level ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(heatmapLevelColor(level, future = false))
            )
        }
        Text(
            text = "More",
            color = scheme.onSurfaceVariant,
            fontSize = 10.sp,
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
private fun heatmapCellColor(day: HeatmapDay): Color =
    heatmapLevelColor(day.level, day.future)

@Composable
private fun heatmapLevelColor(level: Int?, future: Boolean): Color {
    val scheme = MaterialTheme.colorScheme
    return when {
        level == null -> scheme.onSurface.copy(alpha = if (future) 0.04f else 0.08f)
        level == 0 -> scheme.primary.copy(alpha = 0.12f)
        else -> scheme.primary.copy(alpha = 0.25f + (level - 1) * 0.25f)
    }
}

@Composable
private fun heatmapContentColor(day: HeatmapDay): Color {
    val scheme = MaterialTheme.colorScheme
    return when {
        day.future -> scheme.onSurface.copy(alpha = 0.32f)
        day.level != null && day.level >= 3 -> scheme.onPrimary
        day.recorded -> scheme.onSurface
        else -> scheme.onSurfaceVariant
    }
}

private fun heatmapDescription(day: HeatmapDay, locale: Locale): String {
    val date = day.date.formatWeekdayDate(locale)
    return when {
        day.future -> "$date: Future day"
        day.recorded -> "$date: ${formatDuration(day.usageMillis)}"
        else -> "$date: No usage data"
    }
}
