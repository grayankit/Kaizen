package me.ankitgrai.kaizen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import me.ankitgrai.kaizen.domain.formatDuration
import me.ankitgrai.kaizen.domain.formatShortDayMonth
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.formatWeekdayShort
import me.ankitgrai.kaizen.domain.isFutureHour
import me.ankitgrai.kaizen.ui.components.HourUsageDetail
import me.ankitgrai.kaizen.ui.components.HourlyUsageChart
import me.ankitgrai.kaizen.ui.design.BarChartStyle
import me.ankitgrai.kaizen.ui.design.BarEntry
import me.ankitgrai.kaizen.ui.design.CenteredProgress
import me.ankitgrai.kaizen.ui.design.SelectableBarChart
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
) {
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
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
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
        )
    }
}

private fun chartHeading(period: UsagePeriod): String = when (period) {
    UsagePeriod.DAY -> "Usage by hour"
    UsagePeriod.WEEK -> "Daily screen time"
    UsagePeriod.MONTH -> "Usage by day"
}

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
) {
    if (historyState.isLoading && historyState.days.isEmpty()) {
        CenteredProgress(height = 150.dp)
        return
    }
    val error = historyState.error
    if (error != null) {
        HistoryError(error)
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
            selectedHourUsage = dayHoursState.hours.firstOrNull { it.hour == selectedHour },
            locale = locale,
            onHourSelected = onHourSelected,
        )
    } else {
        PeriodHistoryBody(
            chartDays = chartDays,
            selectedDay = selectedDay,
            today = today,
            period = selectedPeriod,
            locale = locale,
            onDaySelected = onDaySelected,
        )
    }
}

@Composable
private fun HistoryError(message: String) {
    Text(
        text = "Couldn't load your usage history.\n$message",
        color = MaterialTheme.colorScheme.error,
    )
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
    selectedHourUsage: HourlyDeviceUsage?,
    locale: Locale,
    onHourSelected: (Int) -> Unit,
) {
    if (!hoursReady) {
        CenteredProgress(height = 150.dp)
        return
    }
    if (!hoursAvailable) {
        Text(
            text = "Hourly usage isn't available for this day.",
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
    onDaySelected: (LocalDate) -> Unit,
) {
    HistoryUsageChart(
        days = chartDays,
        selectedDate = selectedDay?.date,
        today = today,
        period = period,
        onDaySelected = onDaySelected,
    )
    val day = selectedDay ?: return
    UsageDetailCard(
        title = day.date.formatWeekdayDate(locale),
        subtitle = dayDetailSubtitle(day, today),
        value = dayDetailValue(day),
    )
}

private fun dayDetailSubtitle(day: DailyDeviceUsage, today: LocalDate): String = when {
    !day.recorded -> "No usage data saved"
    day.date == today -> "Today's screen time"
    else -> "Screen time"
}

private fun dayDetailValue(day: DailyDeviceUsage): String {
    return if (day.recorded) formatDuration(day.totalUsageMillis) else "—"
}

@Composable
private fun HistoryUsageChart(
    days: List<DailyDeviceUsage>,
    selectedDate: LocalDate?,
    today: LocalDate,
    period: UsagePeriod,
    onDaySelected: (LocalDate) -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    SelectableBarChart(
        entries = days.map { day ->
            val selected = day.date == selectedDate
            BarEntry(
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
                showBar = day.recorded,
                clickable = !day.date.isAfter(today),
                contentDescription = "${day.date.formatWeekdayDate(locale)}, ${
                    if (day.recorded) formatDuration(day.totalUsageMillis) else "No usage data"
                }",
            )
        },
        selectedId = selectedDate?.toString(),
        onSelected = { onDaySelected(LocalDate.parse(it)) },
        style = BarChartStyle.HistoryDays,
    )
}
