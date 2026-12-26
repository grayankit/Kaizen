package me.ankitgrai.kaizen.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.delay

/**
 * Today's date as Compose state. Updates when the app resumes and when the
 * current day rolls over while the app stays open.
 */
@Composable
fun rememberToday(): LocalDate {
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        today = LocalDate.now()
    }
    LaunchedEffect(today) {
        while (true) {
            val now = LocalDateTime.now()
            val nextMidnight = today.plusDays(1).atStartOfDay()
            val waitMillis = Duration.between(now, nextMidnight).toMillis()
            if (waitMillis > 0L) {
                delay(waitMillis + 100L)
            } else {
                val next = LocalDate.now()
                if (next != today) {
                    today = next
                    break
                }
                delay(1_000L)
            }
        }
    }
    return today
}
