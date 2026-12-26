package me.ankitgrai.kaizen.domain

import java.time.LocalDate
import me.ankitgrai.kaizen.data.usage.DailyDeviceUsage

data class HistoryPeriod(
    val chartDays: List<DailyDeviceUsage>,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val selectedDay: DailyDeviceUsage?,
    val recordedDays: List<DailyDeviceUsage>,
    val totalUsage: Long,
    val averageUsage: Long,
)

fun historyPeriod(
    days: List<DailyDeviceUsage>,
    selectedPeriod: UsagePeriod,
    periodDate: LocalDate,
    selectedDate: LocalDate,
    today: LocalDate,
): HistoryPeriod {
    val historyByDate = days.associateBy { it.date }
    val chartDays = chartDates(selectedPeriod, periodDate).map { date ->
        historyByDate[date] ?: DailyDeviceUsage(
            date = date,
            totalUsageMillis = 0L,
            recorded = false,
        )
    }
    val recordedDays = chartDays.filter { recordedOn(it, today, historyByDate) }
    val totalUsage = recordedDays.sumOf { it.totalUsageMillis }
    return HistoryPeriod(
        chartDays = chartDays,
        periodStart = chartDays.first().date,
        periodEnd = chartDays.last().date.coerceAtMost(today),
        selectedDay = selectedChartDay(chartDays, selectedDate, today),
        recordedDays = recordedDays,
        totalUsage = totalUsage,
        averageUsage = averageUsage(recordedDays, totalUsage),
    )
}

private fun recordedOn(
    day: DailyDeviceUsage,
    today: LocalDate,
    historyByDate: Map<LocalDate, DailyDeviceUsage>,
): Boolean {
    return !day.date.isAfter(today) && historyByDate.containsKey(day.date)
}

fun selectedChartDay(
    chartDays: List<DailyDeviceUsage>,
    selectedDate: LocalDate,
    today: LocalDate,
): DailyDeviceUsage? {
    return chartDays.firstOrNull { it.date == selectedDate }
        ?: chartDays.lastOrNull { !it.date.isAfter(today) }
}

fun averageUsage(recordedDays: List<DailyDeviceUsage>, totalUsage: Long): Long {
    if (recordedDays.isEmpty()) return 0L
    return totalUsage / recordedDays.size
}
