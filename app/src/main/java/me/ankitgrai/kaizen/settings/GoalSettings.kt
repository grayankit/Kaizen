package me.ankitgrai.kaizen.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.edit
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlin.math.roundToInt

/**
 * Pure settings snapshot used by the local goal alert worker and backup files.
 * Alerts are opt-in and never leave the device.
 */
data class GoalAlertSettings(
    val alertsEnabled: Boolean = false,
    val screenTimeAlert: Boolean = true,
    val categoryAlert: Boolean = true,
    val reelAlert: Boolean = true,
    val reelTargetSwipes: Int = GoalSettings.DEFAULT_REEL_TARGET,
)

class GoalSettings(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var categoryGoals by mutableStateOf(readCategoryGoals(appContext))
        private set

    var appGoals by mutableStateOf(readAppGoals(appContext))
        private set

    var alertsEnabled by mutableStateOf(prefs.getBoolean(KEY_ALERTS_ENABLED, false))
        private set

    var screenTimeAlert by mutableStateOf(prefs.getBoolean(KEY_SCREEN_TIME_ALERT, true))
        private set

    var categoryAlert by mutableStateOf(prefs.getBoolean(KEY_CATEGORY_ALERT, true))
        private set

    var reelAlert by mutableStateOf(prefs.getBoolean(KEY_REEL_ALERT, true))
        private set

    var reelTargetSwipes by mutableIntStateOf(
        snapReelTargetSwipes(prefs.getInt(KEY_REEL_TARGET, DEFAULT_REEL_TARGET))
    )
        private set

    fun syncFromStore() {
        categoryGoals = readCategoryGoals(appContext)
        appGoals = readAppGoals(appContext)
        alertsEnabled = readAlertsEnabled(appContext)
        screenTimeAlert = readScreenTimeAlert(appContext)
        categoryAlert = readCategoryAlert(appContext)
        reelAlert = readReelAlert(appContext)
        reelTargetSwipes = readReelTarget(appContext)
    }

    fun setCategoryGoal(category: String, minutes: Int) {
        val snapped = snapGoalMinutes(minutes)
        categoryGoals = categoryGoals + (category to snapped)
        persistCategoryGoals(categoryGoals)
    }

    fun removeCategoryGoal(category: String) {
        if (category !in categoryGoals) return
        categoryGoals = categoryGoals - category
        persistCategoryGoals(categoryGoals)
    }

    fun setAppGoal(packageName: String, minutes: Int) {
        if (packageName.isBlank()) return
        val snapped = snapGoalMinutes(minutes)
        appGoals = appGoals + (packageName to snapped)
        persistAppGoals(appGoals)
    }

    fun removeAppGoal(packageName: String) {
        if (packageName !in appGoals) return
        appGoals = appGoals - packageName
        persistAppGoals(appGoals)
    }

    fun selectAlertsEnabled(enabled: Boolean) {
        alertsEnabled = enabled
        prefs.edit { putBoolean(KEY_ALERTS_ENABLED, enabled) }
    }

    fun selectScreenTimeAlert(enabled: Boolean) {
        screenTimeAlert = enabled
        prefs.edit { putBoolean(KEY_SCREEN_TIME_ALERT, enabled) }
    }

    fun selectCategoryAlert(enabled: Boolean) {
        categoryAlert = enabled
        prefs.edit { putBoolean(KEY_CATEGORY_ALERT, enabled) }
    }

    fun selectReelAlert(enabled: Boolean) {
        reelAlert = enabled
        prefs.edit { putBoolean(KEY_REEL_ALERT, enabled) }
    }

    fun selectReelTargetSwipes(swipes: Int) {
        val snapped = snapReelTargetSwipes(swipes)
        reelTargetSwipes = snapped
        prefs.edit { putInt(KEY_REEL_TARGET, snapped) }
    }

    private fun persistCategoryGoals(goals: Map<String, Int>) {
        prefs.edit { putString(KEY_CATEGORY_GOALS, encodeCategoryGoals(goals)) }
    }

    private fun persistAppGoals(goals: Map<String, Int>) {
        prefs.edit { putString(KEY_APP_GOALS, encodeAppGoals(goals)) }
    }

    companion object {
        const val MIN_GOAL_MINUTES = 30
        const val MAX_GOAL_MINUTES = 12 * 60
        const val GOAL_STEP_MINUTES = 30
        const val DEFAULT_CATEGORY_GOAL_MINUTES = 60
        const val DEFAULT_APP_GOAL_MINUTES = 60

        const val MIN_REEL_TARGET = 25
        const val MAX_REEL_TARGET = 1000
        const val REEL_TARGET_STEP = 25
        const val DEFAULT_REEL_TARGET = 150

        private const val PREFS_NAME = "kaizen_goals"
        private const val KEY_CATEGORY_GOALS = "category_goals"
        private const val KEY_APP_GOALS = "app_goals"
        private const val KEY_ALERTS_ENABLED = "alerts_enabled"
        private const val KEY_SCREEN_TIME_ALERT = "alert_screen_time"
        private const val KEY_CATEGORY_ALERT = "alert_categories"
        private const val KEY_REEL_ALERT = "alert_reels"
        private const val KEY_REEL_TARGET = "reel_target_swipes"

        fun readCategoryGoals(context: Context): Map<String, Int> {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CATEGORY_GOALS, null)
            return decodeCategoryGoals(raw)
        }

        fun readAppGoals(context: Context): Map<String, Int> {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_APP_GOALS, null)
            return decodeAppGoals(raw)
        }

        fun readAlerts(context: Context): GoalAlertSettings = GoalAlertSettings(
            alertsEnabled = readAlertsEnabled(context),
            screenTimeAlert = readScreenTimeAlert(context),
            categoryAlert = readCategoryAlert(context),
            reelAlert = readReelAlert(context),
            reelTargetSwipes = readReelTarget(context),
        )

        private fun prefs(context: Context) = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        private fun readAlertsEnabled(context: Context): Boolean =
            prefs(context).getBoolean(KEY_ALERTS_ENABLED, false)

        private fun readScreenTimeAlert(context: Context): Boolean =
            prefs(context).getBoolean(KEY_SCREEN_TIME_ALERT, true)

        private fun readCategoryAlert(context: Context): Boolean =
            prefs(context).getBoolean(KEY_CATEGORY_ALERT, true)

        private fun readReelAlert(context: Context): Boolean =
            prefs(context).getBoolean(KEY_REEL_ALERT, true)

        private fun readReelTarget(context: Context): Int =
            snapReelTargetSwipes(prefs(context).getInt(KEY_REEL_TARGET, DEFAULT_REEL_TARGET))

        internal fun writeStoredSettings(
            context: Context,
            categoryGoals: Map<String, Int>,
            appGoals: Map<String, Int> = emptyMap(),
            alerts: GoalAlertSettings,
        ) {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit {
                putString(KEY_CATEGORY_GOALS, encodeCategoryGoals(categoryGoals))
                putString(KEY_APP_GOALS, encodeAppGoals(appGoals))
                putBoolean(KEY_ALERTS_ENABLED, alerts.alertsEnabled)
                putBoolean(KEY_SCREEN_TIME_ALERT, alerts.screenTimeAlert)
                putBoolean(KEY_CATEGORY_ALERT, alerts.categoryAlert)
                putBoolean(KEY_REEL_ALERT, alerts.reelAlert)
                putInt(KEY_REEL_TARGET, snapReelTargetSwipes(alerts.reelTargetSwipes))
            }
        }

        internal fun encodeCategoryGoals(goals: Map<String, Int>): String {
            val root = JsonObject()
            goals.toSortedMap().forEach { (category, minutes) ->
                root.addProperty(category, minutes)
            }
            return root.toString()
        }

        internal fun decodeCategoryGoals(raw: String?): Map<String, Int> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val root = JsonParser.parseString(raw).asJsonObject
                root.entrySet().mapNotNull { (category, value) ->
                    if (category.isBlank()) return@mapNotNull null
                    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) {
                        return@mapNotNull null
                    }
                    val minutes = value.asInt
                    if (minutes !in MIN_GOAL_MINUTES..MAX_GOAL_MINUTES) return@mapNotNull null
                    category to snapGoalMinutes(minutes)
                }.toMap()
            }.getOrDefault(emptyMap())
        }

        internal fun encodeAppGoals(goals: Map<String, Int>): String {
            val root = JsonObject()
            goals.toSortedMap().forEach { (packageName, minutes) ->
                root.addProperty(packageName, minutes)
            }
            return root.toString()
        }

        internal fun decodeAppGoals(raw: String?): Map<String, Int> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val root = JsonParser.parseString(raw).asJsonObject
                root.entrySet().mapNotNull { (packageName, value) ->
                    if (packageName.isBlank()) return@mapNotNull null
                    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) {
                        return@mapNotNull null
                    }
                    val minutes = value.asInt
                    if (minutes !in MIN_GOAL_MINUTES..MAX_GOAL_MINUTES) return@mapNotNull null
                    packageName to snapGoalMinutes(minutes)
                }.toMap()
            }.getOrDefault(emptyMap())
        }
    }
}

fun snapGoalMinutes(minutes: Int): Int = snapGoalMinutes(minutes.toFloat())

fun snapGoalMinutes(minutes: Float): Int {
    val snapped = (minutes / GoalSettings.GOAL_STEP_MINUTES).roundToInt() *
        GoalSettings.GOAL_STEP_MINUTES
    return snapped.coerceIn(
        GoalSettings.MIN_GOAL_MINUTES,
        GoalSettings.MAX_GOAL_MINUTES,
    )
}

fun snapReelTargetSwipes(swipes: Int): Int = snapReelTargetSwipes(swipes.toFloat())

fun snapReelTargetSwipes(swipes: Float): Int {
    val snapped = (swipes / GoalSettings.REEL_TARGET_STEP).roundToInt() *
        GoalSettings.REEL_TARGET_STEP
    return snapped.coerceIn(
        GoalSettings.MIN_REEL_TARGET,
        GoalSettings.MAX_REEL_TARGET,
    )
}

fun formatReelTarget(swipes: Int): String = "$swipes swipes"

val LocalGoalSettings = staticCompositionLocalOf<GoalSettings?> { null }
