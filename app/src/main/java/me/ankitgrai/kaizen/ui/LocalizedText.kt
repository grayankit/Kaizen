package me.ankitgrai.kaizen.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R

@Composable
fun durationText(milliseconds: Long, alwaysShowHours: Boolean = false): String {
    val totalMinutes = milliseconds / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0 || alwaysShowHours) {
        stringResource(R.string.duration_hours_minutes, hours, minutes)
    } else {
        stringResource(R.string.duration_minutes, minutes)
    }
}

@Composable
fun usageDurationText(milliseconds: Long): String =
    if (milliseconds in 1 until 60_000L) {
        stringResource(R.string.duration_under_minute)
    } else {
        durationText(milliseconds)
    }

@Composable
fun goalDurationText(milliseconds: Long): String {
    if (milliseconds in 1 until 60_000L) return stringResource(R.string.duration_under_minute)
    val totalMinutes = milliseconds / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 ->
            stringResource(R.string.duration_hours_minutes, hours, minutes)
        hours > 0 -> stringResource(R.string.duration_hours, hours)
        else -> stringResource(R.string.duration_minutes, minutes)
    }
}

@Composable
fun screenTimeTargetText(minutes: Int): String {
    val hours = minutes / 60
    val remaining = minutes % 60
    return when {
        hours > 0 && remaining > 0 ->
            stringResource(R.string.duration_hours_minutes, hours, remaining)
        hours > 0 -> stringResource(R.string.duration_hours, hours)
        else -> stringResource(R.string.duration_minutes, remaining)
    }
}

@Composable
fun reelTargetText(swipes: Int): String =
    pluralStringResource(R.plurals.reel_swipes, swipes, swipes)

@Composable
fun greetingText(hour: Int): String = stringResource(greetingResId(hour))

fun greetingResId(hour: Int): Int = when (hour.coerceIn(0, 23)) {
    in 5..11 -> R.string.greeting_morning
    in 12..16 -> R.string.greeting_afternoon
    in 17..22 -> R.string.greeting_evening
    else -> R.string.greeting_night
}

fun Context.durationText(milliseconds: Long, alwaysShowHours: Boolean = false): String {
    val totalMinutes = milliseconds / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0 || alwaysShowHours) {
        getString(R.string.duration_hours_minutes, hours, minutes)
    } else {
        getString(R.string.duration_minutes, minutes)
    }
}

fun Context.usageDurationText(milliseconds: Long): String =
    if (milliseconds in 1 until 60_000L) {
        getString(R.string.duration_under_minute)
    } else {
        durationText(milliseconds)
    }

fun Context.goalDurationText(milliseconds: Long): String {
    if (milliseconds in 1 until 60_000L) return getString(R.string.duration_under_minute)
    val totalMinutes = milliseconds / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 ->
            getString(R.string.duration_hours_minutes, hours, minutes)
        hours > 0 -> getString(R.string.duration_hours, hours)
        else -> getString(R.string.duration_minutes, minutes)
    }
}

fun Context.screenTimeTargetText(minutes: Int): String {
    val hours = minutes / 60
    val remaining = minutes % 60
    return when {
        hours > 0 && remaining > 0 ->
            getString(R.string.duration_hours_minutes, hours, remaining)
        hours > 0 -> getString(R.string.duration_hours, hours)
        else -> getString(R.string.duration_minutes, remaining)
    }
}

fun Context.reelTargetText(swipes: Int): String =
    resources.getQuantityString(R.plurals.reel_swipes, swipes, swipes)

@Composable
fun categoryDisplayName(category: String): String =
    categoryResId(category)?.let { stringResource(it) } ?: category

fun Context.categoryDisplayName(category: String): String =
    categoryResId(category)?.let { getString(it) } ?: category

private fun categoryResId(category: String): Int? = when (category.lowercase()) {
    "all" -> R.string.category_all
    "social" -> R.string.category_social
    "video" -> R.string.category_video
    "music" -> R.string.category_music
    "games" -> R.string.category_games
    "work" -> R.string.category_work
    "other" -> R.string.category_other
    else -> null
}
