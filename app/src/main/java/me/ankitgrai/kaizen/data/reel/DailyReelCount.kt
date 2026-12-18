package me.ankitgrai.kaizen.data.reel

import java.time.LocalDate
import kotlin.comparisons.compareByDescending

data class DailyReelCount(
    val date: LocalDate,
    val count: Int,
)

data class AppReelCount(
    val packageName: String,
    val count: Int,
    val label: String = packageName,
)

data class ReelHourHistory(
    val trackedDates: Set<LocalDate> = emptySet(),
    val byDate: Map<LocalDate, Map<Int, List<AppReelCount>>> = emptyMap(),
)

internal fun visibleReelApps(
    enabledApps: Set<String>,
    installedApps: Set<String>,
    recorded: Map<String, Int>,
): Set<String> {
    return enabledApps.filter { packageName ->
        packageName in installedApps || (recorded[packageName] ?: 0) > 0
    }.toSet()
}

internal fun reelCountsByApp(
    recorded: Map<String, Int>,
    enabledApps: Set<String>,
): List<AppReelCount> {
    return enabledApps
        .map { packageName ->
            AppReelCount(
                packageName = packageName,
                count = recorded[packageName] ?: 0,
            )
        }
        .sortedWith(
            compareByDescending<AppReelCount> { it.count }.thenBy { it.packageName },
        )
}
