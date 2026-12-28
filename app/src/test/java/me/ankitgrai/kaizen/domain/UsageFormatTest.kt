package me.ankitgrai.kaizen.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageFormatTest {
    private val tuesday = LocalDate.of(2026, 11, 17)
    private val locale = Locale.US

    @Test
    fun formatDurationOmitsZeroHours() {
        assertEquals("0m", formatDuration(0L))
        assertEquals("0m", formatDuration(59_999L))
        assertEquals("1m", formatDuration(60_000L))
        assertEquals("1h 0m", formatDuration(3_600_000L))
        assertEquals("1h 1m", formatDuration(3_660_000L))
    }

    @Test
    fun formatDurationCanKeepZeroHours() {
        assertEquals("0h 30m", formatDuration(1_800_000L, alwaysShowHours = true))
    }

    @Test
    fun formatUsageDurationMarksPositiveSubMinuteUsage() {
        assertEquals("0m", formatUsageDuration(0L))
        assertEquals("<1m", formatUsageDuration(1L))
        assertEquals("<1m", formatUsageDuration(59_999L))
        assertEquals("1m", formatUsageDuration(60_000L))
    }

    @Test
    fun formatGoalDurationDropsZeroMinutes() {
        assertEquals("0m", formatGoalDuration(0L))
        assertEquals("<1m", formatGoalDuration(1L))
        assertEquals("30m", formatGoalDuration(1_800_000L))
        assertEquals("1h", formatGoalDuration(3_600_000L))
        assertEquals("1h 1m", formatGoalDuration(3_660_000L))
    }

    @Test
    fun categorizeAppUsesKeywordOrder() {
        assertEquals("Social", categorizeApp("com.instagram.android", "Instagram"))
        assertEquals("Video", categorizeApp("com.google.android.youtube", "YouTube"))
        assertEquals("Video", categorizeApp("com.google.android.apps.youtube.music", "YT Music"))
        assertEquals("Music", categorizeApp("com.spotify.music", "Spotify"))
        assertEquals("Games", categorizeApp("com.miHoYo.GenshinImpact", "Genshin"))
        assertEquals("Work", categorizeApp("com.Slack", "Slack"))
        assertEquals("Other", categorizeApp("com.android.settings", "Settings"))
    }

    @Test
    fun initialsTakeTwoWords() {
        assertEquals("YT", initials("You Tube"))
        assertEquals("I", initials("instagram"))
        assertEquals("?", initials("   "))
    }

    @Test
    fun weekStartsOnMonday() {
        assertEquals(LocalDate.of(2026, 11, 16), weekDates(tuesday).first())
        assertEquals(LocalDate.of(2026, 11, 22), weekDates(tuesday).last())
        assertEquals(7, weekDates(tuesday).size)
    }

    @Test
    fun periodShiftAndAdvance() {
        assertEquals(tuesday.minusWeeks(1), shiftPeriod(tuesday, UsagePeriod.WEEK, -1))
        assertEquals(tuesday.plusMonths(1), shiftPeriod(tuesday, UsagePeriod.MONTH, 1))
        assertFalse(canAdvance(tuesday, UsagePeriod.DAY, tuesday))
        assertTrue(canAdvance(tuesday.minusDays(1), UsagePeriod.DAY, tuesday))
    }

    @Test
    fun periodLabelUsesLocale() {
        assertEquals("17 Nov 2026", periodLabel(tuesday, UsagePeriod.DAY, locale))
        assertEquals("16 Nov – 22 Nov", periodLabel(tuesday, UsagePeriod.WEEK, locale))
        assertEquals("November 2026", periodLabel(tuesday, UsagePeriod.MONTH, locale))
    }

    @Test
    fun monthGridIsSixMondayWeeks() {
        val grid = monthGrid(YearMonth.of(2026, 11))
        assertEquals(42, grid.size)
        assertEquals(LocalDate.of(2026, 10, 26), grid.first())
        assertEquals(DayOfWeek.MONDAY, grid.first().dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, grid.last().dayOfWeek)
        assertEquals(LocalDate.of(2026, 11, 1), grid[6])
        assertTrue((1..30).all { day -> LocalDate.of(2026, 11, day) in grid })
    }

    @Test
    fun sameWeekCrossesMonthBoundary() {
        assertTrue(sameWeek(LocalDate.of(2026, 10, 26), LocalDate.of(2026, 11, 1)))
        assertFalse(sameWeek(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2)))
    }

    @Test
    fun pickerCannotOpenAFutureMonthOrYear() {
        assertFalse(canPageToMonth(YearMonth.of(2026, 12), tuesday))
        assertTrue(canPageToMonth(YearMonth.of(2026, 11), tuesday))
        assertTrue(canPageToMonth(YearMonth.of(2026, 10), tuesday))
        assertFalse(canPageToYear(2027, tuesday))
        assertTrue(canPageToYear(2026, tuesday))
    }

    @Test
    fun dateForPickStaysInsideTheMonthAndToday() {
        val preferred = LocalDate.of(2026, 1, 31)
        assertEquals(
            LocalDate.of(2026, 2, 28),
            dateForPick(UsagePeriod.MONTH, LocalDate.of(2026, 2, 1), preferred, tuesday),
        )
        assertEquals(
            tuesday,
            dateForPick(UsagePeriod.MONTH, LocalDate.of(2026, 12, 1), preferred, tuesday),
        )
        assertEquals(
            LocalDate.of(2026, 11, 10),
            dateForPick(UsagePeriod.DAY, LocalDate.of(2026, 11, 10), preferred, tuesday),
        )
        assertEquals(
            tuesday,
            dateForPick(UsagePeriod.WEEK, LocalDate.of(2026, 11, 20), preferred, tuesday),
        )
    }

    @Test
    fun futureHourIsLaterTodayOnly() {
        val now = LocalTime.of(14, 30)
        assertTrue(isFutureHour(tuesday, 15, tuesday, now))
        assertFalse(isFutureHour(tuesday, 14, tuesday, now))
        assertFalse(isFutureHour(tuesday.minusDays(1), 23, tuesday, now))
    }
}
