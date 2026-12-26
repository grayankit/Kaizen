package me.ankitgrai.kaizen.domain

fun greetingForHour(hour: Int): String = when (hour.coerceIn(0, 23)) {
    in 5..11 -> "Good Morning"
    in 12..16 -> "Good Afternoon"
    in 17..22 -> "Good Evening"
    else -> "Good Night"
}
