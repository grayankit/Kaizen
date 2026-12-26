package me.ankitgrai.kaizen.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

const val HEATMAP_WEEKS = 12

fun heatmapWeeks(
    today: LocalDate,
    weeks: Int = HEATMAP_WEEKS,
): List<List<LocalDate>> {
    require(weeks > 0) { "Weeks must be greater than zero." }
    val currentWeekStart = today.with(DayOfWeek.MONDAY)
    val firstWeekStart = currentWeekStart.minusWeeks((weeks - 1).toLong())
    return List(weeks) { index ->
        weekDates(firstWeekStart.plusWeeks(index.toLong()))
    }
}

fun heatmapMonthWeeks(month: YearMonth): List<List<LocalDate>> =
    monthGrid(month)
        .chunked(7)
        .filter { week -> week.any { YearMonth.from(it) == month } }

fun heatmapLevel(usageMillis: Long, maxUsageMillis: Long): Int {
    if (usageMillis <= 0L) return 0
    if (maxUsageMillis <= 0L) return 1
    val ratio = usageMillis.toDouble() / maxUsageMillis.toDouble()
    return when {
        ratio <= 0.25 -> 1
        ratio <= 0.5 -> 2
        ratio <= 0.75 -> 3
        else -> 4
    }
}
