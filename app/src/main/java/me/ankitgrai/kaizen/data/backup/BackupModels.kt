package me.ankitgrai.kaizen.data.backup

import me.ankitgrai.kaizen.data.local.AppCategoryOverrideEntity
import me.ankitgrai.kaizen.data.local.CustomCategoryEntity
import me.ankitgrai.kaizen.data.local.DailyAppUsageEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyAppCoverageEntity
import me.ankitgrai.kaizen.data.local.HourlyAppUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyDeviceUsageEntity
import me.ankitgrai.kaizen.data.local.ReelHourEntity
import me.ankitgrai.kaizen.data.local.ReelSessionEntity

const val BACKUP_FORMAT = "kaizen-backup"
const val BACKUP_VERSION = 2

class BackupException(message: String) : Exception(message)

data class BackupSettings(
    val screenTimeTargetMinutes: Int,
    val reelApps: List<String>,
    val reelAppsSeen: List<String>?,
    val themeId: String,
    val themeMode: String,
    val oled: Boolean,
    val widgetOpacityPercent: Int,
    val graphStyle: String,
)

data class BackupFile(
    val exportedAt: Long,
    val dailyDeviceUsage: List<DailyDeviceUsageEntity>,
    val dailyAppUsage: List<DailyAppUsageEntity>,
    val hourlyDeviceUsage: List<HourlyDeviceUsageEntity>,
    val hourlyAppUsage: List<HourlyAppUsageEntity>,
    val hourlyAppCoverage: List<HourlyAppCoverageEntity>,
    val reelSessions: List<ReelSessionEntity>,
    val reelHourCounts: List<ReelHourEntity>,
    val customCategories: List<CustomCategoryEntity>,
    val appCategoryOverrides: List<AppCategoryOverrideEntity>,
    val settings: BackupSettings,
) {
    val summary: BackupSummary
        get() = BackupSummary(
            trackedDays = dailyDeviceUsage.size,
            reelSwipes = reelSessions.sumOf { it.swipeCount.toLong() },
            customCategories = customCategories.size,
        )
}

data class BackupSummary(
    val trackedDays: Int,
    val reelSwipes: Long,
    val customCategories: Int,
)
