package me.ankitgrai.kaizen.data.usage

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageAccumulatorTest {
    private val zone = ZoneId.of("UTC")
    private val day = LocalDate.of(2026, 1, 1)

    private fun startOf(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun accumulator(
        windowStart: LocalDate = day,
        today: LocalDate = day,
        now: Long = startOf(day) + 60_000L,
        excludedPackages: Set<String> = emptySet(),
    ) = UsageSliceAccumulator(
        zone = zone,
        windowStart = windowStart,
        today = today,
        windowStartMillis = startOf(windowStart),
        now = now,
        excludedPackages = excludedPackages,
    )

    @Test
    fun countsForegroundTimeWhileScreenIsOn() {
        val base = startOf(day)
        val acc = accumulator(now = base + 20_000L)
        acc.onEvent(base + 1_000L, UsageEventType.SCREEN_INTERACTIVE, "")
        acc.onEvent(base + 2_000L, UsageEventType.ACTIVITY_RESUMED, "com.example.app")
        acc.onEvent(base + 12_000L, UsageEventType.ACTIVITY_PAUSED, "com.example.app")
        acc.onEvent(base + 13_000L, UsageEventType.SCREEN_NON_INTERACTIVE, "")
        acc.finish()

        val observed = acc.toObservedUsage()
        assertEquals(day, observed.earliestObserved)
        assertEquals(10_000L, observed.deviceTotals[day])
        assertEquals(
            listOf(AppDayUsage(day, "com.example.app", 10_000L)),
            observed.appTotals,
        )
    }

    @Test
    fun screenOffStopsCountingUntilScreenComesBack() {
        val base = startOf(day)
        val acc = accumulator(now = base + 10_000L)
        acc.onEvent(base + 1_000L, UsageEventType.SCREEN_INTERACTIVE, "")
        acc.onEvent(base + 2_000L, UsageEventType.ACTIVITY_RESUMED, "com.example.app")
        acc.onEvent(base + 5_000L, UsageEventType.SCREEN_NON_INTERACTIVE, "")
        acc.onEvent(base + 7_000L, UsageEventType.SCREEN_INTERACTIVE, "")
        acc.onEvent(base + 8_000L, UsageEventType.ACTIVITY_PAUSED, "com.example.app")
        acc.finish()

        val observed = acc.toObservedUsage()
        assertEquals(4_000L, observed.deviceTotals[day])
        assertEquals(4_000L, observed.appTotals.single().totalUsageMillis)
    }

    @Test
    fun splitsUsageAcrossMidnight() {
        val nextDay = day.plusDays(1)
        val midnight = startOf(nextDay)
        val acc = accumulator(
            today = nextDay,
            now = midnight + 10_000L,
        )
        acc.onEvent(midnight - 10_000L, UsageEventType.SCREEN_INTERACTIVE, "")
        acc.onEvent(midnight - 10_000L, UsageEventType.ACTIVITY_RESUMED, "com.example.app")
        acc.onEvent(midnight + 5_000L, UsageEventType.ACTIVITY_PAUSED, "com.example.app")
        acc.finish()

        val observed = acc.toObservedUsage()
        assertEquals(10_000L, observed.deviceTotals[day])
        assertEquals(5_000L, observed.deviceTotals[nextDay])
        assertEquals(
            listOf(
                AppDayUsage(day, "com.example.app", 10_000L),
                AppDayUsage(nextDay, "com.example.app", 5_000L),
            ).sortedBy { it.date },
            observed.appTotals.sortedBy { it.date },
        )
    }

    @Test
    fun excludesNonScreenPackagesAndKeepsQuietObservedDays() {
        val base = startOf(day)
        val today = day.plusDays(2)
        val acc = accumulator(
            today = today,
            now = startOf(day.plusDays(3)) - 1L,
        )
        acc.onEvent(base + 1_000L, UsageEventType.SCREEN_INTERACTIVE, "")
        acc.onEvent(base + 2_000L, UsageEventType.ACTIVITY_RESUMED, "com.android.systemui")
        acc.onEvent(base + 5_000L, UsageEventType.ACTIVITY_PAUSED, "com.android.systemui")
        acc.onEvent(base + 6_000L, UsageEventType.ACTIVITY_RESUMED, "com.example.app")
        acc.onEvent(base + 7_000L, UsageEventType.ACTIVITY_PAUSED, "com.example.app")
        acc.finish()

        val observed = acc.toObservedUsage()
        assertEquals(day, observed.earliestObserved)
        assertEquals(setOf(day, day.plusDays(1), today), observed.deviceTotals.keys)
        assertEquals(1_000L, observed.deviceTotals[day])
        assertEquals(0L, observed.deviceTotals[day.plusDays(1)])
        assertEquals(0L, observed.deviceTotals[today])
        assertEquals(
            listOf(AppDayUsage(day, "com.example.app", 1_000L)),
            observed.appTotals,
        )
        assertTrue(observed.appTotals.none { it.packageName == "com.android.systemui" })
    }

    @Test
    fun excludesConfiguredPackagesFromTotals() {
        val base = startOf(day)
        val acc = accumulator(
            now = base + 20_000L,
            excludedPackages = setOf("com.example.launcher"),
        )
        acc.onEvent(base + 1_000L, UsageEventType.SCREEN_INTERACTIVE, "")
        acc.onEvent(base + 2_000L, UsageEventType.ACTIVITY_RESUMED, "com.example.launcher")
        acc.onEvent(base + 8_000L, UsageEventType.ACTIVITY_PAUSED, "com.example.launcher")
        acc.onEvent(base + 9_000L, UsageEventType.ACTIVITY_RESUMED, "com.example.app")
        acc.onEvent(base + 15_000L, UsageEventType.ACTIVITY_PAUSED, "com.example.app")
        acc.finish()

        val observed = acc.toObservedUsage()
        assertEquals(6_000L, observed.deviceTotals[day])
        assertEquals(
            listOf(AppDayUsage(day, "com.example.app", 6_000L)),
            observed.appTotals,
        )
    }

    @Test
    fun countsUnlocksAndFirstPickupPerObservedDay() {
        val base = startOf(day)
        val nextDay = day.plusDays(1)
        val acc = accumulator(
            today = nextDay,
            now = startOf(nextDay.plusDays(1)) - 1L,
        )
        acc.onEvent(base + 7 * 60_000L, UsageEventType.SCREEN_INTERACTIVE, "")
        acc.onEvent(base + 8 * 60_000L, UsageEventType.SCREEN_NON_INTERACTIVE, "")
        acc.onEvent(base + 42 * 60_000L, UsageEventType.SCREEN_INTERACTIVE, "")
        acc.onEvent(base + 43 * 60_000L, UsageEventType.SCREEN_NON_INTERACTIVE, "")
        acc.finish()

        val observed = acc.toObservedUsage()
        assertEquals(
            listOf(
                DailyDeviceMetrics(day, unlockCount = 2, firstPickupMinute = 7),
                DailyDeviceMetrics(nextDay, unlockCount = 0, firstPickupMinute = null),
            ),
            observed.deviceMetrics,
        )
    }

    @Test
    fun doesNotCountUnlocksBeforeTheObservedWindow() {
        val base = startOf(day)
        val acc = accumulator(
            windowStart = day.plusDays(1),
            today = day.plusDays(1),
            now = startOf(day.plusDays(2)) - 1L,
        )
        acc.onEvent(base + 60_000L, UsageEventType.SCREEN_INTERACTIVE, "")
        acc.finish()

        val observed = acc.toObservedUsage()
        assertEquals(
            listOf(DailyDeviceMetrics(day.plusDays(1), unlockCount = 0, firstPickupMinute = null)),
            observed.deviceMetrics,
        )
    }

    @Test
    fun noEventsMeansNoObservedDays() {
        val observed = accumulator().apply { finish() }.toObservedUsage()
        assertNull(observed.earliestObserved)
        assertTrue(observed.deviceTotals.isEmpty())
        assertTrue(observed.appTotals.isEmpty())
    }
}
