package me.ankitgrai.kaizen.data.backup

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.time.LocalDate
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
import me.ankitgrai.kaizen.domain.AppCategory
import me.ankitgrai.kaizen.settings.GoalAlertSettings
import me.ankitgrai.kaizen.settings.GoalSettings
import me.ankitgrai.kaizen.settings.GraphStyle
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.settings.snapGoalMinutes
import me.ankitgrai.kaizen.settings.snapReelTargetSwipes
import me.ankitgrai.kaizen.ui.theme.AppThemeId
import me.ankitgrai.kaizen.ui.theme.ThemeMode
import me.ankitgrai.kaizen.widget.WidgetSettings

object BackupCodec {
    private val NOT_BACKUP = R.string.backup_not_backup
    private val INVALID_BACKUP = R.string.backup_invalid
    private val NEWER_BACKUP = R.string.backup_newer

    private val gson = GsonBuilder()
        .disableHtmlEscaping()
        .setPrettyPrinting()
        .create()

    fun encode(backup: BackupFile): String {
        val root = JsonObject().apply {
            addProperty("format", BACKUP_FORMAT)
            addProperty("version", BACKUP_VERSION)
            addProperty("exportedAt", backup.exportedAt)
            add(
                "dailyDeviceUsage",
                JsonArray().apply {
                    backup.dailyDeviceUsage.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("date", row.date)
                                addProperty("totalUsageMillis", row.totalUsageMillis)
                            }
                        )
                    }
                }
            )
            add(
                "dailyAppUsage",
                JsonArray().apply {
                    backup.dailyAppUsage.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("date", row.date)
                                addProperty("packageName", row.packageName)
                                addProperty("totalUsageMillis", row.totalUsageMillis)
                            }
                        )
                    }
                }
            )
            add(
                "dailyDeviceMetrics",
                JsonArray().apply {
                    backup.dailyDeviceMetrics.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("date", row.date)
                                addProperty("unlockCount", row.unlockCount)
                                row.firstPickupMinute?.let { addProperty("firstPickupMinute", it) }
                            }
                        )
                    }
                }
            )
            add(
                "hourlyDeviceUsage",
                JsonArray().apply {
                    backup.hourlyDeviceUsage.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("date", row.date)
                                addProperty("hour", row.hour)
                                addProperty("totalUsageMillis", row.totalUsageMillis)
                            }
                        )
                    }
                }
            )
            add(
                "hourlyAppUsage",
                JsonArray().apply {
                    backup.hourlyAppUsage.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("date", row.date)
                                addProperty("hour", row.hour)
                                addProperty("packageName", row.packageName)
                                addProperty("totalUsageMillis", row.totalUsageMillis)
                            }
                        )
                    }
                }
            )
            add(
                "hourlyAppCoverage",
                JsonArray().apply {
                    backup.hourlyAppCoverage.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("date", row.date)
                            }
                        )
                    }
                }
            )
            add(
                "reelSessions",
                JsonArray().apply {
                    backup.reelSessions.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("date", row.date)
                                addProperty("packageName", row.packageName)
                                addProperty("swipeCount", row.swipeCount)
                            }
                        )
                    }
                }
            )
            add(
                "reelHourCounts",
                JsonArray().apply {
                    backup.reelHourCounts.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("date", row.date)
                                addProperty("hour", row.hour)
                                addProperty("packageName", row.packageName)
                                addProperty("swipeCount", row.swipeCount)
                            }
                        )
                    }
                }
            )
            add(
                "customCategories",
                JsonArray().apply {
                    backup.customCategories.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("name", row.name)
                                addProperty("createdAt", row.createdAt)
                            }
                        )
                    }
                }
            )
            add(
                "appCategoryOverrides",
                JsonArray().apply {
                    backup.appCategoryOverrides.forEach { row ->
                        add(
                            JsonObject().apply {
                                addProperty("packageName", row.packageName)
                                addProperty("categoryName", row.categoryName)
                            }
                        )
                    }
                }
            )
            add(
                "settings",
                JsonObject().apply {
                    addProperty(
                        "screenTimeTargetMinutes",
                        backup.settings.screenTimeTargetMinutes,
                    )
                    add(
                        "reelApps",
                        JsonArray().apply {
                            backup.settings.reelApps.forEach { add(it) }
                        }
                    )
                    backup.settings.reelAppsSeen?.let { seen ->
                        add(
                            "reelAppsSeen",
                            JsonArray().apply {
                                seen.forEach { add(it) }
                            }
                        )
                    }
                    add(
                        "theme",
                        JsonObject().apply {
                            addProperty("id", backup.settings.themeId)
                            addProperty("mode", backup.settings.themeMode)
                            addProperty("oled", backup.settings.oled)
                        }
                    )
                    addProperty("widgetOpacityPercent", backup.settings.widgetOpacityPercent)
                    addProperty("graphStyle", backup.settings.graphStyle)
                    add(
                        "categoryGoals",
                        JsonObject().apply {
                            backup.settings.categoryGoals.toSortedMap().forEach { (category, minutes) ->
                                addProperty(category, minutes)
                            }
                        }
                    )
                    add(
                        "appGoals",
                        JsonObject().apply {
                            backup.settings.appGoals.toSortedMap().forEach { (packageName, minutes) ->
                                addProperty(packageName, minutes)
                            }
                        }
                    )
                    add(
                        "alerts",
                        JsonObject().apply {
                            addProperty("enabled", backup.settings.alerts.alertsEnabled)
                            addProperty("screenTime", backup.settings.alerts.screenTimeAlert)
                            addProperty("categories", backup.settings.alerts.categoryAlert)
                            addProperty("reels", backup.settings.alerts.reelAlert)
                            addProperty("reelTargetSwipes", backup.settings.alerts.reelTargetSwipes)
                        }
                    )
                }
            )
        }
        return gson.toJson(root)
    }

    fun decode(text: String): BackupFile {
        return try {
            val parsed = JsonParser.parseString(text.removePrefix("\uFEFF"))
            if (!parsed.isJsonObject) throw BackupException(NOT_BACKUP)
            val root = parsed.asJsonObject
            val format = runCatching { root.requireString("format") }.getOrNull()
            if (format != BACKUP_FORMAT) {
                throw BackupException(NOT_BACKUP)
            }
            val version = root.requireLong("version")
            if (version > BACKUP_VERSION) throw BackupException(NEWER_BACKUP)
            if (version !in 1L..BACKUP_VERSION.toLong()) {
                throw BackupException(INVALID_BACKUP)
            }

            val backup = BackupFile(
                exportedAt = root.requireLong("exportedAt"),
                dailyDeviceUsage = root.requireArray("dailyDeviceUsage").mapObjects { row ->
                    DailyDeviceUsageEntity(
                        date = row.requireString("date"),
                        totalUsageMillis = row.requireLong("totalUsageMillis"),
                    )
                },
                dailyAppUsage = root.requireArray("dailyAppUsage").mapObjects { row ->
                    DailyAppUsageEntity(
                        date = row.requireString("date"),
                        packageName = row.requireString("packageName"),
                        totalUsageMillis = row.requireLong("totalUsageMillis"),
                    )
                },
                dailyDeviceMetrics = if (version >= 3L) {
                    root.requireArray("dailyDeviceMetrics").mapObjects { row ->
                        DailyDeviceMetricsEntity(
                            date = row.requireString("date"),
                            unlockCount = row.requireInt("unlockCount"),
                            firstPickupMinute = row.optionalNullableInt("firstPickupMinute"),
                        )
                    }
                } else {
                    emptyList()
                },
                hourlyDeviceUsage = root.requireArray("hourlyDeviceUsage").mapObjects { row ->
                    HourlyDeviceUsageEntity(
                        date = row.requireString("date"),
                        hour = row.requireInt("hour"),
                        totalUsageMillis = row.requireLong("totalUsageMillis"),
                    )
                },
                hourlyAppUsage = root.requireArray("hourlyAppUsage").mapObjects { row ->
                    HourlyAppUsageEntity(
                        date = row.requireString("date"),
                        hour = row.requireInt("hour"),
                        packageName = row.requireString("packageName"),
                        totalUsageMillis = row.requireLong("totalUsageMillis"),
                    )
                },
                hourlyAppCoverage = root.requireArray("hourlyAppCoverage").mapObjects { row ->
                    HourlyAppCoverageEntity(
                        date = row.requireString("date"),
                    )
                },
                reelSessions = root.requireArray("reelSessions").mapObjects { row ->
                    ReelSessionEntity(
                        date = row.requireString("date"),
                        packageName = row.requireString("packageName"),
                        swipeCount = row.requireInt("swipeCount"),
                    )
                },
                reelHourCounts = root.requireArray("reelHourCounts").mapObjects { row ->
                    ReelHourEntity(
                        date = row.requireString("date"),
                        hour = row.requireInt("hour"),
                        packageName = row.requireString("packageName"),
                        swipeCount = row.requireInt("swipeCount"),
                    )
                },
                customCategories = root.requireArray("customCategories").mapObjects { row ->
                    CustomCategoryEntity(
                        name = row.requireString("name"),
                        createdAt = row.requireLong("createdAt"),
                    )
                },
                appCategoryOverrides = root.requireArray("appCategoryOverrides").mapObjects { row ->
                    AppCategoryOverrideEntity(
                        packageName = row.requireString("packageName"),
                        categoryName = row.requireString("categoryName"),
                    )
                },
                settings = root.requireObject("settings").toBackupSettings(version),
            )
            validate(backup)
            backup
        } catch (error: BackupException) {
            throw error
        } catch (_: Exception) {
            throw BackupException(INVALID_BACKUP)
        }
    }

    private fun JsonObject.toBackupSettings(version: Long): BackupSettings {
        val theme = requireObject("theme")
        return BackupSettings(
            screenTimeTargetMinutes = requireInt("screenTimeTargetMinutes"),
            reelApps = requireArray("reelApps").mapStrings(),
            reelAppsSeen = optionalStringArray("reelAppsSeen"),
            themeId = theme.requireString("id"),
            themeMode = theme.requireString("mode"),
            oled = theme.requireBoolean("oled"),
            widgetOpacityPercent = requireInt("widgetOpacityPercent"),
            graphStyle = if (version == 1L) {
                GraphStyle.Line.storageKey
            } else {
                requireString("graphStyle")
            },
            categoryGoals = if (version >= 3L) {
                requireObject("categoryGoals").mapStringInt()
            } else {
                emptyMap()
            },
            appGoals = if (version >= 4L) {
                requireObject("appGoals").mapStringInt()
            } else {
                emptyMap()
            },
            alerts = if (version >= 3L) {
                val alerts = requireObject("alerts")
                GoalAlertSettings(
                    alertsEnabled = alerts.requireBoolean("enabled"),
                    screenTimeAlert = alerts.requireBoolean("screenTime"),
                    categoryAlert = alerts.requireBoolean("categories"),
                    reelAlert = alerts.requireBoolean("reels"),
                    reelTargetSwipes = alerts.requireInt("reelTargetSwipes"),
                )
            } else {
                GoalAlertSettings()
            },
        )
    }

    private fun validate(backup: BackupFile) {
        if (backup.exportedAt < 0L) invalid()

        val deviceDates = mutableSetOf<String>()
        backup.dailyDeviceUsage.forEach { row ->
            requireDate(row.date)
            requireNonNegative(row.totalUsageMillis)
            if (!deviceDates.add(row.date)) invalid()
        }

        val appDays = mutableSetOf<Pair<String, String>>()
        backup.dailyAppUsage.forEach { row ->
            requireDate(row.date)
            requirePackage(row.packageName)
            requireNonNegative(row.totalUsageMillis)
            if (!appDays.add(row.date to row.packageName)) invalid()
        }

        val metricDates = mutableSetOf<String>()
        backup.dailyDeviceMetrics.forEach { row ->
            requireDate(row.date)
            requireNonNegative(row.unlockCount)
            row.firstPickupMinute?.let { minute ->
                if (minute !in 0..1439) invalid()
            }
            if (!metricDates.add(row.date)) invalid()
        }

        val deviceHours = mutableSetOf<Pair<String, Int>>()
        backup.hourlyDeviceUsage.forEach { row ->
            requireDate(row.date)
            requireHour(row.hour)
            requireNonNegative(row.totalUsageMillis)
            if (!deviceHours.add(row.date to row.hour)) invalid()
        }

        val appHours = mutableSetOf<Triple<String, Int, String>>()
        backup.hourlyAppUsage.forEach { row ->
            requireDate(row.date)
            requireHour(row.hour)
            requirePackage(row.packageName)
            requireNonNegative(row.totalUsageMillis)
            if (!appHours.add(Triple(row.date, row.hour, row.packageName))) invalid()
        }

        val coverageDates = mutableSetOf<String>()
        backup.hourlyAppCoverage.forEach { row ->
            requireDate(row.date)
            if (!coverageDates.add(row.date)) invalid()
        }

        val reelDays = mutableSetOf<Pair<String, String>>()
        backup.reelSessions.forEach { row ->
            requireDate(row.date)
            requirePackage(row.packageName)
            requireNonNegative(row.swipeCount)
            if (!reelDays.add(row.date to row.packageName)) invalid()
        }

        val reelHours = mutableSetOf<Triple<String, Int, String>>()
        backup.reelHourCounts.forEach { row ->
            requireDate(row.date)
            requireHour(row.hour)
            requirePackage(row.packageName)
            requireNonNegative(row.swipeCount)
            if (!reelHours.add(Triple(row.date, row.hour, row.packageName))) invalid()
        }

        val reservedCategories = AppCategory.labels.map { it.lowercase() }.toSet()
        val customNames = mutableSetOf<String>()
        val customNamesLower = mutableSetOf<String>()
        backup.customCategories.forEach { row ->
            val name = row.name
            if (name.isBlank() || name != name.trim()) invalid()
            if (name.lowercase() in reservedCategories) invalid()
            if (!customNamesLower.add(name.lowercase())) invalid()
            requireNonNegative(row.createdAt)
            customNames += name
        }

        val availableCategories = AppCategory.defaultCategories.toSet() + customNames
        val overridePackages = mutableSetOf<String>()
        backup.appCategoryOverrides.forEach { row ->
            requirePackage(row.packageName)
            if (!overridePackages.add(row.packageName)) invalid()
            if (row.categoryName !in availableCategories) invalid()
        }

        val settings = backup.settings
        if (settings.screenTimeTargetMinutes !in
            ScreenTimeSettings.MIN_TARGET_MINUTES..ScreenTimeSettings.MAX_TARGET_MINUTES
        ) {
            invalid()
        }
        requirePackageList(settings.reelApps)
        settings.reelAppsSeen?.let(::requirePackageList)
        if (settings.themeId !in AppThemeId.entries.map { it.storageKey }) invalid()
        if (settings.themeMode !in ThemeMode.entries.map { it.storageKey }) invalid()
        if (settings.widgetOpacityPercent !in
            WidgetSettings.MIN_OPACITY_PERCENT..WidgetSettings.MAX_OPACITY_PERCENT
        ) {
            invalid()
        }
        if (settings.graphStyle !in GraphStyle.entries.map { it.storageKey }) invalid()
        settings.categoryGoals.forEach { (category, minutes) ->
            if (category !in availableCategories) invalid()
            if (minutes !in GoalSettings.MIN_GOAL_MINUTES..GoalSettings.MAX_GOAL_MINUTES) invalid()
            if (snapGoalMinutes(minutes) != minutes) invalid()
        }
        settings.appGoals.forEach { (packageName, minutes) ->
            requirePackage(packageName)
            if (minutes !in GoalSettings.MIN_GOAL_MINUTES..GoalSettings.MAX_GOAL_MINUTES) invalid()
            if (snapGoalMinutes(minutes) != minutes) invalid()
        }
        if (settings.alerts.reelTargetSwipes !in
            GoalSettings.MIN_REEL_TARGET..GoalSettings.MAX_REEL_TARGET
        ) {
            invalid()
        }
        if (snapReelTargetSwipes(settings.alerts.reelTargetSwipes) !=
            settings.alerts.reelTargetSwipes
        ) {
            invalid()
        }
    }

    private fun requirePackageList(values: List<String>) {
        val seen = mutableSetOf<String>()
        values.forEach { value ->
            requirePackage(value)
            if (!seen.add(value)) invalid()
        }
    }

    private fun requireDate(value: String) {
        try {
            LocalDate.parse(value)
        } catch (_: Exception) {
            invalid()
        }
    }

    private fun requireHour(value: Int) {
        if (value !in 0..23) invalid()
    }

    private fun requireNonNegative(value: Long) {
        if (value < 0L) invalid()
    }

    private fun requireNonNegative(value: Int) {
        if (value < 0) invalid()
    }

    private fun requirePackage(value: String) {
        if (value.isBlank() || value != value.trim()) invalid()
    }

    private fun invalid(): Nothing = throw BackupException(INVALID_BACKUP)

    private fun JsonObject.requireObject(name: String): JsonObject {
        val element = get(name) ?: invalid()
        if (!element.isJsonObject) invalid()
        return element.asJsonObject
    }

    private fun JsonObject.requireArray(name: String): JsonArray {
        val element = get(name) ?: invalid()
        if (!element.isJsonArray) invalid()
        return element.asJsonArray
    }

    private fun JsonObject.requireString(name: String): String {
        val element = get(name) ?: invalid()
        if (!element.isJsonPrimitive) invalid()
        val primitive = element.asJsonPrimitive
        if (!primitive.isString) invalid()
        return primitive.asString
    }

    private fun JsonObject.requireBoolean(name: String): Boolean {
        val element = get(name) ?: invalid()
        if (!element.isJsonPrimitive) invalid()
        val primitive = element.asJsonPrimitive
        if (!primitive.isBoolean) invalid()
        return primitive.asBoolean
    }

    private fun JsonObject.requireLong(name: String): Long {
        val element = get(name) ?: invalid()
        if (!element.isJsonPrimitive) invalid()
        val primitive = element.asJsonPrimitive
        if (!primitive.isNumber) invalid()
        return primitive.asString.toLongOrNull() ?: invalid()
    }

    private fun JsonObject.requireInt(name: String): Int {
        val value = requireLong(name)
        if (value !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) invalid()
        return value.toInt()
    }

    private fun JsonObject.optionalNullableInt(name: String): Int? {
        val element = get(name) ?: return null
        if (element.isJsonNull) return null
        return requireInt(name)
    }

    private fun JsonObject.mapStringInt(): Map<String, Int> {
        val result = LinkedHashMap<String, Int>()
        for ((key, element) in entrySet()) {
            if (key.isBlank()) invalid()
            if (!element.isJsonPrimitive) invalid()
            val primitive = element.asJsonPrimitive
            if (!primitive.isNumber) invalid()
            val value = primitive.asString.toIntOrNull() ?: invalid()
            result[key] = value
        }
        return result
    }

    private fun JsonObject.optionalStringArray(name: String): List<String>? {
        val element = get(name) ?: return null
        if (element.isJsonNull) return null
        if (!element.isJsonArray) invalid()
        return element.asJsonArray.mapStrings()
    }

    private inline fun <T> JsonArray.mapObjects(transform: (JsonObject) -> T): List<T> {
        val result = ArrayList<T>(size())
        for (element in this) {
            if (!element.isJsonObject) invalid()
            result += transform(element.asJsonObject)
        }
        return result
    }

    private fun JsonArray.mapStrings(): List<String> {
        val result = ArrayList<String>(size())
        for (element in this) {
            if (!element.isJsonPrimitive) invalid()
            val primitive = element.asJsonPrimitive
            if (!primitive.isString) invalid()
            result += primitive.asString
        }
        return result
    }
}
