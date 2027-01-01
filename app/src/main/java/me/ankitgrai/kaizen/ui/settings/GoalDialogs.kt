package me.ankitgrai.kaizen.ui.settings

import me.ankitgrai.kaizen.ui.goalDurationText
import me.ankitgrai.kaizen.ui.screenTimeTargetText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.settings.GoalSettings
import me.ankitgrai.kaizen.settings.snapGoalMinutes

@Composable
internal fun CategoryGoalDialog(
    category: String,
    currentGoalMinutes: Int?,
    usedMillis: Long,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var minutes by remember(category, currentGoalMinutes) {
        mutableIntStateOf(currentGoalMinutes ?: GoalSettings.DEFAULT_CATEGORY_GOAL_MINUTES)
    }
    val sliderDescription = stringResource(R.string.app_goal_slider_description, category)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_goal_dialog_title, category)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(
                        R.string.app_goal_today_usage,
                        goalDurationText(usedMillis),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = screenTimeTargetText(minutes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = snapGoalMinutes(it) },
                    valueRange = GoalSettings.MIN_GOAL_MINUTES.toFloat()..
                        GoalSettings.MAX_GOAL_MINUTES.toFloat(),
                    modifier = Modifier.semantics {
                        contentDescription = sliderDescription
                    },
                )
                Text(
                    text = stringResource(R.string.category_goal_reminder),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (currentGoalMinutes != null) {
                    TextButton(
                        onClick = onRemove,
                        modifier = Modifier.align(Alignment.Start),
                    ) {
                        Text(stringResource(R.string.app_goal_remove))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(minutes) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun AppGoalDialog(
    appName: String,
    currentGoalMinutes: Int?,
    usedMillis: Long,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var minutes by remember(appName, currentGoalMinutes) {
        mutableIntStateOf(currentGoalMinutes ?: GoalSettings.DEFAULT_APP_GOAL_MINUTES)
    }
    val sliderDescription = stringResource(R.string.app_goal_slider_description, appName)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_goal_dialog_title, appName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(
                        R.string.app_goal_today_usage,
                        goalDurationText(usedMillis),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = screenTimeTargetText(minutes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = snapGoalMinutes(it) },
                    valueRange = GoalSettings.MIN_GOAL_MINUTES.toFloat()..
                        GoalSettings.MAX_GOAL_MINUTES.toFloat(),
                    modifier = Modifier.semantics {
                        contentDescription = sliderDescription
                    },
                )
                Text(
                    text = stringResource(R.string.app_goal_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (currentGoalMinutes != null) {
                    TextButton(
                        onClick = onRemove,
                        modifier = Modifier.align(Alignment.Start),
                    ) {
                        Text(stringResource(R.string.app_goal_remove))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(minutes) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
