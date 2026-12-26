package me.ankitgrai.kaizen.data.usage

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageRepositoryGuardTest {
    private val day = LocalDate.of(2026, 12, 23)

    @Test
    fun preservesStoredDayWhenObservedIsEmpty() {
        val preserved = preservedObservedDates(
            observed = mapOf(day to 0L),
            stored = mapOf(day.toString() to 26_041_459L),
        )
        assertEquals(setOf(day), preserved)
    }

    @Test
    fun preservesStoredDayWhenObservedIsAnImplausibleFullDay() {
        val preserved = preservedObservedDates(
            observed = mapOf(day to 86_400_000L),
            stored = mapOf(day.toString() to 26_041_459L),
        )
        assertEquals(setOf(day), preserved)
    }

    @Test
    fun skipsImplausibleFullDayWithoutStoredHistory() {
        val preserved = preservedObservedDates(
            observed = mapOf(day to 86_400_000L),
            stored = emptyMap(),
        )
        assertEquals(setOf(day), preserved)
    }

    @Test
    fun normalObservedDayReplacesStoredDay() {
        val preserved = preservedObservedDates(
            observed = mapOf(day to 30_000_000L),
            stored = mapOf(day.toString() to 26_041_459L),
        )
        assertEquals(emptySet<LocalDate>(), preserved)
    }
}
