package me.ankitgrai.kaizen.domain

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt
import me.ankitgrai.kaizen.data.usage.DailyDeviceMetrics
import me.ankitgrai.kaizen.data.usage.DailyDeviceUsage

data class WeeklyCheckInValues(
    val averageScreenTimeMillis: Long? = null,
    val averagePickups: Int? = null,
    val reelSwipes: Int = 0,
    val mostUsedApp: String? = null,
)

data class WeeklyCheckIn(
    val thisWeek: WeeklyCheckInValues,
    val lastWeek: WeeklyCheckInValues,
)

/**
 * Compares Monday-based this week (up to [today]) with the full previous week.
 * Missing device days and metrics are left out of averages, never counted as zero.
 */
fun weeklyCheckIn(
    today: LocalDate,
    deviceDays: List<DailyDeviceUsage>,
    metrics: List<DailyDeviceMetrics>,
    reelSwipesByDate: Map<LocalDate, Int>,
    thisWeekMostUsedApp: String?,
    lastWeekMostUsedApp: String?,
): WeeklyCheckIn {
    val thisStart = today.with(DayOfWeek.MONDAY)
    val lastStart = thisStart.minusWeeks(1)
    val lastEnd = thisStart.minusDays(1)
    return WeeklyCheckIn(
        thisWeek = weeklyValues(
            start = thisStart,
            end = today,
            deviceDays = deviceDays,
            metrics = metrics,
            reelSwipesByDate = reelSwipesByDate,
            mostUsedApp = thisWeekMostUsedApp,
        ),
        lastWeek = weeklyValues(
            start = lastStart,
            end = lastEnd,
            deviceDays = deviceDays,
            metrics = metrics,
            reelSwipesByDate = reelSwipesByDate,
            mostUsedApp = lastWeekMostUsedApp,
        ),
    )
}

private fun weeklyValues(
    start: LocalDate,
    end: LocalDate,
    deviceDays: List<DailyDeviceUsage>,
    metrics: List<DailyDeviceMetrics>,
    reelSwipesByDate: Map<LocalDate, Int>,
    mostUsedApp: String?,
): WeeklyCheckInValues {
    val screenDays = deviceDays.filter { day ->
        day.recorded && !day.date.isBefore(start) && !day.date.isAfter(end)
    }
    val averageScreenTime = screenDays
        .takeIf { it.isNotEmpty() }
        ?.let { days -> days.sumOf { it.totalUsageMillis } / days.size }
    val weekMetrics = metrics.filter { metric ->
        !metric.date.isBefore(start) && !metric.date.isAfter(end)
    }
    val averagePickups = weekMetrics
        .takeIf { it.isNotEmpty() }
        ?.let { days ->
            (days.sumOf { it.unlockCount }.toDouble() / days.size).roundToInt()
        }
    val reelSwipes = reelSwipesByDate
        .filterKeys { date -> !date.isBefore(start) && !date.isAfter(end) }
        .values
        .sum()
    return WeeklyCheckInValues(
        averageScreenTimeMillis = averageScreenTime,
        averagePickups = averagePickups,
        reelSwipes = reelSwipes,
        mostUsedApp = mostUsedApp,
    )
}
