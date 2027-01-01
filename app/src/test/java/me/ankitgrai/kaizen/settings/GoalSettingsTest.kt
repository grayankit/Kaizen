package me.ankitgrai.kaizen.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalSettingsTest {
    @Test
    fun categoryGoalsRoundTripThroughJson() {
        val goals = mapOf("Social" to 60, "Study" to 120)
        val encoded = GoalSettings.encodeCategoryGoals(goals)

        assertEquals(goals, GoalSettings.decodeCategoryGoals(encoded))
    }

    @Test
    fun categoryGoalsDecoderDropsInvalidEntries() {
        val raw = """{"Social":60,"TooSmall":10,"NotNumber":"x","":30,"Ok":120}"""
        assertEquals(
            mapOf("Social" to 60, "Ok" to 120),
            GoalSettings.decodeCategoryGoals(raw),
        )
        assertTrue(GoalSettings.decodeCategoryGoals("not json").isEmpty())
        assertTrue(GoalSettings.decodeCategoryGoals(null).isEmpty())
    }

    @Test
    fun appGoalsRoundTripThroughJson() {
        val goals = mapOf("com.instagram.android" to 30, "com.google.android.youtube" to 90)
        val encoded = GoalSettings.encodeAppGoals(goals)

        assertEquals(goals, GoalSettings.decodeAppGoals(encoded))
    }

    @Test
    fun appGoalsDecoderDropsInvalidEntries() {
        val raw = """{"com.instagram.android":60,"com.small":10,"com.text":"x","":30}"""
        assertEquals(
            mapOf("com.instagram.android" to 60),
            GoalSettings.decodeAppGoals(raw),
        )
        assertTrue(GoalSettings.decodeAppGoals("not json").isEmpty())
        assertTrue(GoalSettings.decodeAppGoals(null).isEmpty())
    }

    @Test
    fun goalAndReelTargetsSnapToStepsAndStayInRange() {
        assertEquals(30, snapGoalMinutes(10))
        assertEquals(90, snapGoalMinutes(80))
        assertEquals(720, snapGoalMinutes(1000))
        assertEquals(25, snapReelTargetSwipes(10))
        assertEquals(150, snapReelTargetSwipes(140))
        assertEquals(1000, snapReelTargetSwipes(9999))
    }
}
