package me.ankitgrai.kaizen.data.usage

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.ankitgrai.kaizen.data.local.DailyAppUsageEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceMetricsEntity
import me.ankitgrai.kaizen.data.local.DailyDeviceUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyAppCoverageEntity
import me.ankitgrai.kaizen.data.local.HourlyAppUsageEntity
import me.ankitgrai.kaizen.data.local.HourlyDeviceUsageEntity
import me.ankitgrai.kaizen.data.local.KaizenDatabase

class UsageRepository internal constructor(
    context: Context,
    private val onUsageChanged: (Context) -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val dataSource = UsageStateDataSource(
        context.applicationContext
    )
    private val historyDao = KaizenDatabase.get(appContext).usageHistoryDao()
    private val refreshMutex = Mutex()
    private val installedMutex = Mutex()
    private val labelCache = ConcurrentHashMap<String, String>()
    @Volatile
    private var installedCache: List<InstalledAppInfo>? = null
    private var cachedToday: List<AppUsageInfo> = emptyList()
    private var snapshotAt = 0L
    private var snapshotReady = false
    @Volatile
    private var homePackage: String? = null

    fun hasUsageAccess(): Boolean{
        return dataSource.hasUsageAccess()
    }

    fun openUsageAccessSettings(){
        dataSource.openUsageAccessSettings()
    }

    suspend fun getInstalledApps(force: Boolean = false): List<InstalledAppInfo> {
        if (!force) installedCache?.let { return it }
        return withContext(Dispatchers.IO) {
            installedMutex.withLock {
                if (!force) installedCache?.let { return@withLock it }
                val packageManager = appContext.packageManager
                val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                packageManager
                    .queryIntentActivities(
                        launcherIntent,
                        PackageManager.MATCH_ALL
                    )
                    .mapNotNull { resolveInfo ->
                        val activityInfo = resolveInfo.activityInfo
                            ?: return@mapNotNull null
                        val packageName = activityInfo.packageName
                        val appName = resolveInfo.loadLabel(packageManager).toString()
                        labelCache[packageName] = appName
                        InstalledAppInfo(
                            packageName = packageName,
                            appName = appName
                        )
                    }
                    .distinctBy { it.packageName }
                    .filterNot { isHiddenLauncher(it.packageName) }
                    .sortedBy { it.appName.lowercase() }
                    .also { installedCache = it }
            }
        }
    }
    /**
     * Every stored device day for this app.
     * A day with no app row is a real zero. A day with no device row was not seen.
     */
    suspend fun getAppUsageHistory(packageName: String): List<DailyAppUsage> {
        return withContext(Dispatchers.IO) {
            refreshUsage()
            val end = LocalDate.now().toString()
            val appDays = historyDao.appUsageUntil(packageName, end).associateBy { it.date }
            historyDao.deviceUsageUntil(end).map { device ->
                appDays[device.date]?.toDailyAppUsage()
                    ?: DailyAppUsage(
                        date = LocalDate.parse(device.date),
                        packageName = packageName,
                        totalTimeInForeground = 0L,
                    )
            }
        }
    }
    suspend fun getDailyDeviceUsage(
        days: Int = 90,
        force: Boolean = false
    ): List<DailyDeviceUsage> {
        return withContext(Dispatchers.IO) {
            refreshUsage(force)
            val end = LocalDate.now()
            val start = end.minusDays((days - 1).toLong())
            historyDao.deviceUsageBetween(start.toString(), end.toString())
                .map { it.toDailyDeviceUsage() }
        }
    }

    suspend fun getDailyDeviceMetrics(
        days: Int = 7,
        force: Boolean = false,
    ): List<DailyDeviceMetrics> {
        return withContext(Dispatchers.IO) {
            refreshUsage(force)
            val end = LocalDate.now()
            val start = end.minusDays((days - 1).toLong())
            historyDao.deviceMetricsBetween(start.toString(), end.toString())
                .map { it.toDailyDeviceMetrics() }
        }
    }

    suspend fun getTodayApps(): List<AppUsageInfo> {
        return withContext(Dispatchers.IO) {
            refreshUsage()
            cachedToday
        }
    }

    suspend fun getAppHourlyUsage(packageName: String, date: LocalDate): AppHourlyUsage {
        return withContext(Dispatchers.IO) {
            refreshUsage()
            val key = date.toString()
            val available = historyDao.appHourCoverageCount(key) > 0
            val hours = if (available) {
                historyDao.appHoursOnDate(packageName, key).map { it.toHourlyAppUsage() }
            } else {
                emptyList()
            }
            AppHourlyUsage(hours = hours, available = available)
        }
    }

    suspend fun getHourlyDeviceUsage(date: LocalDate): List<HourlyDeviceUsage> {
        return withContext(Dispatchers.IO) {
            refreshUsage()
            historyDao.hoursOnDate(date.toString()).map { it.toHourlyDeviceUsage() }
        }
    }

    suspend fun todayDeviceUsageMillis(): Long = withContext(Dispatchers.IO) {
        val today = LocalDate.now().toString()
        historyDao.deviceUsageBetween(today, today)
            .firstOrNull()
            ?.totalUsageMillis
            ?: 0L
    }

    suspend fun getTopAppsBetween(
        start: LocalDate,
        end: LocalDate
    ): List<AppUsageInfo> {
        return withContext(Dispatchers.IO) {
            val installed = getInstalledApps().map { it.packageName }.toSet()
            historyDao.appUsageTotalsBetween(start.toString(), end.toString())
                .filter {
                    it.totalUsageMillis > 0L &&
                        it.packageName in installed &&
                        it.packageName !in NON_SCREEN_TIME &&
                        !isHiddenLauncher(it.packageName)
                }
                .map {
                    AppUsageInfo(
                        packageName = it.packageName,
                        appName = appLabel(it.packageName),
                        totalTimeInForeground = it.totalUsageMillis
                    )
                }
        }
    }

    private fun isHiddenLauncher(packageName: String): Boolean {
        if (packageName in KNOWN_LAUNCHERS) return true
        val home = homePackage ?: resolveHomePackage().also { homePackage = it }
        return packageName == home
    }

    private fun hiddenLauncherPackages(): Set<String> {
        val home = homePackage ?: resolveHomePackage().also { homePackage = it }
        return if (home == null) KNOWN_LAUNCHERS else KNOWN_LAUNCHERS + home
    }

    private fun resolveHomePackage(): String? {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            appContext.packageManager.resolveActivity(
                intent,
                PackageManager.MATCH_DEFAULT_ONLY
            )?.activityInfo?.packageName
        } catch (_: Exception) {
            null
        }
    }

    private fun appLabel(packageName: String): String {
        labelCache[packageName]?.let { return it }
        val label = try {
            val info = appContext.packageManager.getApplicationInfo(packageName, 0)
            appContext.packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName
        }
        return labelCache.putIfAbsent(packageName, label) ?: label
    }

    /**
     * One event walk for every screen. Callers that arrive while this is running
     * wait for it, and a finished snapshot is reused for a minute.
     */
    suspend fun refreshUsage(
        force: Boolean = false,
        publishWidget: Boolean = true
    ): List<AppUsageInfo> {
        return withContext(Dispatchers.IO) {
            var snapshotChanged = false
            val usage = refreshMutex.withLock {
                val now = System.currentTimeMillis()
                if (!force && snapshotReady && now - snapshotAt < SNAPSHOT_TTL_MS) {
                    return@withLock cachedToday
                }
                if (!dataSource.hasUsageAccess()) {
                    return@withLock cachedToday
                }
                val observed = dataSource.observeRecentUsage(
                    days = 14,
                    excludedPackages = hiddenLauncherPackages(),
                )
                if (observed.earliestObserved == null) {
                    return@withLock cachedToday
                }
                val today = LocalDate.now()
                val observedStart = observed.deviceTotals.keys.minOrNull()?.toString()
                    ?: today.toString()
                val storedDays = historyDao
                    .deviceUsageBetween(observedStart, today.toString())
                    .associate { it.date to it.totalUsageMillis }
                // A backup can supply history that this device's event log never saw.
                // Never let an empty observed day erase a stored day with real usage.
                // Also keep a stored day over an implausible near-full-day observed span.
                val preservedDates = preservedObservedDates(observed.deviceTotals, storedDays)
                val deviceDays = observed.deviceTotals
                    .filterKeys { it !in preservedDates }
                historyDao.upsertDeviceDays(
                    deviceDays.map { (date, millis) ->
                        DailyDeviceUsageEntity(
                            date = date.toString(),
                            totalUsageMillis = millis
                        )
                    }
                )
                historyDao.upsertAppDays(
                    observed.appTotals
                        .filter { it.date !in preservedDates }
                        .map { day ->
                            DailyAppUsageEntity(
                                date = day.date.toString(),
                                packageName = day.packageName,
                                totalUsageMillis = day.totalUsageMillis
                            )
                        }
                )
                historyDao.upsertDeviceMetrics(
                    observed.deviceMetrics
                        .filter { it.date !in preservedDates }
                        .map { day ->
                            DailyDeviceMetricsEntity(
                                date = day.date.toString(),
                                unlockCount = day.unlockCount,
                                firstPickupMinute = day.firstPickupMinute,
                            )
                        }
                )
                historyDao.upsertDeviceHours(
                    observed.hourTotals
                        .filter { it.date !in preservedDates }
                        .map { hour ->
                            HourlyDeviceUsageEntity(
                                date = hour.date.toString(),
                                hour = hour.hour,
                                totalUsageMillis = hour.totalUsageMillis
                            )
                        }
                )
                val earliest = observed.earliestObserved
                if (earliest != null) {
                    deviceDays.keys.forEach { date ->
                        historyDao.deleteAppHoursOnDate(date.toString())
                    }
                    historyDao.upsertAppHours(
                        observed.appHourTotals
                            .filter { it.date !in preservedDates }
                            .map { hour ->
                                HourlyAppUsageEntity(
                                    date = hour.date.toString(),
                                    hour = hour.hour,
                                    packageName = hour.packageName,
                                    totalUsageMillis = hour.totalUsageMillis,
                                )
                            }
                    )
                    historyDao.upsertAppHourCoverage(
                        deviceDays.keys.map { date ->
                            HourlyAppCoverageEntity(date.toString())
                        }
                    )
                }
                cachedToday = observed.appTotals
                    .asSequence()
                    .filter {
                        it.date == today &&
                            it.totalUsageMillis > 0L &&
                            !isHiddenLauncher(it.packageName)
                    }
                    .map {
                        AppUsageInfo(
                            packageName = it.packageName,
                            appName = appLabel(it.packageName),
                            totalTimeInForeground = it.totalUsageMillis
                        )
                    }
                    .sortedByDescending { it.totalTimeInForeground }
                    .toList()
                snapshotAt = now
                snapshotReady = true
                snapshotChanged = true
                cachedToday
            }
            if (publishWidget && snapshotChanged) {
                onUsageChanged(appContext)
            }
            usage
        }
    }

    private companion object {
        const val SNAPSHOT_TTL_MS = 60_000L
        val KNOWN_LAUNCHERS = setOf(
            "com.sec.android.app.launcher",
            "com.sec.android.app.desktoplauncher",
            "com.google.android.apps.nexuslauncher",
            "com.android.launcher",
            "com.android.launcher3"
        )
    }
}

internal const val PLAUSIBILITY_DAY_CAP_MILLIS = 23L * 60 * 60 * 1000

/**
 * Observed days that should not replace stored or imported history:
 * - an empty observed day where we already have real usage for that date;
 * - an implausible near-full-day observed span when the stored day is not larger.
 */
internal fun preservedObservedDates(
    observed: Map<LocalDate, Long>,
    stored: Map<String, Long>,
    capMillis: Long = PLAUSIBILITY_DAY_CAP_MILLIS,
): Set<LocalDate> = observed
    .filter { (date, millis) ->
        val storedMillis = stored[date.toString()] ?: 0L
        (millis == 0L && storedMillis > 0L) ||
            (millis >= capMillis && (storedMillis == 0L || storedMillis < millis))
    }
    .keys
