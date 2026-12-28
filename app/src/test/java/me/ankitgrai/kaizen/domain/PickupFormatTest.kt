package me.ankitgrai.kaizen.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PickupFormatTest {
    @Test
    fun formatsMinuteOfDayAndHandlesMissingPickup() {
        assertEquals("—", formatPickupTime(null, Locale.US))
        assertTrue(formatPickupTime(7 * 60 + 42, Locale.US).contains("7:42"))
        assertTrue(formatPickupTime(0, Locale.US).contains("12:00"))
    }
}
