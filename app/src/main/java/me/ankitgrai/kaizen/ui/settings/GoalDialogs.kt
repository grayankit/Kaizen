package me.ankitgrai.kaizen.ui.settings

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.domain.formatGoalDuration
import me.ankitgrai.kaizen.settings.GoalSettings
import me.ankitgrai.kaizen.settings.formatScreenTimeTarget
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$category goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Today: ${formatGoalDuration(usedMillis)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatScreenTimeTarget(minutes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = snapGoalMinutes(it) },
                    valueRange = GoalSettings.MIN_GOAL_MINUTES.toFloat()..
                        GoalSettings.MAX_GOAL_MINUTES.toFloat(),
                    modifier = Modifier.semantics {
                        contentDescription = "$category daily goal"
                    },
                )
                Text(
                    text = "Quiet reminder when reached today.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (currentGoalMinutes != null) {
                    TextButton(
                        onClick = onRemove,
                        modifier = Modifier.align(Alignment.Start),
                    ) {
                        Text("Remove goal")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(minutes) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
