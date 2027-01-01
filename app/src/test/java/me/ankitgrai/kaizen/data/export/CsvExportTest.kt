package me.ankitgrai.kaizen.data.export

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import me.ankitgrai.kaizen.data.backup.BackupFile
import me.ankitgrai.kaizen.data.backup.BackupSettings
import me.ankitgrai.kaizen.data.local.DailyDeviceMetricsEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceUsageEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExportTest {
    private fun sampleBackup() = BackupFile(
        exportedAt = 1L,
        dailyDeviceUsage = listOf(
            DailyDeviceUsageEntity("2026-12-24", 3_600_000L),
        ),
        dailyAppUsage = emptyList(),
        dailyDeviceMetrics = listOf(
            DailyDeviceMetricsEntity("2026-12-24", 12, 462),
        ),
        hourlyDeviceUsage = emptyList(),
        hourlyAppUsage = emptyList(),
        hourlyAppCoverage = emptyList(),
        reelSessions = emptyList(),
        reelHourCounts = emptyList(),
        customCategories = emptyList(),
        appCategoryOverrides = emptyList(),
        settings = BackupSettings(
            screenTimeTargetMinutes = 360,
            reelApps = emptyList(),
            reelAppsSeen = null,
            themeId = "material",
            themeMode = "system",
            oled = false,
            widgetOpacityPercent = 100,
            graphStyle = "line",
            categoryGoals = mapOf("Social" to 60),
            appGoals = mapOf("com.instagram.android" to 90),
        ),
    )

    @Test
    fun escapesCommasQuotesNewlinesAndFormulas() {
        assertEquals("plain", CsvExport.csvField("plain"))
        assertEquals("\"a,b\"", CsvExport.csvField("a,b"))
        assertEquals("\"a\"\"b\"", CsvExport.csvField("a\"b"))
        assertEquals("\"a\nb\"", CsvExport.csvField("a\nb"))
        assertEquals("'=SUM(A1)", CsvExport.csvField("=SUM(A1)"))
        assertEquals("\"'=1,2\"", CsvExport.csvField("=1,2"))
    }

    @Test
    fun buildsOneTablePerExportGroup() {
        val tables = CsvExport.buildTables(sampleBackup())
        assertEquals(12, tables.size)
        val device = tables.single { it.fileName == "daily_device_usage.csv" }
        assertEquals(listOf("date", "total_usage_millis", "total_usage_minutes"), device.headers)
        assertEquals(listOf("2026-12-24", "3600000", "60.00"), device.rows.single())
        val metrics = tables.single { it.fileName == "daily_device_metrics.csv" }
        assertEquals(listOf("2026-12-24", "12", "462"), metrics.rows.single())
        val goals = tables.single { it.fileName == "category_goals.csv" }
        assertEquals(listOf("Social", "60"), goals.rows.single())
        val appGoals = tables.single { it.fileName == "app_goals.csv" }
        assertEquals(
            listOf("com.instagram.android", "90"),
            appGoals.rows.single(),
        )
    }

    @Test
    fun encodesCsvWithHeadersAndRows() {
        val csv = CsvExport.encodeCsv(
            CsvTable(
                fileName = "test.csv",
                headers = listOf("a", "b"),
                rows = listOf(listOf("1", "x,y"), listOf("2", "z")),
            )
        )
        assertEquals("a,b\r\n1,\"x,y\"\r\n2,z\r\n", csv)
    }

    @Test
    fun writesZipWithAllTables() {
        val output = ByteArrayOutputStream()
        val summary = CsvExport.writeZip(sampleBackup(), output)
        assertEquals(12, summary.tableCount)
        assertEquals(1, summary.trackedDays)
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(output.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        assertEquals(12, entries.size)
        assertTrue(entries.getValue("daily_device_usage.csv").startsWith("date,total_usage_millis"))
        assertTrue(entries.getValue("daily_device_usage.csv").contains("2026-12-24,3600000,60.00"))
        assertTrue(entries.getValue("category_goals.csv").contains("Social,60"))
        assertTrue(entries.getValue("app_goals.csv").contains("com.instagram.android,90"))
    }
}
