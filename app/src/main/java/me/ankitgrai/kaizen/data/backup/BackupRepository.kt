package me.ankitgrai.kaizen.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.alerts.GoalAlertScheduler
import me.ankitgrai.kaizen.data.export.CsvExport
import me.ankitgrai.kaizen.data.export.CsvExportSummary
import me.ankitgrai.kaizen.data.local.AppCategoryOverrideEntity
import me.ankitgrai.kaizen.data.local.CustomCategoryEntity
import me.ankitgrai.kaizen.data.local.DailyAppUsageEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceMetricsEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyAppCoverageEntity
import me.ankitgrai.kaizen.data.local.HourlyAppUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyDeviceUsageEntity
import me.ankitgrai.kaizen.data.local.KaizenDatabase
import me.ankitgrai.kaizen.data.local.ReelHourEntity
import me.ankitgrai.kaizen.data.local.ReelSessionEntity
import me.ankitgrai.kaizen.settings.GoalSettings
import me.ankitgrai.kaizen.settings.GraphSettings
import me.ankitgrai.kaizen.settings.GraphStyle
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.ui.theme.AppThemeId
import me.ankitgrai.kaizen.ui.theme.ThemeMode
import me.ankitgrai.kaizen.ui.theme.ThemeSelection
import me.ankitgrai.kaizen.ui.theme.ThemeSettingsStore
import me.ankitgrai.kaizen.widget.WidgetSettings

class BackupRepository(context: Context) {
    private val appContext = context.applicationContext
    private val database = KaizenDatabase.get(appContext)
    private val dao = database.backupDao()

    suspend fun exportTo(uri: Uri): BackupFile {
        val backup = createBackup()
        val text = BackupCodec.encode(backup)
        withContext(Dispatchers.IO) {
            val output = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: throw BackupException(R.string.backup_open_write_failed)
            output.bufferedWriter(Charsets.UTF_8).use { writer -> writer.write(text) }
        }
        return backup
    }

    suspend fun exportCsvTo(uri: Uri): CsvExportSummary {
        val backup = createBackup()
        return withContext(Dispatchers.IO) {
            val output = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: throw BackupException(R.string.backup_open_write_failed)
            output.use { stream -> CsvExport.writeZip(backup, stream) }
        }
    }

    suspend fun readFrom(uri: Uri): BackupFile = withContext(Dispatchers.IO) {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw BackupException(R.string.backup_open_read_failed)
        val text = input.bufferedReader(Charsets.UTF_8).use { reader ->
            val builder = StringBuilder()
            val buffer = CharArray(8 * 1024)
            while (true) {
                val count = reader.read(buffer)
                if (count < 0) break
                if (builder.length + count > MAX_BACKUP_CHARS) {
                    throw BackupException(R.string.backup_too_large)
                }
                builder.append(buffer, 0, count)
            }
            builder.toString()
        }
        BackupCodec.decode(text)
    }

    suspend fun importBackup(backup: BackupFile) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                dao.clearAppCategoryOverrides()
                dao.clearCustomCategories()
                dao.clearReelHourCounts()
                dao.clearReelSessions()
                dao.clearHourlyAppCoverage()
                dao.clearHourlyAppUsage()
                dao.clearHourlyDeviceUsage()
                dao.clearDailyAppUsage()
                dao.clearDailyDeviceMetrics()
                dao.clearDailyDeviceUsage()

                if (backup.dailyDeviceUsage.isNotEmpty()) {
                    dao.insertDailyDeviceUsage(backup.dailyDeviceUsage)
                }
                if (backup.dailyAppUsage.isNotEmpty()) {
                    dao.insertDailyAppUsage(backup.dailyAppUsage)
                }
                if (backup.dailyDeviceMetrics.isNotEmpty()) {
                    dao.insertDailyDeviceMetrics(backup.dailyDeviceMetrics)
                }
                if (backup.hourlyDeviceUsage.isNotEmpty()) {
                    dao.insertHourlyDeviceUsage(backup.hourlyDeviceUsage)
                }
                if (backup.hourlyAppUsage.isNotEmpty()) {
                    dao.insertHourlyAppUsage(backup.hourlyAppUsage)
                }
                if (backup.hourlyAppCoverage.isNotEmpty()) {
                    dao.insertHourlyAppCoverage(backup.hourlyAppCoverage)
                }
                if (backup.reelSessions.isNotEmpty()) {
                    dao.insertReelSessions(backup.reelSessions)
                }
                if (backup.reelHourCounts.isNotEmpty()) {
                    dao.insertReelHourCounts(backup.reelHourCounts)
                }
                if (backup.customCategories.isNotEmpty()) {
                    dao.insertCustomCategories(backup.customCategories)
                }
                if (backup.appCategoryOverrides.isNotEmpty()) {
                    dao.insertAppCategoryOverrides(backup.appCategoryOverrides)
                }
            }
        }
        applySettings(backup.settings)
    }

    private suspend fun createBackup(): BackupFile {
        val settings = readSettings()
        return withContext(Dispatchers.IO) {
            val data = database.withTransaction {
                BackupData(
                    dailyDeviceUsage = dao.dailyDeviceUsage(),
                    dailyAppUsage = dao.dailyAppUsage(),
                    dailyDeviceMetrics = dao.dailyDeviceMetrics(),
                    hourlyDeviceUsage = dao.hourlyDeviceUsage(),
                    hourlyAppUsage = dao.hourlyAppUsage(),
                    hourlyAppCoverage = dao.hourlyAppCoverage(),
                    reelSessions = dao.reelSessions(),
                    reelHourCounts = dao.reelHourCounts(),
                    customCategories = dao.customCategories(),
                    appCategoryOverrides = dao.appCategoryOverrides(),
                )
            }
            BackupFile(
                exportedAt = System.currentTimeMillis(),
                dailyDeviceUsage = data.dailyDeviceUsage,
                dailyAppUsage = data.dailyAppUsage,
                dailyDeviceMetrics = data.dailyDeviceMetrics,
                hourlyDeviceUsage = data.hourlyDeviceUsage,
                hourlyAppUsage = data.hourlyAppUsage,
                hourlyAppCoverage = data.hourlyAppCoverage,
                reelSessions = data.reelSessions,
                reelHourCounts = data.reelHourCounts,
                customCategories = data.customCategories,
                appCategoryOverrides = data.appCategoryOverrides,
                settings = settings,
            )
        }
    }

    private fun readSettings(): BackupSettings {
        val theme = ThemeSettingsStore.read(appContext)
        return BackupSettings(
            screenTimeTargetMinutes = ScreenTimeSettings.readTargetMinutes(appContext),
            reelApps = ScreenTimeSettings.readReelApps(appContext).sorted(),
            reelAppsSeen = ScreenTimeSettings.readSeenReelApps(appContext)?.sorted(),
            themeId = theme.themeId.storageKey,
            themeMode = theme.mode.storageKey,
            oled = theme.oled,
            widgetOpacityPercent = WidgetSettings.readOpacityPercent(appContext),
            graphStyle = GraphSettings.readStyle(appContext).storageKey,
            categoryGoals = GoalSettings.readCategoryGoals(appContext),
            appGoals = GoalSettings.readAppGoals(appContext),
            alerts = GoalSettings.readAlerts(appContext),
        )
    }

    private fun applySettings(settings: BackupSettings) {
        ScreenTimeSettings.writeStoredSettings(
            context = appContext,
            targetMinutes = settings.screenTimeTargetMinutes,
            reelApps = settings.reelApps,
            seenReelApps = settings.reelAppsSeen,
        )
        ThemeSettingsStore.save(
            appContext,
            ThemeSelection(
                themeId = AppThemeId.fromKey(settings.themeId),
                mode = ThemeMode.fromKey(settings.themeMode),
                oled = settings.oled,
            ),
        )
        WidgetSettings.writeOpacityPercent(appContext, settings.widgetOpacityPercent)
        GraphSettings.writeStoredStyle(appContext, GraphStyle.fromKey(settings.graphStyle))
        GoalSettings.writeStoredSettings(
            context = appContext,
            categoryGoals = settings.categoryGoals,
            appGoals = settings.appGoals,
            alerts = settings.alerts,
        )
        GoalAlertScheduler.sync(appContext)
    }

    private data class BackupData(
        val dailyDeviceUsage: List<DailyDeviceUsageEntity>,
        val dailyAppUsage: List<DailyAppUsageEntity>,
        val dailyDeviceMetrics: List<DailyDeviceMetricsEntity>,
        val hourlyDeviceUsage: List<HourlyDeviceUsageEntity>,
        val hourlyAppUsage: List<HourlyAppUsageEntity>,
        val hourlyAppCoverage: List<HourlyAppCoverageEntity>,
        val reelSessions: List<ReelSessionEntity>,
        val reelHourCounts: List<ReelHourEntity>,
        val customCategories: List<CustomCategoryEntity>,
        val appCategoryOverrides: List<AppCategoryOverrideEntity>,
    )

    private companion object {
        const val MAX_BACKUP_CHARS = 25 * 1024 * 1024
    }
}
