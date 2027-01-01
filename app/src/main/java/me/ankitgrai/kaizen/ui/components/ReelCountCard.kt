package me.ankitgrai.kaizen.ui.components

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ankitgrai.kaizen.data.reel.AppReelCount
import me.ankitgrai.kaizen.ui.mapping.appFallbackColor
import me.ankitgrai.kaizen.ui.theme.MotionTokens
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor

@Composable
fun ReelCountCard(
    apps: List<AppReelCount>,
    countingEnabled: Boolean,
    onSeeHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onSetupReels: () -> Unit = onSeeHistory,
) {
    val total = apps.sumOf { it.count }
    val animatedCount by animateIntAsState(
        targetValue = total,
        animationSpec = tween(
            durationMillis = MotionTokens.CountMs,
            easing = FastOutSlowInEasing,
        ),
        label = "reelCount",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.PlayCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.reels_today),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            AnimatedContent(
                targetState = countingEnabled,
                transitionSpec = {
                    fadeIn(tween(MotionTokens.StandardMs, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing))
                },
                label = "reelCountingState",
            ) { enabled ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!enabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.counting_off),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.needs_accessibility_service),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onSetupReels) {
                            Text(stringResource(R.string.set_up_counting))
                        }
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "$animatedCount",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = (-1).sp,
                        )

                        if (apps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            ReelAppCountList(apps = apps)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                        ) {
                            TextButton(onClick = onSeeHistory) {
                                Text(stringResource(R.string.see_history))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReelAppCountList(
    apps: List<AppReelCount>,
    modifier: Modifier = Modifier,
) {
    val sharedLabels = remember(apps) {
        apps.groupingBy { it.label }.eachCount().filterValues { it > 1 }.keys
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        apps.forEach { app ->
            key(app.packageName) {
                ReelAppCountRow(
                    app = app,
                    showPackage = app.label in sharedLabels,
                )
            }
        }
    }
}

@Composable
private fun ReelAppCountRow(
    app: AppReelCount,
    showPackage: Boolean,
) {
    val animatedCount by animateIntAsState(
        targetValue = app.count,
        animationSpec = tween(
            durationMillis = MotionTokens.CountMs,
            easing = FastOutSlowInEasing,
        ),
        label = "reelCount-${app.packageName}",
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            packageName = app.packageName,
            initials = app.label.firstOrNull()?.uppercase() ?: "?",
            color = appFallbackColor(app.packageName),
            size = 36.dp,
            backgroundColor = chartSurfaceColor(),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showPackage) {
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = animatedCount.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
