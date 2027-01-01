package me.ankitgrai.kaizen.ui.screens

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.ui.durationText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.domain.WeeklyCheckIn
import me.ankitgrai.kaizen.domain.WeeklyCheckInValues
import me.ankitgrai.kaizen.ui.design.CenteredProgress
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.viewmodel.WeeklyCheckInUiState

@Composable
internal fun HistoryWeeklyCheckInCard(
    state: WeeklyCheckInUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = state.summary
    if (summary == null && !state.isLoading && state.error == null) return
    val stacked = LocalDensity.current.fontScale >= 1.3f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chartSurfaceColor())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.weekly_checkin_title),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        when {
            state.error != null -> {
                Text(
                    text = state.error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            summary == null -> CenteredProgress(height = 80.dp)
            stacked -> StackedCheckIn(summary)
            else -> TableCheckIn(summary)
        }
    }
}

@Composable
private fun TableCheckIn(summary: WeeklyCheckIn) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Spacer(modifier = Modifier.weight(1.25f))
            WeekHeader(stringResource(R.string.weekly_this_week_so_far), Modifier.weight(1f))
            WeekHeader(stringResource(R.string.weekly_last_week), Modifier.weight(1f))
        }
        CheckInTableRow(
            label = stringResource(R.string.weekly_avg_screen_time),
            thisWeek = summary.thisWeek.screenTimeText(),
            lastWeek = summary.lastWeek.screenTimeText(),
        )
        CheckInTableRow(
            label = stringResource(R.string.weekly_avg_pickups),
            thisWeek = summary.thisWeek.pickupsText(),
            lastWeek = summary.lastWeek.pickupsText(),
        )
        CheckInTableRow(
            label = stringResource(R.string.weekly_reel_swipes),
            thisWeek = summary.thisWeek.reelSwipes.toString(),
            lastWeek = summary.lastWeek.reelSwipes.toString(),
        )
        CheckInTableRow(
            label = stringResource(R.string.weekly_most_used_app),
            thisWeek = summary.thisWeek.appText(),
            lastWeek = summary.lastWeek.appText(),
        )
    }
}

@Composable
private fun WeekHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.End,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun CheckInTableRow(
    label: String,
    thisWeek: String,
    lastWeek: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1.25f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        CheckInValue(
            text = thisWeek,
            emphasized = true,
            modifier = Modifier.weight(1f),
        )
        CheckInValue(
            text = lastWeek,
            emphasized = false,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CheckInValue(
    text: String,
    emphasized: Boolean,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = if (emphasized) {
            MaterialTheme.typography.titleSmall
        } else {
            MaterialTheme.typography.bodyMedium
        },
        color = if (emphasized) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
        textAlign = TextAlign.End,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun StackedCheckIn(summary: WeeklyCheckIn) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StackedRow(
            label = stringResource(R.string.weekly_avg_screen_time),
            thisWeek = summary.thisWeek.screenTimeText(),
            lastWeek = summary.lastWeek.screenTimeText(),
        )
        StackedRow(
            label = stringResource(R.string.weekly_avg_pickups),
            thisWeek = summary.thisWeek.pickupsText(),
            lastWeek = summary.lastWeek.pickupsText(),
        )
        StackedRow(
            label = stringResource(R.string.weekly_reel_swipes),
            thisWeek = summary.thisWeek.reelSwipes.toString(),
            lastWeek = summary.lastWeek.reelSwipes.toString(),
        )
        StackedRow(
            label = stringResource(R.string.weekly_most_used_app),
            thisWeek = summary.thisWeek.appText(),
            lastWeek = summary.lastWeek.appText(),
        )
    }
}

@Composable
private fun StackedRow(label: String, thisWeek: String, lastWeek: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            StackedValue(
                stringResource(R.string.weekly_this_week),
                thisWeek,
                emphasized = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            StackedValue(
                stringResource(R.string.weekly_last_week),
                lastWeek,
                emphasized = false,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StackedValue(
    label: String,
    value: String,
    emphasized: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = value,
            style = if (emphasized) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = if (emphasized) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WeeklyCheckInValues.screenTimeText(): String {
    return averageScreenTimeMillis?.let { durationText(it) } ?: "—"
}

private fun WeeklyCheckInValues.pickupsText(): String {
    return averagePickups?.toString() ?: "—"
}

private fun WeeklyCheckInValues.appText(): String {
    return mostUsedApp ?: "—"
}
