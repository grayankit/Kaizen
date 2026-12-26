package me.ankitgrai.kaizen.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingTest {
    @Test
    fun greetingMatchesTimeOfDay() {
        assertEquals("Good Night", greetingForHour(0))
        assertEquals("Good Night", greetingForHour(1))
        assertEquals("Good Night", greetingForHour(4))
        assertEquals("Good Morning", greetingForHour(5))
        assertEquals("Good Morning", greetingForHour(11))
        assertEquals("Good Afternoon", greetingForHour(12))
        assertEquals("Good Afternoon", greetingForHour(16))
        assertEquals("Good Evening", greetingForHour(17))
        assertEquals("Good Evening", greetingForHour(22))
        assertEquals("Good Night", greetingForHour(23))
        assertEquals("Good Night", greetingForHour(-1))
        assertEquals("Good Night", greetingForHour(25))
    }
}
