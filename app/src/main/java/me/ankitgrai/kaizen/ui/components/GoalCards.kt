package me.ankitgrai.kaizen.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.domain.formatGoalDuration
import me.ankitgrai.kaizen.domain.formatPickupTime
import me.ankitgrai.kaizen.ui.theme.CHART_MIN_NON_TEXT_CONTRAST
import me.ankitgrai.kaizen.ui.theme.CHART_SELECTED_CONTRAST
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.ui.theme.chartUsageTrackColor
import me.ankitgrai.kaizen.ui.theme.ensureContrast

@Composable
fun PickupMetricsCard(
    unlocks: Int?,
    firstPickupMinute: Int?,
    averageUnlocks7d: Int?,
    averageDays: Int? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val locale = LocalLocale.current.platformLocale
    val stacked = LocalDensity.current.fontScale >= 1.15f
    val firstPickup = formatPickupTime(firstPickupMinute, locale)
    val averageLabel = averageDays?.let { if (it >= 7) "7-DAY AVG" else "$it-DAY AVG" } ?: "AVG"
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Pickups",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PickupMetricRow("TODAY", unlocks?.toString() ?: "—")
                    PickupMetricRow("FIRST PICKUP", firstPickup)
                    PickupMetricRow(averageLabel, averageUnlocks7d?.toString() ?: "—")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PickupMetric(
                        label = "TODAY",
                        value = unlocks?.toString() ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    PickupDivider()
                    PickupMetric(
                        label = "FIRST PICKUP",
                        value = firstPickup,
                        modifier = Modifier.weight(1f),
                    )
                    PickupDivider()
                    PickupMetric(
                        label = averageLabel,
                        value = averageUnlocks7d?.toString() ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PickupMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PickupMetricRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PickupDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .width(1.dp)
            .height(34.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    )
}

@Composable
fun CategoryGoalsCard(
    goals: Map<String, Int>,
    categoryUsage: Map<String, Long>,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
) {
    if (goals.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val card = chartSurfaceColor()
    val track = chartUsageTrackColor(scheme)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = card),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Category goals",
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (onEdit != null) {
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Edit")
                    }
                }
            }
            goals.toSortedMap().forEach { (category, goalMinutes) ->
                val goalMillis = goalMinutes * 60_000L
                val usedMillis = categoryUsage[category] ?: 0L
                val fraction = if (goalMillis > 0L) {
                    (usedMillis.toFloat() / goalMillis).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val over = goalMillis > 0L && usedMillis >= goalMillis
                val statusColor = ensureContrast(
                    if (over) scheme.tertiary else scheme.primary,
                    card,
                    CHART_SELECTED_CONTRAST,
                )
                val fill = ensureContrast(
                    if (over) scheme.tertiary else scheme.primary,
                    card,
                    CHART_MIN_NON_TEXT_CONTRAST,
                )
                val usedText = formatGoalDuration(usedMillis)
                val goalText = formatGoalDuration(goalMillis)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (over) {
                                Text(
                                    text = "Goal reached",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$usedText of $goalText",
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(track)
                            .clearAndSetSemantics {
                                contentDescription = if (over) {
                                    "$category goal reached: $usedText of $goalText today"
                                } else {
                                    "$category: $usedText of $goalText today"
                                }
                                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(RoundedCornerShape(50))
                                .background(fill),
                        )
                    }
                }
            }
        }
    }
}
