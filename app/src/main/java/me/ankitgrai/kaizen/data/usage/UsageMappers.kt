package me.ankitgrai.kaizen.data.usage

import java.time.LocalDate
import me.ankitgrai.kaizen.data.local.DailyAppUsageEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceMetricsEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyAppUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyDeviceUsageEntity

internal fun DailyDeviceUsageEntity.toDailyDeviceUsage() = DailyDeviceUsage(
    date = LocalDate.parse(date),
    totalUsageMillis = totalUsageMillis,
)

internal fun HourlyDeviceUsageEntity.toHourlyDeviceUsage() = HourlyDeviceUsage(
    date = LocalDate.parse(date),
    hour = hour,
    totalUsageMillis = totalUsageMillis,
)

internal fun HourlyAppUsageEntity.toHourlyAppUsage() = HourlyAppUsage(
    date = LocalDate.parse(date),
    hour = hour,
    packageName = packageName,
    totalUsageMillis = totalUsageMillis,
)

internal fun DailyAppUsageEntity.toDailyAppUsage() = DailyAppUsage(
    date = LocalDate.parse(date),
    packageName = packageName,
    totalTimeInForeground = totalUsageMillis,
)

internal fun DailyDeviceMetricsEntity.toDailyDeviceMetrics() = DailyDeviceMetrics(
    date = LocalDate.parse(date),
    unlockCount = unlockCount,
    firstPickupMinute = firstPickupMinute,
)
