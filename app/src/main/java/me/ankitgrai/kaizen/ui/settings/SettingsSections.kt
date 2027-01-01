package me.ankitgrai.kaizen.ui.settings

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.ui.durationText
import me.ankitgrai.kaizen.ui.screenTimeTargetText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.settings.snapTargetMinutes
import me.ankitgrai.kaizen.ui.components.roundedClickable
import me.ankitgrai.kaizen.ui.design.SelectableChip
import me.ankitgrai.kaizen.ui.design.SettingsActionRow
import me.ankitgrai.kaizen.ui.theme.AppThemeId
import me.ankitgrai.kaizen.ui.theme.ThemeMode
import me.ankitgrai.kaizen.widget.WidgetSettings
import me.ankitgrai.kaizen.widget.widgetCornerRadius

@Composable
internal fun ScreenTimeTargetRow(
    minutes: Int,
    onClick: () -> Unit,
) {
    SettingsActionRow(
        title = stringResource(R.string.settings_daily_target),
        subtitle = stringResource(R.string.settings_todays_goal),
        action = screenTimeTargetText(minutes),
        onClick = onClick,
    )
}

@Composable
internal fun WidgetOpacityRow(
    percent: Int,
    onPercentChange: (Int) -> Unit,
    todayUsageMillis: Long = 0L,
    targetMinutes: Int = ScreenTimeSettings.DEFAULT_TARGET_MINUTES,
    countingEnabled: Boolean = true,
    reelsToday: Int = 0,
) {
    val scheme = MaterialTheme.colorScheme
    val percentText = stringResource(R.string.percent_value, percent)
    val opacitySliderDescription = stringResource(R.string.settings_widget_opacity_slider_desc)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_widget_background_opacity),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.settings_widget_background_opacity_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            Text(
                text = percentText,
                modifier = Modifier.padding(start = 12.dp),
                color = scheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Slider(
            value = percent.toFloat(),
            onValueChange = { raw ->
                val next = raw.roundToInt().coerceIn(
                    WidgetSettings.MIN_OPACITY_PERCENT,
                    WidgetSettings.MAX_OPACITY_PERCENT,
                )
                if (next != percent) onPercentChange(next)
            },
            valueRange = WidgetSettings.MIN_OPACITY_PERCENT.toFloat()..
                WidgetSettings.MAX_OPACITY_PERCENT.toFloat(),
            modifier = Modifier.semantics {
                contentDescription = opacitySliderDescription
            },
        )
        Text(
            text = stringResource(R.string.settings_widget_preview),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
        WidgetOpacityPreview(
            percent = percent,
            todayUsageMillis = todayUsageMillis,
            targetMinutes = targetMinutes,
            countingEnabled = countingEnabled,
            reelsToday = reelsToday,
        )
    }
}

@Composable
private fun WidgetOpacityPreview(
    percent: Int,
    todayUsageMillis: Long,
    targetMinutes: Int,
    countingEnabled: Boolean,
    reelsToday: Int,
) {
    val scheme = MaterialTheme.colorScheme
    val background = scheme.background
    val content = scheme.onSurface
    val muted = content
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        scheme.primaryContainer,
                        scheme.secondaryContainer,
                        scheme.tertiaryContainer,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetPreviewTile(
                value = durationText(todayUsageMillis),
                label = stringResource(
                    R.string.widget_of_target,
                    screenTimeTargetText(targetMinutes),
                ),
                percent = percent,
                background = background,
                content = content,
                muted = muted,
                modifier = Modifier.weight(1f),
            )
            WidgetPreviewTile(
                value = reelsToday.toString(),
                label = if (countingEnabled) {
                    stringResource(R.string.reels_today)
                } else {
                    stringResource(R.string.counting_off)
                },
                percent = percent,
                background = background,
                content = content,
                muted = muted,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WidgetPreviewTile(
    value: String,
    label: String,
    percent: Int,
    background: Color,
    content: Color,
    muted: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(widgetCornerRadius))
            .background(background.copy(alpha = percent / 100f))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            color = content,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
        )
        Text(
            text = label,
            color = muted,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
        )
    }
}

@Composable
internal fun ThemeModeRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.entries.forEach { mode ->
            SelectableChip(
                label = stringResource(mode.labelRes),
                selected = selected == mode,
                onClick = { onSelect(mode) },
                selectedContainer = scheme.primary,
                unselectedContainer = scheme.surfaceVariant,
                selectedContent = scheme.onPrimary,
                unselectedContent = scheme.onSurfaceVariant,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
internal fun ThemeOptionRow(
    theme: AppThemeId,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val preview = theme.previewColor()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .roundedClickable(RoundedCornerShape(16.dp), onClick = onClick)
            .background(if (selected) scheme.primaryContainer else scheme.surfaceVariant)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(preview)
                .border(1.dp, scheme.outline, CircleShape),
        )
        Text(
            text = theme.label,
            color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
internal fun ScreenTimeTargetDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var minutes by remember(initialMinutes) { mutableIntStateOf(initialMinutes) }
    val sliderDescription = stringResource(R.string.settings_daily_target)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_daily_target)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = screenTimeTargetText(minutes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = snapTargetMinutes(it) },
                    valueRange = ScreenTimeSettings.MIN_TARGET_MINUTES.toFloat()..
                        ScreenTimeSettings.MAX_TARGET_MINUTES.toFloat(),
                    modifier = Modifier.semantics {
                        contentDescription = sliderDescription
                    },
                )
                Text(
                    text = stringResource(
                        R.string.settings_target_range,
                        screenTimeTargetText(ScreenTimeSettings.MIN_TARGET_MINUTES),
                        screenTimeTargetText(ScreenTimeSettings.MAX_TARGET_MINUTES),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(minutes) }) {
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
private fun AppThemeId.previewColor() = when (this) {
    AppThemeId.Material -> MaterialTheme.colorScheme.primary
    else -> colorScheme(dark = true).primary
}
