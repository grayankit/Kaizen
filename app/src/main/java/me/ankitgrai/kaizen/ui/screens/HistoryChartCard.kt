package me.ankitgrai.kaizen.ui.screens

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.ui.durationText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.Locale
import me.ankitgrai.kaizen.data.usage.DailyDeviceUsage
import me.ankitgrai.kaizen.data.usage.HourlyDeviceUsage
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.formatShortDayMonth
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.formatWeekdayShort
import me.ankitgrai.kaizen.domain.isFutureHour
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.ui.components.HourUsageDetail
import me.ankitgrai.kaizen.ui.components.HourlyUsageChart
import me.ankitgrai.kaizen.ui.design.BarChartStyle
import me.ankitgrai.kaizen.ui.design.CenteredProgress
import me.ankitgrai.kaizen.ui.design.LineChartStyle
import me.ankitgrai.kaizen.ui.design.LineEntry
import me.ankitgrai.kaizen.ui.design.SelectableUsageChart
import me.ankitgrai.kaizen.ui.design.UsageDetailCard
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.viewmodel.DayHoursUiState
import me.ankitgrai.kaizen.viewmodel.HistoryUiState

@Composable
internal fun HistoryChartCard(
    historyState: HistoryUiState,
    selectedPeriod: UsagePeriod,
    periodDate: LocalDate,
    chartDays: List<DailyDeviceUsage>,
    selectedDay: DailyDeviceUsage?,
    dayHoursState: DayHoursUiState,
    selectedHour: Int,
    today: LocalDate,
    locale: Locale,
    onHourSelected: (Int) -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    onRetry: () -> Unit = {},
) {
    val targetUsageMillis = LocalScreenTimeSettings.current?.targetMillis
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chartSurfaceColor())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = chartHeading(selectedPeriod),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        HistoryChartBody(
            historyState = historyState,
            selectedPeriod = selectedPeriod,
            periodDate = periodDate,
            chartDays = chartDays,
            selectedDay = selectedDay,
            dayHoursState = dayHoursState,
            selectedHour = selectedHour,
            today = today,
            locale = locale,
            onHourSelected = onHourSelected,
            onDaySelected = onDaySelected,
            onRetry = onRetry,
            targetUsageMillis = targetUsageMillis,
        )
    }
}

@Composable
private fun chartHeading(period: UsagePeriod): String = stringResource(
    when (period) {
        UsagePeriod.DAY -> R.string.usage_by_hour
        UsagePeriod.WEEK -> R.string.daily_screen_time
        UsagePeriod.MONTH -> R.string.usage_by_day
    },
)

@Composable
private fun HistoryChartBody(
    historyState: HistoryUiState,
    selectedPeriod: UsagePeriod,
    periodDate: LocalDate,
    chartDays: List<DailyDeviceUsage>,
    selectedDay: DailyDeviceUsage?,
    dayHoursState: DayHoursUiState,
    selectedHour: Int,
    today: LocalDate,
    locale: Locale,
    onHourSelected: (Int) -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    onRetry: () -> Unit,
    targetUsageMillis: Long?,
) {
    if (historyState.isLoading && historyState.days.isEmpty()) {
        CenteredProgress(height = 150.dp)
        return
    }
    val error = historyState.error
    if (error != null) {
        HistoryError(error, onRetry)
        return
    }
    if (selectedPeriod == UsagePeriod.DAY) {
        DayHistoryBody(
            date = periodDate,
            hours = dayHoursState.hours,
            selectedHour = selectedHour,
            today = today,
            hoursReady = hoursReady(dayHoursState, periodDate),
            hoursAvailable = hoursAvailable(dayHoursState, periodDate),
            hoursError = dayHoursState.error,
            selectedHourUsage = dayHoursState.hours.firstOrNull { it.hour == selectedHour },
            locale = locale,
            onHourSelected = onHourSelected,
            onRetry = onRetry,
        )
    } else {
        PeriodHistoryBody(
            chartDays = chartDays,
            selectedDay = selectedDay,
            today = today,
            period = selectedPeriod,
            locale = locale,
            targetUsageMillis = targetUsageMillis,
            onDaySelected = onDaySelected,
        )
    }
}

@Composable
private fun HistoryError(message: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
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
}

private fun hoursReady(state: DayHoursUiState, periodDate: LocalDate): Boolean {
    return state.date == periodDate && !state.isLoading
}

private fun hoursAvailable(state: DayHoursUiState, periodDate: LocalDate): Boolean {
    return hoursReady(state, periodDate) && state.available
}

@Composable
private fun DayHistoryBody(
    date: LocalDate,
    hours: List<HourlyDeviceUsage>,
    selectedHour: Int,
    today: LocalDate,
    hoursReady: Boolean,
    hoursAvailable: Boolean,
    hoursError: String?,
    selectedHourUsage: HourlyDeviceUsage?,
    locale: Locale,
    onHourSelected: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    if (!hoursReady) {
        CenteredProgress(height = 150.dp)
        return
    }
    if (hoursError != null) {
        HistoryError(hoursError, onRetry)
        return
    }
    if (!hoursAvailable) {
        Text(
            text = stringResource(R.string.hourly_data_unavailable),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    HourlyUsageChart(
        date = date,
        usageByHour = hours.associate { it.hour to it.totalUsageMillis },
        selectedHour = selectedHour,
        today = today,
        onHourSelected = onHourSelected,
    )
    if (selectedHour in 0..23) {
        HourUsageDetail(
            hour = selectedHour,
            usageMillis = selectedHourUsage?.totalUsageMillis,
            recorded = hourRecorded(date, selectedHour, selectedHourUsage, today),
            locale = locale,
        )
    }
}

private fun hourRecorded(
    date: LocalDate,
    hour: Int,
    usage: HourlyDeviceUsage?,
    today: LocalDate,
): Boolean {
    return usage != null && !isFutureHour(date, hour, today)
}

@Composable
private fun PeriodHistoryBody(
    chartDays: List<DailyDeviceUsage>,
    selectedDay: DailyDeviceUsage?,
    today: LocalDate,
    period: UsagePeriod,
    locale: Locale,
    targetUsageMillis: Long?,
    onDaySelected: (LocalDate) -> Unit,
) {
    if (chartDays.none { it.recorded && it.totalUsageMillis > 0L }) {
        Text(
            text = if (chartDays.none { it.recorded }) {
                stringResource(R.string.no_usage_recorded)
            } else {
                stringResource(R.string.no_screen_time_recorded)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    HistoryUsageChart(
        days = chartDays,
        selectedDate = selectedDay?.date,
        today = today,
        period = period,
        targetUsageMillis = targetUsageMillis,
        onDaySelected = onDaySelected,
    )
    val day = selectedDay ?: return
    UsageDetailCard(
        title = day.date.formatWeekdayDate(locale),
        subtitle = dayDetailSubtitle(day, today),
        value = dayDetailValue(day),
    )
}

@Composable
private fun dayDetailSubtitle(day: DailyDeviceUsage, today: LocalDate): String = when {
    !day.recorded -> stringResource(R.string.no_data_saved)
    day.date == today -> stringResource(R.string.today_screen_time)
    else -> stringResource(R.string.screen_time_label)
}

@Composable
private fun dayDetailValue(day: DailyDeviceUsage): String {
    return if (day.recorded) durationText(day.totalUsageMillis) else "—"
}

@Composable
private fun HistoryUsageChart(
    days: List<DailyDeviceUsage>,
    selectedDate: LocalDate?,
    today: LocalDate,
    period: UsagePeriod,
    targetUsageMillis: Long?,
    onDaySelected: (LocalDate) -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    SelectableUsageChart(
        entries = days.map { day ->
            val selected = day.date == selectedDate
            val future = day.date.isAfter(today)
            LineEntry(
                id = day.date.toString(),
                label = when (period) {
                    UsagePeriod.DAY -> day.date.formatShortDayMonth(locale)
                    UsagePeriod.WEEK -> day.date.formatWeekdayShort(locale)
                    UsagePeriod.MONTH -> if (day.date.dayOfMonth % 5 == 0 || selected) {
                        day.date.dayOfMonth.toString()
                    } else {
                        ""
                    }
                },
                value = day.totalUsageMillis.toFloat(),
                available = day.recorded && !future,
                clickable = !future,
                contentDescription = stringResource(
                    R.string.chart_point_description,
                    day.date.formatWeekdayDate(locale),
                    if (day.recorded) {
                        durationText(day.totalUsageMillis)
                    } else {
                        stringResource(R.string.no_usage_data)
                    },
                ),
            )
        },
        selectedId = selectedDate?.toString(),
        onSelected = { onDaySelected(LocalDate.parse(it)) },
        lineStyle = LineChartStyle.History,
        barStyle = BarChartStyle.HistoryDays,
        targetValue = targetUsageMillis?.toFloat(),
    )
}
