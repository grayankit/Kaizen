package me.ankitgrai.kaizen.alerts

import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.settings.GoalAlertSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalAlertsTest {
    private val enabled = GoalAlertSettings(
        alertsEnabled = true,
        screenTimeAlert = true,
        categoryAlert = true,
        reelAlert = true,
        reelTargetSwipes = 150,
    )

    @Test
    fun disabledAlertsNeverTrigger() {
        val triggers = evaluateGoalAlerts(
            settings = enabled.copy(alertsEnabled = false),
            todayMillis = 10 * 60 * 60_000L,
            targetMillis = 6 * 60 * 60_000L,
            reelCount = 500,
            categoryUsage = mapOf("Social" to 5 * 60 * 60_000L),
            categoryGoals = mapOf("Social" to 60),
        )
        assertTrue(triggers.isEmpty())
    }

    @Test
    fun triggersOnlyThresholdsThatAreReached() {
        val triggers = evaluateGoalAlerts(
            settings = enabled,
            todayMillis = 6 * 60 * 60_000L,
            targetMillis = 6 * 60 * 60_000L,
            reelCount = 149,
            categoryUsage = mapOf("Social" to 60 * 60_000L),
            categoryGoals = mapOf("Social" to 60, "Study" to 30),
        )
        assertEquals(listOf("screen_time", "category:Social"), triggers.map { it.key })
        assertEquals(R.string.alert_screen_time_title, triggers.first().titleRes)
        assertEquals(R.string.alert_category_title, triggers.last().titleRes)
        assertEquals("Social", triggers.last().textArgs.first())
        assertEquals("Social", triggers.last().titleArgs.first())
    }

    @Test
    fun respectsPerAlertTogglesAndReelTarget() {
        val triggers = evaluateGoalAlerts(
            settings = enabled.copy(
                screenTimeAlert = false,
                categoryAlert = false,
                reelTargetSwipes = 150,
            ),
            todayMillis = 10 * 60 * 60_000L,
            targetMillis = 6 * 60 * 60_000L,
            reelCount = 150,
            categoryUsage = mapOf("Social" to 5 * 60 * 60_000L),
            categoryGoals = mapOf("Social" to 60),
        )
        assertEquals(listOf("reel_swipes"), triggers.map { it.key })
        assertEquals(R.string.alert_reel_title, triggers.single().titleRes)
        assertTrue(triggers.single().textArgs.contains(150))
        assertEquals(150, triggers.single().textQuantity)
    }

    @Test
    fun categoriesAreDeterministicAndIncludeCustomCategories() {
        val triggers = evaluateGoalAlerts(
            settings = enabled.copy(screenTimeAlert = false, reelAlert = false),
            todayMillis = 0L,
            targetMillis = 6 * 60 * 60_000L,
            reelCount = 0,
            categoryUsage = mapOf("Zeta" to 90 * 60_000L, "Social" to 90 * 60_000L),
            categoryGoals = mapOf("Zeta" to 60, "Social" to 60),
        )
        assertEquals(listOf("category:Social", "category:Zeta"), triggers.map { it.key })
    }
}
