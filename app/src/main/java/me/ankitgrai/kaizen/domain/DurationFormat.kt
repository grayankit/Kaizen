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
