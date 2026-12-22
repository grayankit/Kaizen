package me.ankitgrai.kaizen.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class UsagePeriod {
    DAY,
    WEEK,
    MONTH,
    ;

    val label: String
        get() = name.lowercase().replaceFirstChar { it.uppercase() }
}

fun LocalDate.formatWeekdayDate(locale: Locale): String =
    format(DateTimeFormatter.ofPattern("EEEE, MMM d", locale))

fun LocalDate.formatShortWeekdayDate(locale: Locale): String =
    format(DateTimeFormatter.ofPattern("EEE, MMM d", locale))

fun LocalDate.formatDayMonth(locale: Locale): String =
    format(DateTimeFormatter.ofPattern("dd MMM", locale))

fun LocalDate.formatShortDayMonth(locale: Locale): String =
    format(DateTimeFormatter.ofPattern("d MMM", locale))

fun LocalDate.formatDayMonthYear(locale: Locale): String =
    format(DateTimeFormatter.ofPattern("dd MMM yyyy", locale))

fun LocalDate.formatMonthYear(locale: Locale): String =
    format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))

fun LocalDate.formatWeekdayNarrow(locale: Locale): String =
    dayOfWeek.getDisplayName(TextStyle.NARROW, locale)

fun LocalDate.formatWeekdayShort(locale: Locale): String =
    format(DateTimeFormatter.ofPattern("EE", locale))

fun LocalDate.formatWeekdayAbbrev(locale: Locale): String =
    format(DateTimeFormatter.ofPattern("EEE", locale))

fun hourTickLabel(hour: Int, locale: Locale): String =
    LocalTime.of(hour, 0).format(DateTimeFormatter.ofPattern("h", locale))

fun formatHourRange(hour: Int, locale: Locale): String {
    val start = LocalTime.of(hour, 0)
    val end = start.plusHours(1)
    val pattern = DateTimeFormatter.ofPattern("h:mm a", locale)
    return "${start.format(pattern)} – ${end.format(pattern)}"
}

fun isFutureHour(
    date: LocalDate,
    hour: Int,
    today: LocalDate,
    now: LocalTime = LocalTime.now(),
): Boolean = date == today && hour > now.hour

fun weekDates(anchor: LocalDate): List<LocalDate> {
    val start = anchor.with(DayOfWeek.MONDAY)
    return (0..6).map { start.plusDays(it.toLong()) }
}

fun monthDates(anchor: LocalDate): List<LocalDate> =
    (1..anchor.lengthOfMonth()).map { anchor.withDayOfMonth(it) }

fun chartDates(period: UsagePeriod, anchor: LocalDate): List<LocalDate> = when (period) {
    UsagePeriod.DAY -> listOf(anchor)
    UsagePeriod.WEEK -> weekDates(anchor)
    UsagePeriod.MONTH -> monthDates(anchor)
}

fun shiftPeriod(date: LocalDate, period: UsagePeriod, steps: Long): LocalDate = when (period) {
    UsagePeriod.DAY -> date.plusDays(steps)
    UsagePeriod.WEEK -> date.plusWeeks(steps)
    UsagePeriod.MONTH -> date.plusMonths(steps)
}

fun canAdvance(date: LocalDate, period: UsagePeriod, today: LocalDate): Boolean =
    !shiftPeriod(date, period, 1).isAfter(today)

fun periodLabel(date: LocalDate, period: UsagePeriod, locale: Locale): String = when (period) {
    UsagePeriod.DAY -> date.formatDayMonthYear(locale)
    UsagePeriod.WEEK -> {
        val start = date.with(DayOfWeek.MONDAY)
        val end = start.plusDays(6)
        "${start.formatDayMonth(locale)} – ${end.formatDayMonth(locale)}"
    }
    UsagePeriod.MONTH -> date.formatMonthYear(locale)
}

private const val CALENDAR_CELLS = 42

/** Monday-aligned month grid, including leading and trailing days from adjacent months. */
fun monthGrid(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1)
    val lead = (first.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong()
    val start = first.minusDays(lead)
    return List(CALENDAR_CELLS) { start.plusDays(it.toLong()) }
}

fun sameWeek(first: LocalDate, second: LocalDate): Boolean =
    first.with(DayOfWeek.MONDAY) == second.with(DayOfWeek.MONDAY)

fun canPageToMonth(month: YearMonth, today: LocalDate): Boolean =
    !month.atDay(1).isAfter(today)

fun canPageToYear(year: Int, today: LocalDate): Boolean = year <= today.year

/**
 * Date a picker selection should land on.
 * Month picks keep the current day-of-month when that day exists. Nothing lands after [today].
 */
fun dateForPick(
    period: UsagePeriod,
    tapped: LocalDate,
    preferred: LocalDate,
    today: LocalDate,
): LocalDate {
    val chosen = when (period) {
        UsagePeriod.DAY, UsagePeriod.WEEK -> tapped
        UsagePeriod.MONTH -> {
            val month = YearMonth.from(tapped)
            month.atDay(preferred.dayOfMonth.coerceAtMost(month.lengthOfMonth()))
        }
    }
    return chosen.coerceAtMost(today)
}
