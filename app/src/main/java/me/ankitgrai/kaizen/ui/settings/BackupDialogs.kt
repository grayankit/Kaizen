package me.ankitgrai.kaizen.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.data.backup.BackupFile
import me.ankitgrai.kaizen.data.backup.BackupSummary
import me.ankitgrai.kaizen.data.export.CsvExportSummary

internal sealed interface BackupDialogState {
    data class ExportSuccess(val summary: BackupSummary) : BackupDialogState

    data class CsvExportSuccess(val summary: CsvExportSummary) : BackupDialogState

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
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
        is BackupDialogState.ExportSuccess -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.backup_export_success_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.backup_export_success_text,
                        summaryLine(state.summary),
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_done))
                }
            },
        )
        is BackupDialogState.CsvExportSuccess -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.backup_csv_success_title)) },
            text = {
                val days = pluralStringResource(
                    R.plurals.backup_tracked_days,
                    state.summary.trackedDays,
                    state.summary.trackedDays,
                )
                Text(
                    stringResource(
                        R.string.backup_csv_success_text,
                        state.summary.tableCount,
                        days,
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_done))
                }
            },
        )
        is BackupDialogState.ImportConfirm -> {
            val backupDate = formatBackupDate(state.backup.exportedAt)
            val summary = summaryLine(state.backup.summary)
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.backup_import_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            if (backupDate != null) {
                                stringResource(R.string.backup_import_confirm_dated, backupDate, summary)
                            } else {
                                stringResource(R.string.backup_import_confirm, summary)
                            }
                        )
                        Text(
                            stringResource(R.string.backup_import_warning),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirmImport) {
                        Text(stringResource(R.string.action_replace_data))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
        is BackupDialogState.ImportSuccess -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.backup_import_success_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.backup_import_success_text,
                        summaryLine(state.summary),
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_done))
                }
            },
        )
    }
}

@Composable
private fun summaryLine(summary: BackupSummary): String {
    val days = pluralStringResource(
        R.plurals.backup_tracked_days,
        summary.trackedDays,
        summary.trackedDays,
    )
    val reels = pluralStringResource(
        R.plurals.backup_reel_swipes,
        summary.reelSwipes.toInt(),
        summary.reelSwipes.toInt(),
    )
    val categories = pluralStringResource(
        R.plurals.backup_custom_categories,
        summary.customCategories,
        summary.customCategories,
    )
    return stringResource(R.string.backup_summary_line, days, reels, categories)
}

private fun formatBackupDate(millis: Long): String? {
    if (millis <= 0L) return null
    return runCatching {
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
    }.getOrNull()
}
