package me.ankitgrai.kaizen.data.backup

import me.ankitgrai.kaizen.R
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
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {
    private fun sampleBackup() = BackupFile(
        exportedAt = 1_800_000_000_000L,
        dailyDeviceUsage = listOf(
            DailyDeviceUsageEntity("2026-12-24", 3_600_000L),
            DailyDeviceUsageEntity("2026-12-25", 7_200_000L),
        ),
        dailyAppUsage = listOf(
            DailyAppUsageEntity("2026-12-24", "com.instagram.android", 1_500_000L),
            DailyAppUsageEntity("2026-12-25", "com.google.android.youtube", 2_500_000L),
        ),
        dailyDeviceMetrics = listOf(
            DailyDeviceMetricsEntity("2026-12-24", 38, 462),
            DailyDeviceMetricsEntity("2026-12-25", 0, null),
        ),
        hourlyDeviceUsage = listOf(
            HourlyDeviceUsageEntity("2026-12-24", 9, 600_000L),
        ),
        hourlyAppUsage = listOf(
            HourlyAppUsageEntity("2026-12-24", 9, "com.instagram.android", 300_000L),
        ),
        hourlyAppCoverage = listOf(
            HourlyAppCoverageEntity("2026-12-24"),
        ),
        reelSessions = listOf(
            ReelSessionEntity("2026-12-24", "com.instagram.android", 42),
            ReelSessionEntity("2026-12-25", "com.google.android.youtube", 8),
        ),
        reelHourCounts = listOf(
            ReelHourEntity("2026-12-24", 9, "com.instagram.android", 15),
        ),
        customCategories = listOf(
            CustomCategoryEntity("Study", 1_700_000_000_000L),
        ),
        appCategoryOverrides = listOf(
            AppCategoryOverrideEntity("com.instagram.android", "Study"),
        ),
        settings = BackupSettings(
            screenTimeTargetMinutes = 390,
            reelApps = listOf("com.google.android.youtube", "com.instagram.android"),
            reelAppsSeen = listOf("com.google.android.youtube", "com.instagram.android"),
            themeId = "kanagawa",
            themeMode = "dark",
            oled = false,
            widgetOpacityPercent = 75,
            graphStyle = "bar",
            categoryGoals = mapOf("Social" to 60, "Study" to 120),
            appGoals = mapOf("com.instagram.android" to 90),
            alerts = GoalAlertSettings(
                alertsEnabled = true,
                screenTimeAlert = false,
                categoryAlert = true,
                reelAlert = false,
                reelTargetSwipes = 200,
            ),
        ),
    )

    @Test
    fun roundTripsAllDataAndSettings() {
        val original = sampleBackup()
        val encoded = BackupCodec.encode(original)

        assertEquals(original, BackupCodec.decode(encoded))
    }

    @Test
    fun roundTripsMissingSeenReelAppsAsNull() {
        val original = sampleBackup().let { backup ->
            backup.copy(settings = backup.settings.copy(reelAppsSeen = null))
        }
        val encoded = BackupCodec.encode(original)

        val decoded = BackupCodec.decode(encoded)

        assertNull(decoded.settings.reelAppsSeen)
        assertFalse(encoded.contains("reelAppsSeen"))
    }

    @Test
    fun importsVersionOneBackupsWithLineDefault() {
        val encoded = BackupCodec.encode(sampleBackup())
        val json = JsonParser.parseString(encoded).asJsonObject
        json.addProperty("version", 1)
        val settings = json.getAsJsonObject("settings")
        settings.remove("graphStyle")
        settings.remove("categoryGoals")
        settings.remove("alerts")
        json.remove("dailyDeviceMetrics")

        val decoded = BackupCodec.decode(json.toString())

        assertEquals("line", decoded.settings.graphStyle)
        assertEquals(emptyMap<String, Int>(), decoded.settings.categoryGoals)
        assertEquals(emptyMap<String, Int>(), decoded.settings.appGoals)
        assertEquals(GoalAlertSettings(), decoded.settings.alerts)
        assertEquals(emptyList<DailyDeviceMetricsEntity>(), decoded.dailyDeviceMetrics)
    }

    @Test
    fun importsVersionTwoBackupsWithGoalDefaults() {
        val encoded = BackupCodec.encode(sampleBackup())
        val json = JsonParser.parseString(encoded).asJsonObject
        json.addProperty("version", 2)
        val settings = json.getAsJsonObject("settings")
        settings.remove("categoryGoals")
        settings.remove("alerts")
        json.remove("dailyDeviceMetrics")

        val decoded = BackupCodec.decode(json.toString())

        assertEquals("bar", decoded.settings.graphStyle)
        assertEquals(emptyMap<String, Int>(), decoded.settings.categoryGoals)
        assertEquals(emptyMap<String, Int>(), decoded.settings.appGoals)
        assertEquals(GoalAlertSettings(), decoded.settings.alerts)
        assertEquals(emptyList<DailyDeviceMetricsEntity>(), decoded.dailyDeviceMetrics)
    }

    @Test
    fun importsVersionThreeBackupsWithAppGoalDefaults() {
        val encoded = BackupCodec.encode(sampleBackup())
        val json = JsonParser.parseString(encoded).asJsonObject
        json.addProperty("version", 3)
        json.getAsJsonObject("settings").remove("appGoals")

        val decoded = BackupCodec.decode(json.toString())

        assertEquals(mapOf("Social" to 60, "Study" to 120), decoded.settings.categoryGoals)
        assertEquals(emptyMap<String, Int>(), decoded.settings.appGoals)
        assertEquals(true, decoded.settings.alerts.alertsEnabled)
    }

    @Test
    fun summaryCountsStoredData() {
        val summary = sampleBackup().summary

        assertEquals(2, summary.trackedDays)
        assertEquals(50L, summary.reelSwipes)
        assertEquals(1, summary.customCategories)
    }

    @Test
    fun rejectsOtherFilesAndNewerVersions() {
        listOf(
            """{"format":"other","version":1}""",
            """{"hello":"world"}""",
        ).forEach { text ->
            val notBackup = assertThrows(BackupException::class.java) {
                BackupCodec.decode(text)
            }
            assertEquals(R.string.backup_not_backup, notBackup.messageRes)
        }

        val newer = assertThrows(BackupException::class.java) {
            BackupCodec.decode("""{"format":"kaizen-backup","version":5}""")
        }
        assertEquals(
            R.string.backup_newer,
            newer.messageRes,
        )

        val broken = assertThrows(BackupException::class.java) {
            BackupCodec.decode("not json")
        }
        assertEquals(R.string.backup_invalid, broken.messageRes)
    }

    @Test
    fun rejectsIncompleteOrInvalidRows() {
        val original = sampleBackup()
        val invalidBackups = listOf(
            original.copy(exportedAt = -1L),
            original.copy(
                dailyDeviceUsage = listOf(
                    DailyDeviceUsageEntity("2026-02-30", 1_000L),
                ),
            ),
            original.copy(
                dailyDeviceUsage = listOf(
                    DailyDeviceUsageEntity("2026-12-24", 1_000L),
                    DailyDeviceUsageEntity("2026-12-24", 2_000L),
                ),
            ),
            original.copy(
                dailyDeviceUsage = listOf(DailyDeviceUsageEntity("2026-12-24", -1L)),
            ),
            original.copy(
                hourlyDeviceUsage = listOf(
                    HourlyDeviceUsageEntity("2026-12-24", 24, 1_000L),
                ),
            ),
            original.copy(
                reelSessions = listOf(
                    ReelSessionEntity("2026-12-24", "com.instagram.android", -1),
                ),
            ),
            original.copy(
                reelHourCounts = listOf(
                    ReelHourEntity("2026-12-24", 9, "com.instagram.android", 1),
                    ReelHourEntity("2026-12-24", 9, "com.instagram.android", 2),
                ),
            ),
            original.copy(
                appCategoryOverrides = listOf(
                    AppCategoryOverrideEntity("com.instagram.android", "Missing"),
                ),
            ),
            original.copy(
                dailyDeviceMetrics = listOf(
                    DailyDeviceMetricsEntity("2026-12-24", 1, 60),
                    DailyDeviceMetricsEntity("2026-12-24", 2, 61),
                ),
            ),
            original.copy(
                dailyDeviceMetrics = listOf(
                    DailyDeviceMetricsEntity("2026-12-24", -1, 60),
                ),
            ),
            original.copy(
                dailyDeviceMetrics = listOf(
                    DailyDeviceMetricsEntity("2026-12-24", 1, 1440),
                ),
            ),
        )

        invalidBackups.forEach { backup ->
            val error = assertThrows(BackupException::class.java) {
                BackupCodec.decode(BackupCodec.encode(backup))
            }
            assertEquals(R.string.backup_invalid, error.messageRes)
        }
    }

    @Test
    fun rejectsInvalidCategories() {
        val original = sampleBackup()
        val invalidCategories = listOf(
            listOf(CustomCategoryEntity("Social", 1L)),
            listOf(CustomCategoryEntity("All", 1L)),
            listOf(CustomCategoryEntity(" Study ", 1L)),
            listOf(CustomCategoryEntity("", 1L)),
            listOf(
                CustomCategoryEntity("Study", 1L),
                CustomCategoryEntity("study", 2L),
            ),
        )

        invalidCategories.forEach { categories ->
            val backup = original.copy(
                customCategories = categories,
                appCategoryOverrides = emptyList(),
            )
            assertThrows(BackupException::class.java) {
                BackupCodec.decode(BackupCodec.encode(backup))
            }
        }
    }

    @Test
    fun rejectsInvalidSettings() {
        val original = sampleBackup()
        val invalidSettings = listOf(
            original.settings.copy(screenTimeTargetMinutes = 20),
            original.settings.copy(screenTimeTargetMinutes = 13 * 60),
            original.settings.copy(reelApps = listOf("com.instagram.android", "")),
            original.settings.copy(
                reelApps = listOf("com.instagram.android", "com.instagram.android"),
            ),
            original.settings.copy(
                reelAppsSeen = listOf("com.instagram.android", " "),
            ),
            original.settings.copy(themeId = "unknown"),
            original.settings.copy(themeMode = "unknown"),
            original.settings.copy(widgetOpacityPercent = -1),
            original.settings.copy(widgetOpacityPercent = 101),
            original.settings.copy(graphStyle = "unknown"),
            original.settings.copy(categoryGoals = mapOf("Missing" to 60)),
            original.settings.copy(categoryGoals = mapOf("Social" to 10)),
            original.settings.copy(categoryGoals = mapOf("Social" to 45)),
            original.settings.copy(appGoals = mapOf("" to 60)),
            original.settings.copy(appGoals = mapOf("com.instagram.android" to 10)),
            original.settings.copy(appGoals = mapOf("com.instagram.android" to 45)),
            original.settings.copy(
                alerts = GoalAlertSettings(reelTargetSwipes = 30),
            ),
            original.settings.copy(
                alerts = GoalAlertSettings(reelTargetSwipes = 1025),
            ),
        )

        invalidSettings.forEach { settings ->
            val backup = original.copy(settings = settings)
            assertThrows(BackupException::class.java) {
                BackupCodec.decode(BackupCodec.encode(backup))
            }
        }
    }
}
