package me.ankitgrai.kaizen.data.reel

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.comparisons.compareByDescending
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.ankitgrai.kaizen.data.local.KaizenDatabase
import me.ankitgrai.kaizen.data.local.ReelHourEntity
import me.ankitgrai.kaizen.data.local.ReelSessionEntity

class ReelRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = KaizenDatabase.get(appContext).reelDao()
    private val writes = Mutex()

    suspend fun recordSwipe(packageName: String) = withContext(Dispatchers.IO) {
        val now = LocalDateTime.now()
        val date = now.toLocalDate().toString()
        val hour = now.hour
        writes.withLock {
            val next = (dao.swipeCount(date, packageName) ?: 0) + 1
            dao.upsert(listOf(ReelSessionEntity(date, packageName, next)))
            val hourNext = (dao.hourSwipeCount(date, hour, packageName) ?: 0) + 1
            dao.upsertHours(listOf(ReelHourEntity(date, hour, packageName, hourNext)))
        }
    }

    suspend fun todayTotal(enabledApps: Set<String>): Int = withContext(Dispatchers.IO) {
        dao.forDate(LocalDate.now().toString())
            .filter { it.packageName in enabledApps }
            .sumOf { it.swipeCount }
    }

    suspend fun todayByApp(enabledApps: Set<String>): List<AppReelCount> =
        withContext(Dispatchers.IO) {
            val recorded = dao.forDate(LocalDate.now().toString())
                .associate { it.packageName to it.swipeCount }
            labeled(recorded, enabledApps)
        }

    suspend fun historyByDay(enabledApps: Set<String>): Map<LocalDate, List<AppReelCount>> =
        withContext(Dispatchers.IO) {
            val today = LocalDate.now()
            val byDate = dao.allSessions()
                .filter { it.packageName in enabledApps }
                .groupBy { it.date }
            val installed = ReelApps.installedChoices(appContext)
                .associate { it.packageName to it.label }
            val dates = byDate.keys.mapNotNull { raw ->
                runCatching { LocalDate.parse(raw) }.getOrNull()
            }.filter { !it.isAfter(today) }.toMutableSet()
            dates += today
            dates.associate { date ->
                val recorded = byDate[date.toString()]
                    .orEmpty()
                    .associate { it.packageName to it.swipeCount }
                date to labeled(recorded, enabledApps, installed)
            }
        }

    suspend fun historyByHour(enabledApps: Set<String>): ReelHourHistory =
        withContext(Dispatchers.IO) {
            val rows = dao.allHours()
            val tracked = rows.mapNotNull { row ->
                runCatching { LocalDate.parse(row.date) }.getOrNull()
            }.toSet()
            val installed = ReelApps.installedChoices(appContext)
                .associate { it.packageName to it.label }
            val byDate = rows
                .filter { it.packageName in enabledApps }
                .groupBy { runCatching { LocalDate.parse(it.date) }.getOrNull() }
                .mapNotNull { (date, dayRows) ->
                    if (date == null) return@mapNotNull null
                    val byHour = dayRows.groupBy { it.hour }.mapValues { (_, hourRows) ->
                        labeled(
                            hourRows.associate { it.packageName to it.swipeCount },
                            enabledApps,
                            installed,
                        )
                    }
                    date to byHour
                }
                .toMap()
            ReelHourHistory(trackedDates = tracked, byDate = byDate)
        }

    private fun labeled(
        recorded: Map<String, Int>,
        enabledApps: Set<String>,
    ): List<AppReelCount> {
        val installed = ReelApps.installedChoices(appContext)
            .associate { it.packageName to it.label }
        return labeled(recorded, enabledApps, installed)
    }

    private fun labeled(
        recorded: Map<String, Int>,
        enabledApps: Set<String>,
        installed: Map<String, String>,
    ): List<AppReelCount> {
        val visible = visibleReelApps(enabledApps, installed.keys, recorded)
        return reelCountsByApp(recorded, visible)
            .map { count ->
                count.copy(
                    label = installed[count.packageName] ?: ReelApps.label(count.packageName),
                )
            }
            .sortedWith(
                compareByDescending<AppReelCount> { it.count }
                    .thenBy { it.label.lowercase() }
                    .thenBy { it.packageName },
            )
    }
}
