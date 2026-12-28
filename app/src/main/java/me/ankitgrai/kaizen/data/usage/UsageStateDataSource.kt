package me.ankitgrai.kaizen.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal val NON_SCREEN_TIME = setOf(
    "com.samsung.android.emergency",
    "com.samsung.android.incallui",
    "com.samsung.android.dialer",
    "com.android.phone",
    "com.android.systemui"
)

class UsageStateDataSource (
    private val context: Context
){
    private val appsOpsManager =
        context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    fun hasUsageAccess(): Boolean{
        return appsOpsManager.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        ) == AppOpsManager.MODE_ALLOWED
    }
    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
    }
    /**
     * Screen-on time for the days Android's event log still contains.
     * A quiet observed day is a real zero. A day with no events is omitted.
     */
    fun observeRecentUsage(
        days: Int = 14,
        excludedPackages: Set<String> = emptySet(),
    ): ObservedUsage {
        require(days > 0) { "Days must be greater than zero." }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val windowStart = today.minusDays((days - 1).toLong())
        val windowStartMillis = windowStart.atStartOfDay(zone).toInstant().toEpochMilli()
        val now = System.currentTimeMillis()
        val events = usageStatsManager.queryEvents(
            windowStartMillis - DAY_MILLIS,
            now
        ) ?: return emptyObservedUsage()

        val slices = UsageSliceAccumulator(
            zone = zone,
            windowStart = windowStart,
            today = today,
            windowStartMillis = windowStartMillis,
            now = now,
            excludedPackages = excludedPackages,
        )
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val type = when (event.eventType) {
                UsageEvents.Event.SCREEN_INTERACTIVE -> UsageEventType.SCREEN_INTERACTIVE
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> UsageEventType.SCREEN_NON_INTERACTIVE
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventType.ACTIVITY_RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED -> UsageEventType.ACTIVITY_PAUSED
                UsageEvents.Event.ACTIVITY_STOPPED -> UsageEventType.ACTIVITY_STOPPED
                else -> null
            }
            slices.onEvent(event.timeStamp, type, event.packageName ?: "")
        }
        slices.finish()
        return slices.toObservedUsage()
    }
}

internal enum class UsageEventType {
    SCREEN_INTERACTIVE,
    SCREEN_NON_INTERACTIVE,
    ACTIVITY_RESUMED,
    ACTIVITY_PAUSED,
    ACTIVITY_STOPPED,
}

private const val DAY_MILLIS = 24 * 60 * 60 * 1000L

private fun emptyObservedUsage() = ObservedUsage(null, emptyMap(), emptyList())

internal class UsageSliceAccumulator(
    private val zone: ZoneId,
    private val windowStart: LocalDate,
    private val today: LocalDate,
    private val windowStartMillis: Long,
    private val now: Long,
    private val excludedPackages: Set<String> = emptySet(),
) {
    private var screenOn = false
    private var resumedPackage: String? = null
    private var countingSince: Long? = null
    private var oldestEvent: Long? = null
    private val deviceSlices = mutableMapOf<LocalDate, Long>()
    private val unlockCounts = mutableMapOf<LocalDate, Int>()
    private val firstPickupMinutes = mutableMapOf<LocalDate, Int>()
    private val hourSlices = mutableMapOf<Pair<LocalDate, Int>, Long>()
    private val appSlices = mutableMapOf<Pair<LocalDate, String>, Long>()
    private val appHourSlices = mutableMapOf<Triple<LocalDate, Int, String>, Long>()

    fun onEvent(time: Long, type: UsageEventType?, packageName: String) {
        rememberOldest(time)
        when (type) {
            UsageEventType.SCREEN_INTERACTIVE -> {
                recordUnlock(time)
                startScreen(time)
            }
            UsageEventType.SCREEN_NON_INTERACTIVE -> stopScreen(time)
            UsageEventType.ACTIVITY_RESUMED -> resume(packageName, time)
            UsageEventType.ACTIVITY_PAUSED,
            UsageEventType.ACTIVITY_STOPPED -> pause(packageName, time)
            null -> Unit
        }
    }

    fun finish() {
        addElapsed(now)
    }

    fun toObservedUsage(): ObservedUsage {
        val oldest = oldestEvent ?: return emptyObservedUsage()
        val earliest = maxOf(
            Instant.ofEpochMilli(oldest).atZone(zone).toLocalDate(),
            windowStart
        )
        if (earliest.isAfter(today)) return emptyObservedUsage()
        return ObservedUsage(
            earliestObserved = earliest,
            deviceTotals = deviceTotals(earliest),
            appTotals = appTotals(earliest),
            hourTotals = hourTotals(earliest),
            appHourTotals = appHourTotals(earliest),
            deviceMetrics = deviceMetrics(earliest),
        )
    }

    private fun rememberOldest(time: Long) {
        val oldest = oldestEvent
        if (oldest == null || time < oldest) oldestEvent = time
    }

    private fun recordUnlock(time: Long) {
        val zoned = Instant.ofEpochMilli(time).atZone(zone)
        val date = zoned.toLocalDate()
        if (date.isBefore(windowStart) || date.isAfter(today)) return
        unlockCounts[date] = unlockCounts.getOrDefault(date, 0) + 1
        val minute = zoned.hour * 60 + zoned.minute
        val first = firstPickupMinutes[date]
        if (first == null || minute < first) firstPickupMinutes[date] = minute
    }

    private fun startScreen(time: Long) {
        screenOn = true
        maybeStart(time)
    }

    private fun stopScreen(time: Long) {
        addElapsed(time)
        screenOn = false
    }

    private fun resume(packageName: String, time: Long) {
        addElapsed(time)
        resumedPackage = packageName
        maybeStart(time)
    }

    private fun pause(packageName: String, time: Long) {
        if (packageName != resumedPackage) return
        addElapsed(time)
        resumedPackage = null
    }

    private fun maybeStart(at: Long) {
        if (screenOn && resumedPackage != null && countingSince == null) {
            countingSince = at
        }
    }

    private fun addElapsed(until: Long) {
        val since = countingSince ?: return
        val pkg = resumedPackage
        val from = maxOf(since, windowStartMillis)
        val to = minOf(until, now)
        if (pkg != null && to > from) walkSlices(pkg, from, to)
        countingSince = null
    }

    private fun walkSlices(pkg: String, from: Long, to: Long) {
        var cursor = from
        while (cursor < to) {
            val date = Instant.ofEpochMilli(cursor).atZone(zone).toLocalDate()
            val nextMidnight = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val sliceEnd = minOf(to, nextMidnight)
            recordSlice(date, pkg, cursor, sliceEnd)
            cursor = sliceEnd
        }
    }

    private fun recordSlice(date: LocalDate, pkg: String, from: Long, to: Long) {
        val slice = to - from
        if (!countsAsScreenTime(date, pkg, slice)) return
        deviceSlices[date] = deviceSlices.getOrDefault(date, 0L) + slice
        val key = date to pkg
        appSlices[key] = appSlices.getOrDefault(key, 0L) + slice
        addHourSlices(hourSlices, appHourSlices, zone, date, pkg, from, to)
    }

    private fun countsAsScreenTime(date: LocalDate, pkg: String, slice: Long): Boolean {
        if (slice <= 0) return false
        if (date.isBefore(windowStart) || date.isAfter(today)) return false
        return pkg !in NON_SCREEN_TIME && pkg !in excludedPackages
    }

    private fun deviceTotals(earliest: LocalDate): Map<LocalDate, Long> {
        val totals = mutableMapOf<LocalDate, Long>()
        var date = earliest
        while (!date.isAfter(today)) {
            totals[date] = deviceSlices.getOrDefault(date, 0L)
            date = date.plusDays(1)
        }
        return totals
    }

    private fun appTotals(earliest: LocalDate): List<AppDayUsage> {
        return appSlices
            .filter { (key, _) -> observedDay(key.first, earliest) }
            .map { (key, millis) ->
                AppDayUsage(
                    date = key.first,
                    packageName = key.second,
                    totalUsageMillis = millis,
                )
            }
    }

    private fun hourTotals(earliest: LocalDate): List<HourlyDeviceUsage> = buildList {
        var date = earliest
        while (!date.isAfter(today)) {
            addAll(hoursOn(date))
            date = date.plusDays(1)
        }
    }

    private fun appHourTotals(earliest: LocalDate): List<HourlyAppUsage> {
        return appHourSlices
            .filter { (key, millis) -> millis > 0L && observedDay(key.first, earliest) }
            .map { (key, millis) ->
                HourlyAppUsage(
                    date = key.first,
                    hour = key.second,
                    packageName = key.third,
                    totalUsageMillis = millis,
                )
            }
    }

    private fun hoursOn(date: LocalDate): List<HourlyDeviceUsage> {
        return (0..23).map { hour ->
            HourlyDeviceUsage(
                date = date,
                hour = hour,
                totalUsageMillis = hourSlices.getOrDefault(date to hour, 0L),
            )
        }
    }

    private fun deviceMetrics(earliest: LocalDate): List<DailyDeviceMetrics> = buildList {
        var date = earliest
        while (!date.isAfter(today)) {
            add(
                DailyDeviceMetrics(
                    date = date,
                    unlockCount = unlockCounts.getOrDefault(date, 0),
                    firstPickupMinute = firstPickupMinutes[date],
                )
            )
            date = date.plusDays(1)
        }
    }

    private fun observedDay(date: LocalDate, earliest: LocalDate): Boolean {
        return !date.isBefore(earliest) && !date.isAfter(today)
    }
}

private fun addHourSlices(
    hourSlices: MutableMap<Pair<LocalDate, Int>, Long>,
    appHourSlices: MutableMap<Triple<LocalDate, Int, String>, Long>,
    zone: ZoneId,
    date: LocalDate,
    packageName: String,
    from: Long,
    to: Long,
) {
    var cursor = from
    while (cursor < to) {
        val zoned = Instant.ofEpochMilli(cursor).atZone(zone)
        val nextHour = zoned.truncatedTo(ChronoUnit.HOURS)
            .plusHours(1)
            .toInstant()
            .toEpochMilli()
        val hourEnd = minOf(to, nextHour)
        val amount = hourEnd - cursor
        if (amount > 0) {
            val hour = zoned.hour
            val key = date to hour
            hourSlices[key] = (hourSlices[key] ?: 0L) + amount
            val appKey = Triple(date, hour, packageName)
            appHourSlices[appKey] = (appHourSlices[appKey] ?: 0L) + amount
        }
        cursor = hourEnd
    }
}