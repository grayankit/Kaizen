package me.ankitgrai.kaizen.domain

fun formatDuration(
    milliseconds: Long,
    alwaysShowHours: Boolean = false,
): String {
    val totalMinutes = milliseconds / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0 || alwaysShowHours) {
        "${hours}h ${minutes}m"
    } else {
        "${minutes}m"
    }
}

/** Positive durations under one minute display as "<1m" instead of "0m". */
fun formatUsageDuration(milliseconds: Long): String =
    if (milliseconds in 1 until 60_000L) "<1m" else formatDuration(milliseconds)

/** Goal and progress copy that drops zero minutes: "1h", not "1h 0m". */
fun formatGoalDuration(milliseconds: Long): String {
    if (milliseconds in 1 until 60_000L) return "<1m"
    val totalMinutes = milliseconds / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        else -> "${minutes}m"
    }
}
