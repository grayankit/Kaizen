package me.ankitgrai.kaizen.data.export

import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import me.ankitgrai.kaizen.data.backup.BackupFile

data class CsvTable(
    val fileName: String,
    val headers: List<String>,
    val rows: List<List<String>>,
)

data class CsvExportSummary(
    val tableCount: Int,
    val trackedDays: Int,
)

object CsvExport {
    fun buildTables(backup: BackupFile): List<CsvTable> {
        return listOf(
            CsvTable(
                fileName = "daily_device_usage.csv",
                headers = listOf("date", "total_usage_millis", "total_usage_minutes"),
                rows = backup.dailyDeviceUsage.map { row ->
                    listOf(
                        row.date,
                        row.totalUsageMillis.toString(),
                        minutes(row.totalUsageMillis),
                    )
                },
            ),
            CsvTable(
                fileName = "daily_app_usage.csv",
                headers = listOf("date", "package_name", "total_usage_millis", "total_usage_minutes"),
                rows = backup.dailyAppUsage.map { row ->
                    listOf(
                        row.date,
                        row.packageName,
                        row.totalUsageMillis.toString(),
                        minutes(row.totalUsageMillis),
                    )
                },
            ),
            CsvTable(
                fileName = "daily_device_metrics.csv",
                headers = listOf("date", "unlock_count", "first_pickup_minute"),
                rows = backup.dailyDeviceMetrics.map { row ->
                    listOf(
                        row.date,
                        row.unlockCount.toString(),
                        row.firstPickupMinute?.toString().orEmpty(),
                    )
                },
            ),
            CsvTable(
                fileName = "hourly_device_usage.csv",
                headers = listOf("date", "hour", "total_usage_millis", "total_usage_minutes"),
                rows = backup.hourlyDeviceUsage.map { row ->
                    listOf(
                        row.date,
                        row.hour.toString(),
                        row.totalUsageMillis.toString(),
                        minutes(row.totalUsageMillis),
                    )
                },
            ),
            CsvTable(
                fileName = "hourly_app_usage.csv",
                headers = listOf("date", "hour", "package_name", "total_usage_millis"),
                rows = backup.hourlyAppUsage.map { row ->
                    listOf(
                        row.date,
                        row.hour.toString(),
                        row.packageName,
                        row.totalUsageMillis.toString(),
                    )
                },
            ),
            CsvTable(
                fileName = "hourly_app_coverage.csv",
                headers = listOf("date"),
                rows = backup.hourlyAppCoverage.map { row -> listOf(row.date) },
            ),
            CsvTable(
                fileName = "reel_sessions.csv",
                headers = listOf("date", "package_name", "swipe_count"),
                rows = backup.reelSessions.map { row ->
                    listOf(
                        row.date,
                        row.packageName,
                        row.swipeCount.toString(),
                    )
                },
            ),
            CsvTable(
                fileName = "reel_hour_counts.csv",
                headers = listOf("date", "hour", "package_name", "swipe_count"),
                rows = backup.reelHourCounts.map { row ->
                    listOf(
                        row.date,
                        row.hour.toString(),
                        row.packageName,
                        row.swipeCount.toString(),
                    )
                },
            ),
            CsvTable(
                fileName = "custom_categories.csv",
                headers = listOf("name", "created_at"),
                rows = backup.customCategories.map { row ->
                    listOf(row.name, row.createdAt.toString())
                },
            ),
            CsvTable(
                fileName = "app_category_overrides.csv",
                headers = listOf("package_name", "category_name"),
                rows = backup.appCategoryOverrides.map { row ->
                    listOf(row.packageName, row.categoryName)
                },
            ),
            CsvTable(
                fileName = "category_goals.csv",
                headers = listOf("category_name", "goal_minutes"),
                rows = backup.settings.categoryGoals.toSortedMap().map { (category, goal) ->
                    listOf(category, goal.toString())
                },
            ),
            CsvTable(
                fileName = "app_goals.csv",
                headers = listOf("package_name", "goal_minutes"),
                rows = backup.settings.appGoals.toSortedMap().map { (packageName, goal) ->
                    listOf(packageName, goal.toString())
                },
            ),
        )
    }

    fun writeZip(backup: BackupFile, output: OutputStream): CsvExportSummary {
        val tables = buildTables(backup)
        val zip = ZipOutputStream(output, Charsets.UTF_8)
        tables.forEach { table ->
            zip.putNextEntry(ZipEntry(table.fileName))
            zip.write(encodeCsv(table).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        zip.finish()
        zip.flush()
        return CsvExportSummary(
            tableCount = tables.size,
            trackedDays = backup.summary.trackedDays,
        )
    }

    fun encodeCsv(table: CsvTable): String = buildString {
        append(table.headers.joinToString(",") { csvField(it) })
        append("\r\n")
        table.rows.forEach { row ->
            append(row.joinToString(",") { csvField(it) })
            append("\r\n")
        }
    }

    internal fun csvField(value: String): String {
        val guarded = if (value.isNotEmpty() && value[0] in FORMULA_PREFIXES) {
            "'$value"
        } else {
            value
        }
        val needsQuotes = guarded.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"" + guarded.replace("\"", "\"\"") + "\""
        } else {
            guarded
        }
    }

    private fun minutes(millis: Long): String =
        String.format(Locale.US, "%.2f", millis / 60_000.0)

    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')
}
