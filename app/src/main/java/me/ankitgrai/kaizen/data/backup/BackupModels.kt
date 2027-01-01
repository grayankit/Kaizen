package me.ankitgrai.kaizen.data.backup

import androidx.annotation.StringRes
import me.ankitgrai.kaizen.data.LocalizedException
import me.ankitgrai.kaizen.data.local.AppCategoryOverrideEntity
import me.ankitgrai.kaizen.data.local.CustomCategoryEntity
import me.ankitgrai.kaizen.data.local.DailyAppUsageEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceMetricsEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyAppCoverageEntity
import me.ankitgrai.kaizen.data.local.HourlyAppUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyDeviceUsageEntity
import me.ankitgrai.kaizen.data.local.ReelHourEntity
import me.ankitgrai.kaizen.data.local.ReelSessionEntity
import me.ankitgrai.kaizen.settings.GoalAlertSettings

const val BACKUP_FORMAT = "kaizen-backup"
const val BACKUP_VERSION = 4

class BackupException(@StringRes messageRes: Int) : LocalizedException(messageRes)

data class BackupSettings(
    val screenTimeTargetMinutes: Int,
    val reelApps: List<String>,
    val reelAppsSeen: List<String>?,
    val themeId: String,
    val themeMode: String,
    val oled: Boolean,
    val widgetOpacityPercent: Int,
    val graphStyle: String,
    val categoryGoals: Map<String, Int> = emptyMap(),
    val appGoals: Map<String, Int> = emptyMap(),
    val alerts: GoalAlertSettings = GoalAlertSettings(),
)

data class BackupFile(
    val exportedAt: Long,
    val dailyDeviceUsage: List<DailyDeviceUsageEntity>,
    val dailyAppUsage: List<DailyAppUsageEntity>,
    val dailyDeviceMetrics: List<DailyDeviceMetricsEntity> = emptyList(),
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
