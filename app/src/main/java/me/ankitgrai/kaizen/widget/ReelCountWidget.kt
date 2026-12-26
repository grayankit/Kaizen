package me.ankitgrai.kaizen.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ankitgrai.kaizen.MainActivity
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.data.reel.ReelRepository
import me.ankitgrai.kaizen.data.reel.ReelSetup
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.ui.theme.ThemeSettingsStore

class ReelCountWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        WidgetSettings.ensureLoaded(context)
        ThemeSettingsStore.ensureLoaded(context)
        val snapshot = withContext(Dispatchers.IO) { loadSnapshot(context) }
        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val reelsToday = context.getString(R.string.widget_reels_today)
        val countingOff = context.getString(R.string.widget_counting_off)
        provideContent {
            val selection = ThemeSettingsStore.read(context)
            val theme = remember(selection, context.resources.configuration.uiMode) {
                widgetTheme(context, selection)
            }
            ReelCountWidgetContent(
                snapshot = snapshot,
                reelsToday = reelsToday,
                countingOff = countingOff,
                openApp = openApp,
                theme = theme,
            )
        }
    }
}

private data class ReelWidgetSnapshot(
    val count: Int,
    val counting: Boolean,
)

private suspend fun loadSnapshot(context: Context): ReelWidgetSnapshot {
    val enabled = ScreenTimeSettings.readReelApps(context)
    val count = ReelRepository(context).todayTotal(enabled)
    return ReelWidgetSnapshot(
        count = count,
        counting = ReelSetup.isEnabled(context),
    )
}

@Composable
private fun ReelCountWidgetContent(
    snapshot: ReelWidgetSnapshot,
    reelsToday: String,
    countingOff: String,
    openApp: Intent,
    theme: WidgetTheme,
) {
    val size = LocalSize.current
    val wide = size.width >= 220.dp && size.width > size.height
    val compact = !wide && (size.width < 150.dp || size.height < 150.dp)
    val padding = if (compact) 8.dp else 12.dp
    val countSize = when {
        compact -> 22.sp
        wide -> 32.sp
        else -> 28.sp
    }
    val labelSize = if (compact) 11.sp else 13.sp
    Box(modifier = GlanceModifier.widgetBackground(widgetOpacity(), theme)) {
        if (wide) {
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openApp))
                    .padding(padding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = snapshot.count.toString(),
                    style = widgetTitleStyle(fontSize = countSize, color = theme.content),
                )
                Spacer(modifier = GlanceModifier.width(10.dp))
                Text(
                    text = if (snapshot.counting) reelsToday else countingOff,
                    style = widgetLabelStyle(
                        color = theme.muted,
                        align = TextAlign.Start,
                        fontSize = labelSize,
                    ),
                )
            }
        } else {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openApp))
                    .padding(padding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = snapshot.count.toString(),
                    style = widgetTitleStyle(fontSize = countSize, color = theme.content),
                )
                Spacer(modifier = GlanceModifier.height(if (compact) 1.dp else 2.dp))
                Text(
                    text = if (snapshot.counting) reelsToday else countingOff,
                    style = widgetLabelStyle(
                        color = theme.muted,
                        align = TextAlign.Center,
                        fontSize = labelSize,
                    ),
                )
            }
        }
    }
}
