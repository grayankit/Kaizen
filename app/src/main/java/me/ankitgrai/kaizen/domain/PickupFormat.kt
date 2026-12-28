package me.ankitgrai.kaizen.domain

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Formats a minute-of-day pickup time, or returns a dash when no pickup was recorded. */
fun formatPickupTime(minuteOfDay: Int?, locale: Locale): String {
    if (minuteOfDay == null) return "—"
    val minute = minuteOfDay.coerceIn(0, 1439)
    return LocalTime.of(minute / 60, minute % 60)
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
}
