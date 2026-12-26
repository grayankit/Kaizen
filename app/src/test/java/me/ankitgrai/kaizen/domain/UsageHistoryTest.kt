package me.ankitgrai.kaizen.domain

import java.time.LocalDate
import me.ankitgrai.kaizen.data.usage.DailyDeviceUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsageHistoryTest {
    private val wednesday = LocalDate.of(2026, 11, 18)
    private val monday = LocalDate.of(2026, 11, 16)

    private fun day(date: LocalDate, millis: Long) = DailyDeviceUsage(
        date = date,
        totalUsageMillis = millis,
    )

    @Test
    fun weekHistoryFillsMissingDaysAndStopsAtToday() {
        val mondayUsage = day(monday, 3_600_000L)
        val tuesdayUsage = day(monday.plusDays(1), 1_800_000L)
        val wednesdayUsage = day(wednesday, 0L)

        val period = historyPeriod(
            days = listOf(mondayUsage, tuesdayUsage, wednesdayUsage),
            selectedPeriod = UsagePeriod.WEEK,
            periodDate = wednesday,
            selectedDate = wednesday,
            today = wednesday,
        )

        assertEquals(7, period.chartDays.size)
        assertEquals(monday, period.periodStart)
        assertEquals(wednesday, period.periodEnd)
        assertEquals(listOf(mondayUsage, tuesdayUsage, wednesdayUsage), period.recordedDays)
        assertEquals(5_400_000L, period.totalUsage)
        assertEquals(1_800_000L, period.averageUsage)
        assertEquals(wednesdayUsage, period.selectedDay)
    }

    @Test
    fun missingHistoryDaysAreNotCountedInTheAverage() {
        val mondayUsage = day(monday, 4_000_000L)

        val period = historyPeriod(
            days = listOf(mondayUsage),
            selectedPeriod = UsagePeriod.WEEK,
            periodDate = wednesday,
            selectedDate = monday,
            today = wednesday,
        )

        assertEquals(listOf(mondayUsage), period.recordedDays)
        assertEquals(4_000_000L, period.totalUsage)
        assertEquals(4_000_000L, period.averageUsage)
        assertEquals(mondayUsage, period.selectedDay)
    }

    @Test
    fun recordedZeroUsageStillCountsTowardTheAverage() {
        val mondayUsage = day(monday, 6_000_000L)
        val tuesdayUsage = day(monday.plusDays(1), 0L)

        val period = historyPeriod(
            days = listOf(mondayUsage, tuesdayUsage),
            selectedPeriod = UsagePeriod.WEEK,
            periodDate = wednesday,
            selectedDate = monday,
            today = wednesday,
        )

        assertEquals(2, period.recordedDays.size)
        assertEquals(6_000_000L, period.totalUsage)
        assertEquals(3_000_000L, period.averageUsage)
    }

    @Test
    fun emptyRecordedDaysHaveZeroAverage() {
        assertEquals(0L, averageUsage(emptyList(), 0L))
        assertEquals(0L, averageUsage(emptyList(), 9_000L))
    }

    @Test
    fun selectedChartDayFallsBackToLatestDayThatIsNotInTheFuture() {
        val chartDays = chartDates(UsagePeriod.WEEK, wednesday).map { date ->
            DailyDeviceUsage(date = date, totalUsageMillis = 0L, recorded = date <= wednesday)
        }

        assertEquals(
            wednesday,
            selectedChartDay(chartDays, wednesday.plusYears(1), wednesday)?.date,
        )
        assertEquals(
            monday,
            selectedChartDay(chartDays, monday, wednesday)?.date,
        )
    }

    @Test
    fun selectedChartDayCanBeNullWhenEveryDayIsInTheFuture() {
        val futureDay = DailyDeviceUsage(
            date = wednesday.plusDays(1),
            totalUsageMillis = 0L,
            recorded = false,
        )

        assertNull(selectedChartDay(listOf(futureDay), wednesday, wednesday))
    }
}
