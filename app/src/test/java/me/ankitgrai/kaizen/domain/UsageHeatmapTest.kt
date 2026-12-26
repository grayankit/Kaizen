package me.ankitgrai.kaizen.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageHeatmapTest {
    @Test
    fun twelveWeekGridEndsWithCurrentWeek() {
        val today = LocalDate.of(2026, 12, 26)
        val weeks = heatmapWeeks(today)

        assertEquals(12, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        assertTrue(weeks.all { week -> week.first().dayOfWeek == DayOfWeek.MONDAY })
        assertTrue(weeks.all { week -> week.last().dayOfWeek == DayOfWeek.SUNDAY })
        assertEquals(LocalDate.of(2026, 10, 5), weeks.first().first())
        assertTrue(weeks.any { today in it })
        assertEquals(1L, weeks.sumOf { week -> week.count { it == today }.toLong() })
    }

    @Test
    fun monthGridDropsRowsWithoutDaysInMonth() {
        val february = YearMonth.of(2026, 2)
        val weeks = heatmapMonthWeeks(february)

        assertEquals(5, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        assertTrue(weeks.all { week -> week.any { YearMonth.from(it) == february } })
        assertEquals(LocalDate.of(2026, 1, 26), weeks.first().first())
        assertEquals(LocalDate.of(2026, 3, 1), weeks.last().last())
        assertTrue(weeks.flatten().any { it == february.atDay(1) })
        assertFalse(weeks.flatten().any { YearMonth.from(it) == YearMonth.of(2026, 3) && it.dayOfMonth > 1 })
    }

    @Test
    fun intensityLevelsUseRelativeUsage() {
        assertEquals(0, heatmapLevel(0L, 1_000L))
        assertEquals(0, heatmapLevel(0L, 0L))
        assertEquals(1, heatmapLevel(1L, 0L))
        assertEquals(1, heatmapLevel(250L, 1_000L))
        assertEquals(2, heatmapLevel(251L, 1_000L))
        assertEquals(2, heatmapLevel(500L, 1_000L))
        assertEquals(3, heatmapLevel(501L, 1_000L))
        assertEquals(3, heatmapLevel(750L, 1_000L))
        assertEquals(4, heatmapLevel(751L, 1_000L))
        assertEquals(4, heatmapLevel(1_000L, 1_000L))
    }
}
