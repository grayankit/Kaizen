package me.ankitgrai.kaizen.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import me.ankitgrai.kaizen.data.backup.BackupFile
import me.ankitgrai.kaizen.data.backup.BackupSummary

internal sealed interface BackupDialogState {
    data class ExportSuccess(val summary: BackupSummary) : BackupDialogState

    data class ImportConfirm(val backup: BackupFile) : BackupDialogState

    data class ImportSuccess(val summary: BackupSummary) : BackupDialogState

    data class Error(val title: String, val message: String) : BackupDialogState
}

@Composable
internal fun BackupDialog(
    state: BackupDialogState,
    onDismiss: () -> Unit,
    onConfirmImport: () -> Unit,
) {
    when (state) {
        is BackupDialogState.Error -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(state.title) },
            text = { Text(state.message) },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("OK")
                }
            },
        )
        is BackupDialogState.ExportSuccess -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Backup exported") },
            text = {
                Text(
                    "Saved ${summaryLine(state.summary)} to the selected file, along with app settings."
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("Done")
                }
            },
        )
        is BackupDialogState.ImportConfirm -> {
            val backupDate = formatBackupDate(state.backup.exportedAt)
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Import backup?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            if (backupDate != null) {
                                "Backup from $backupDate contains ${summaryLine(state.backup.summary)}, along with app settings."
                            } else {
                                "This backup contains ${summaryLine(state.backup.summary)}, along with app settings."
                            }
                        )
                        Text(
                            "Importing replaces all local usage history, reel counts, categories, and app settings on this device. System permissions and the accessibility service aren't changed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirmImport) {
                        Text("Replace data")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                },
            )
        }
        is BackupDialogState.ImportSuccess -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Backup imported") },
            text = {
                Text(
                    "Restored ${summaryLine(state.summary)} and app settings to this device."
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("Done")
                }
            },
        )
    }
}

private fun summaryLine(summary: BackupSummary): String {
    val days = if (summary.trackedDays == 1) {
        "1 tracked day"
    } else {
        "${summary.trackedDays} tracked days"
    }
    val reels = if (summary.reelSwipes == 1L) {
        "1 reel swipe"
    } else {
        "${summary.reelSwipes} reel swipes"
    }
    val categories = if (summary.customCategories == 1) {
        "1 custom category"
    } else {
        "${summary.customCategories} custom categories"
    }
    return "$days, $reels, and $categories"
}

private fun formatBackupDate(millis: Long): String? {
    if (millis <= 0L) return null
    return runCatching {
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
    }.getOrNull()
}
