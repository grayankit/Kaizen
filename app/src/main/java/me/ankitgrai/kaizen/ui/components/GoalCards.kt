package me.ankitgrai.kaizen.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt
import me.ankitgrai.kaizen.domain.formatGoalDuration
import me.ankitgrai.kaizen.domain.formatPickupTime
import me.ankitgrai.kaizen.ui.theme.CHART_MIN_NON_TEXT_CONTRAST
import me.ankitgrai.kaizen.ui.theme.CHART_SELECTED_CONTRAST
import me.ankitgrai.kaizen.ui.theme.MotionTokens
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
    val locale = LocalLocale.current.platformLocale
    val scheme = MaterialTheme.colorScheme
    val firstPickup = formatPickupTime(firstPickupMinute, locale)
    val animatedUnlocks = rememberAnimatedCount(target = unlocks ?: 0)
    val animatedAverage = rememberAnimatedCount(target = averageUnlocks7d ?: 0)
    val averageLabel = averageDays?.let {
        if (it >= 7) "7-day average" else "$it-day average"
    } ?: "Average"
    val todayLine = pickupTodayLine(
        unlocks = unlocks,
        animatedUnlocks = animatedUnlocks,
        firstPickup = firstPickup.takeIf { firstPickupMinute != null },
        muted = scheme.onSurfaceVariant,
    )
    val averageText = averageUnlocks7d?.let {
        "$averageLabel: $animatedAverage per day"
    } ?: "$averageLabel: —"
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.TouchApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pickups",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = todayLine,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = averageText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun rememberAnimatedCount(target: Int): Int {
    var animateOnFirstFrame by rememberSaveable { mutableStateOf(true) }
    val count = remember {
        Animatable(if (animateOnFirstFrame) 0f else target.toFloat())
    }
    LaunchedEffect(target) {
        val motionScale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        if (motionScale <= 0f) {
            count.snapTo(target.toFloat())
        } else {
            count.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(
                    durationMillis = MotionTokens.CountMs,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
        animateOnFirstFrame = false
    }
    return count.value.roundToInt()
}

private fun pickupTodayLine(
    unlocks: Int?,
    animatedUnlocks: Int,
    firstPickup: String?,
    muted: Color,
) = buildAnnotatedString {
    when {
        unlocks == null -> append("No pickup data today")
        unlocks == 0 -> append("No pickups today")
        else -> {
            val shown = animatedUnlocks.coerceAtLeast(1)
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                append(shown.toString())
            }
            append(if (shown == 1) " pickup today" else " pickups today")
            if (firstPickup != null) {
                withStyle(SpanStyle(color = muted)) { append(" · first at ") }
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append(firstPickup)
                }
            }
        }
    }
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
