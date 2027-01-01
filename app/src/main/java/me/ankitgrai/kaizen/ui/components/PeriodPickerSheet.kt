package me.ankitgrai.kaizen.ui.components

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowLeft
import androidx.compose.material.icons.automirrored.outlined.ArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.canPageToMonth
import me.ankitgrai.kaizen.domain.canPageToYear
import me.ankitgrai.kaizen.domain.dateForPick
import me.ankitgrai.kaizen.domain.formatMonthYear
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.monthGrid
import me.ankitgrai.kaizen.domain.periodLabel
import me.ankitgrai.kaizen.domain.sameWeek
import me.ankitgrai.kaizen.ui.theme.KaizenTheme

private val CalendarWeekdays = listOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodPickerSheet(
    period: UsagePeriod,
    selected: LocalDate,
    today: LocalDate,
    locale: Locale,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = null,
    ) {
        PeriodPickerContent(
            period = period,
            selected = selected,
            today = today,
            locale = locale,
            onSelect = onSelect,
        )
    }
}

@Composable
private fun PeriodPickerContent(
    period: UsagePeriod,
    selected: LocalDate,
    today: LocalDate,
    locale: Locale,
    onSelect: (LocalDate) -> Unit,
) {
    val onCurrent = when (period) {
        UsagePeriod.DAY -> selected == today
        UsagePeriod.WEEK -> sameWeek(selected, today)
        UsagePeriod.MONTH -> YearMonth.from(selected) == YearMonth.from(today)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 12.dp, bottom = 14.dp)
                .size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)),
        )
        Text(
            text = pickerTitle(period),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = selectionHeadline(period, selected, locale),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 2.dp, bottom = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        when (period) {
            UsagePeriod.DAY, UsagePeriod.WEEK -> DayWeekPicker(
                period = period,
                selected = selected,
                today = today,
                locale = locale,
                onSelect = onSelect,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            UsagePeriod.MONTH -> MonthPicker(
                selected = selected,
                today = today,
                locale = locale,
                onSelect = onSelect,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (onCurrent) {
            Text(
                text = currentCaption(period),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp, bottom = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            Button(
                onClick = { onSelect(today) },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            ) {
                Text(
                    text = currentPeriodAction(period),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun DayWeekPicker(
    period: UsagePeriod,
    selected: LocalDate,
    today: LocalDate,
    locale: Locale,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(YearMonth.from(selected)) }
    Column(modifier = modifier.fillMaxWidth()) {
        PickerHeader(
            title = visible.atDay(1).formatMonthYear(locale),
            canGoForward = canPageToMonth(visible.plusMonths(1), today),
            previousDescription = stringResource(R.string.period_previous_month),
            nextDescription = stringResource(R.string.period_next_month),
            onPrevious = { visible = visible.minusMonths(1) },
            onNext = { visible = visible.plusMonths(1) },
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gridWidth = maxOf(maxWidth, MinDayCellWidth * 7)
            val scrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
            ) {
                Column(modifier = Modifier.width(gridWidth)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 4.dp),
                    ) {
                        CalendarWeekdays.forEach { day ->
                            Text(
                                text = day.getDisplayName(TextStyle.SHORT, locale),
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                    monthGrid(visible).chunked(7).forEach { week ->
                        val highlighted = period == UsagePeriod.WEEK && sameWeek(week.first(), selected)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 1.dp)
                                .background(
                                    if (highlighted) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    } else {
                                        Color.Transparent
                                    },
                                    RoundedCornerShape(22.dp),
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            week.forEach { date ->
                                DayCell(
                                    date = date,
                                    inMonth = date.month == visible.month && date.year == visible.year,
                                    selected = date == selected,
                                    isToday = date == today,
                                    enabled = !date.isAfter(today),
                                    locale = locale,
                                    onClick = { onSelect(date) },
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

private val MinDayCellWidth = 48.dp

@Composable
private fun MonthPicker(
    selected: LocalDate,
    today: LocalDate,
    locale: Locale,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var year by remember { mutableIntStateOf(selected.year) }
    val selectedMonth = YearMonth.from(selected)
    val currentMonth = YearMonth.from(today)
    Column(modifier = modifier.fillMaxWidth()) {
        PickerHeader(
            title = year.toString(),
            canGoForward = canPageToYear(year + 1, today),
            previousDescription = stringResource(R.string.period_previous_year),
            nextDescription = stringResource(R.string.period_next_year),
            onPrevious = { year -= 1 },
            onNext = { year += 1 },
        )
        Column(
            modifier = Modifier.padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Month.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { month ->
                        val yearMonth = YearMonth.of(year, month)
                        MonthCell(
                            label = month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                            description = yearMonth.atDay(1).formatMonthYear(locale),
                            selected = yearMonth == selectedMonth,
                            current = yearMonth == currentMonth,
                            enabled = canPageToMonth(yearMonth, today),
                            onClick = {
                                onSelect(
                                    dateForPick(
                                        UsagePeriod.MONTH,
                                        yearMonth.atDay(1),
                                        selected,
                                        today,
                                    ),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerHeader(
    title: String,
    canGoForward: Boolean,
    previousDescription: String,
    nextDescription: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PagerIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowLeft,
            description = previousDescription,
            enabled = true,
            onClick = onPrevious,
        )
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        PagerIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowRight,
            description = nextDescription,
            enabled = canGoForward,
            onClick = onNext,
        )
    }
}

@Composable
private fun PagerIconButton(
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
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = scheme.onSurface.copy(alpha = if (enabled) 0.9f else 0.28f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    selected: Boolean,
    isToday: Boolean,
    enabled: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val content = when {
        selected -> scheme.onPrimary
        !enabled -> scheme.onSurface.copy(alpha = 0.28f)
        !inMonth -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
        isToday -> scheme.primary
        else -> scheme.onSurface
    }
    Box(
        modifier = modifier
            .height(48.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = describeDay(date, locale)
                this.selected = selected
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .then(
                    if (isToday && !selected) {
                        Modifier.border(1.5.dp, scheme.primary, CircleShape)
                    } else {
                        Modifier
                    },
                )
                .background(if (selected) scheme.primary else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = content,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected || isToday) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun MonthCell(
    label: String,
    description: String,
    selected: Boolean,
    current: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val container = when {
        selected -> scheme.primary
        else -> scheme.surfaceContainerHigh
    }
    val content = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.32f)
        selected -> scheme.onPrimary
        current -> scheme.primary
        else -> scheme.onSurface
    }
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(container)
            .then(
                if (current && !selected) {
                    Modifier.border(1.5.dp, scheme.primary, shape)
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = description
                this.selected = selected
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = content,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected || current) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun pickerTitle(period: UsagePeriod): String = stringResource(
    when (period) {
        UsagePeriod.DAY -> R.string.period_choose_day
        UsagePeriod.WEEK -> R.string.period_choose_week
        UsagePeriod.MONTH -> R.string.period_choose_month
    },
)

private fun selectionHeadline(period: UsagePeriod, selected: LocalDate, locale: Locale): String =
    when (period) {
        UsagePeriod.DAY -> selected.formatWeekdayDate(locale)
        UsagePeriod.WEEK, UsagePeriod.MONTH -> periodLabel(selected, period, locale)
    }

@Composable
private fun currentPeriodAction(period: UsagePeriod): String = stringResource(
    when (period) {
        UsagePeriod.DAY -> R.string.period_today
        UsagePeriod.WEEK -> R.string.period_this_week
        UsagePeriod.MONTH -> R.string.period_this_month
    },
)

@Composable
private fun currentCaption(period: UsagePeriod): String = stringResource(
    when (period) {
        UsagePeriod.DAY -> R.string.period_showing_today
        UsagePeriod.WEEK -> R.string.period_showing_this_week
        UsagePeriod.MONTH -> R.string.period_showing_this_month
    },
)

private fun describeDay(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", locale))

@Preview
@Composable
private fun PeriodPickerPreview() {
    KaizenTheme(darkTheme = true) {
        PeriodPickerContent(
            period = UsagePeriod.WEEK,
            selected = LocalDate.of(2026, 11, 10),
            today = LocalDate.of(2026, 11, 17),
            locale = Locale.US,
            onSelect = {},
        )
    }
}
