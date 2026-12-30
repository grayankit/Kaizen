package me.ankitgrai.kaizen.domain

import java.time.LocalDate
import me.ankitgrai.kaizen.data.usage.DailyDeviceMetrics
import me.ankitgrai.kaizen.data.usage.DailyDeviceUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeeklyCheckInTest {
    // Wednesday, so this week covers Monday through Wednesday only.
    private val wednesday = LocalDate.of(2026, 12, 30)
    private val thisMonday = LocalDate.of(2026, 12, 28)
    private val lastMonday = LocalDate.of(2026, 12, 21)
    private val lastSunday = LocalDate.of(2026, 12, 27)

    private fun day(date: LocalDate, millis: Long, recorded: Boolean = true) =
        DailyDeviceUsage(date = date, totalUsageMillis = millis, recorded = recorded)

    private fun metric(date: LocalDate, unlocks: Int) =
        DailyDeviceMetrics(date = date, unlockCount = unlocks)

    @Test
    fun comparesThisWeekSoFarWithLastWeekUsingRecordedDaysOnly() {
        val summary = weeklyCheckIn(
            today = wednesday,
            deviceDays = listOf(
                day(thisMonday, 3_600_000L),
                day(thisMonday.plusDays(1), 1_800_000L),
                day(thisMonday.plusDays(2), 0L),
                day(lastMonday, 2_400_000L),
                day(lastMonday.plusDays(1), 3_600_000L),
                day(lastMonday.plusDays(3), 4_800_000L, recorded = false),
                day(lastSunday, 2_400_000L),
            ),
            metrics = listOf(
                metric(thisMonday, 40),
                metric(thisMonday.plusDays(1), 60),
                metric(lastMonday, 50),
                metric(lastMonday.plusDays(1), 70),
                metric(lastSunday, 80),
            ),
            reelSwipesByDate = mapOf(
                thisMonday to 12,
                thisMonday.plusDays(2) to 8,
                lastMonday to 30,
                lastSunday to 20,
                wednesday.plusDays(1) to 999,
            ),
            thisWeekMostUsedApp = "Instagram",
            lastWeekMostUsedApp = "YouTube",
        )

        assertEquals(1_800_000L, summary.thisWeek.averageScreenTimeMillis)
        assertEquals(50, summary.thisWeek.averagePickups)
        assertEquals(20, summary.thisWeek.reelSwipes)
        assertEquals("Instagram", summary.thisWeek.mostUsedApp)

        assertEquals(2_800_000L, summary.lastWeek.averageScreenTimeMillis)
        assertEquals(67, summary.lastWeek.averagePickups)
        assertEquals(50, summary.lastWeek.reelSwipes)
        assertEquals("YouTube", summary.lastWeek.mostUsedApp)
    }

    @Test
    fun emptyWeeksKeepAveragesUnknownInsteadOfZero() {
        val summary = weeklyCheckIn(
            today = wednesday,
            deviceDays = emptyList(),
            metrics = emptyList(),
            reelSwipesByDate = emptyMap(),
            thisWeekMostUsedApp = null,
            lastWeekMostUsedApp = null,
        )

        assertNull(summary.thisWeek.averageScreenTimeMillis)
        assertNull(summary.thisWeek.averagePickups)
        assertNull(summary.thisWeek.mostUsedApp)
        assertEquals(0, summary.thisWeek.reelSwipes)
        assertNull(summary.lastWeek.averageScreenTimeMillis)
        assertNull(summary.lastWeek.averagePickups)
        assertNull(summary.lastWeek.mostUsedApp)
        assertEquals(0, summary.lastWeek.reelSwipes)
    }

    @Test
    fun mondayStartsANewWeekAndLastWeekIsFullMondayToSunday() {
        val monday = LocalDate.of(2026, 12, 28)
        val summary = weeklyCheckIn(
            today = monday,
            deviceDays = listOf(
                day(monday.minusDays(1), 1_200_000L),
                day(monday.minusDays(7), 2_400_000L),
                day(monday, 600_000L),
            ),
            metrics = listOf(
                metric(monday.minusDays(1), 90),
                metric(monday, 30),
            ),
            reelSwipesByDate = mapOf(
                monday.minusDays(7) to 10,
                monday.minusDays(1) to 20,
                monday to 5,
            ),
            thisWeekMostUsedApp = "YouTube",
            lastWeekMostUsedApp = "TikTok",
        )

        assertEquals(600_000L, summary.thisWeek.averageScreenTimeMillis)
        assertEquals(30, summary.thisWeek.averagePickups)
        assertEquals(5, summary.thisWeek.reelSwipes)
        assertEquals(1_800_000L, summary.lastWeek.averageScreenTimeMillis)
        assertEquals(90, summary.lastWeek.averagePickups)
        assertEquals(30, summary.lastWeek.reelSwipes)
    }

    @Test
    fun laterRecordedDaysDoNotLeakIntoLastWeek() {
        val summary = weeklyCheckIn(
            today = wednesday,
            deviceDays = listOf(
                day(thisMonday.minusDays(8), 9_000_000L),
                day(wednesday.plusDays(1), 1_000_000L),
            ),
            metrics = listOf(
                metric(thisMonday.minusDays(8), 500),
                metric(wednesday.plusDays(1), 600),
            ),
            reelSwipesByDate = mapOf(
                thisMonday.minusDays(8) to 500,
                wednesday.plusDays(1) to 600,
            ),
            thisWeekMostUsedApp = null,
            lastWeekMostUsedApp = null,
        )

        assertNull(summary.thisWeek.averageScreenTimeMillis)
        assertNull(summary.thisWeek.averagePickups)
        assertEquals(0, summary.thisWeek.reelSwipes)
        assertNull(summary.lastWeek.averageScreenTimeMillis)
        assertNull(summary.lastWeek.averagePickups)
        assertEquals(0, summary.lastWeek.reelSwipes)
    }
}
