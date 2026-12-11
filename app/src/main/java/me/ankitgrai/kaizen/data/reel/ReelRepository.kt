package me.ankitgrai.kaizen.data.reel

import android.content.Context
import java.time.LocalDate
import kotlin.comparisons.compareByDescending
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.ankitgrai.kaizen.data.local.KaizenDatabase
import me.ankitgrai.kaizen.data.local.ReelSessionEntity

class ReelRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = KaizenDatabase.get(appContext).reelDao()
    private val writes = Mutex()

    suspend fun recordSwipe(packageName: String) = withContext(Dispatchers.IO) {
        val date = LocalDate.now().toString()
        writes.withLock {
            val next = (dao.swipeCount(date, packageName) ?: 0) + 1
            dao.upsert(listOf(ReelSessionEntity(date, packageName, next)))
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
