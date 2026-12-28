package me.ankitgrai.kaizen.data.usage

import java.time.LocalDate

data class AppDayUsage(
    val date: LocalDate,
    val packageName: String,
    val totalUsageMillis: Long
)

data class HourlyDeviceUsage(
    val date: LocalDate,
    val hour: Int,
    val totalUsageMillis: Long
)

data class HourlyAppUsage(
    val date: LocalDate,
    val hour: Int,
    val packageName: String,
    val totalUsageMillis: Long,
)

data class AppHourlyUsage(
    val hours: List<HourlyAppUsage> = emptyList(),
    val available: Boolean = false,
)

data class DailyDeviceMetrics(
    val date: LocalDate,
    val unlockCount: Int,
    val firstPickupMinute: Int? = null,
)

/**
 * Days the event log still covers.
 * [earliestObserved] is null when Android returned no events.
 * Dates before that were not seen and must not be written as zero.
 */
data class ObservedUsage(
    val earliestObserved: LocalDate?,
    val deviceTotals: Map<LocalDate, Long>,
    val appTotals: List<AppDayUsage>,
    val hourTotals: List<HourlyDeviceUsage> = emptyList(),
    val appHourTotals: List<HourlyAppUsage> = emptyList(),
    val deviceMetrics: List<DailyDeviceMetrics> = emptyList(),
)
