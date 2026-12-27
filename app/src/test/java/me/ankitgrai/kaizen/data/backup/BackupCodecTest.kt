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
        json.getAsJsonObject("settings").remove("graphStyle")

        val decoded = BackupCodec.decode(json.toString())

        assertEquals("line", decoded.settings.graphStyle)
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
            assertEquals("This file isn't a Kaizen backup.", notBackup.message)
        }

        val newer = assertThrows(BackupException::class.java) {
            BackupCodec.decode("""{"format":"kaizen-backup","version":3}""")
        }
        assertEquals(
            "This backup was created by a newer version of Kaizen and can't be imported.",
            newer.message,
        )

        val broken = assertThrows(BackupException::class.java) {
            BackupCodec.decode("not json")
        }
        assertEquals("The backup file is invalid or damaged.", broken.message)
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
        )

        invalidBackups.forEach { backup ->
            val error = assertThrows(BackupException::class.java) {
                BackupCodec.decode(BackupCodec.encode(backup))
            }
            assertEquals("The backup file is invalid or damaged.", error.message)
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
        )

        invalidSettings.forEach { settings ->
            val backup = original.copy(settings = settings)
            assertThrows(BackupException::class.java) {
                BackupCodec.decode(BackupCodec.encode(backup))
            }
        }
    }
}
