package me.ankitgrai.kaizen.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ankitgrai.kaizen.AppGraph
import me.ankitgrai.kaizen.MainActivity
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.ui.durationText
import me.ankitgrai.kaizen.ui.screenTimeTargetText
import me.ankitgrai.kaizen.ui.theme.ThemeSettingsStore

class ScreenTimeWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        WidgetSettings.ensureLoaded(context)
        ThemeSettingsStore.ensureLoaded(context)
        val snapshot = withContext(Dispatchers.IO) { loadSnapshot(context) }
        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val grantAccess = context.getString(R.string.widget_grant_access)
        val openAppLabel = context.getString(R.string.widget_open_app)
        val usageLabel = context.durationText(snapshot.totalMillis)
        val targetLabel = context.getString(
            R.string.widget_of_target,
            context.screenTimeTargetText((snapshot.targetMillis / 60_000L).toInt()),
        )
        provideContent {
            val selection = ThemeSettingsStore.read(context)
            val theme = remember(selection, context.resources.configuration.uiMode) {
                widgetTheme(context, selection)
            }
            val ring = if (snapshot.hasAccess) {
                remember(snapshot.progress, theme.accent) {
                    usageRingBitmap(snapshot.progress, theme.accent)
                }
            } else {
                null
            }
            ScreenTimeWidgetContent(
                snapshot = snapshot,
                ring = ring,
                grantAccess = grantAccess,
                openAppLabel = openAppLabel,
                usageLabel = usageLabel,
                targetLabel = targetLabel,
                openApp = openApp,
                theme = theme,
            )
        }
    }
}

private data class WidgetSnapshot(
    val hasAccess: Boolean,
    val totalMillis: Long,
    val targetMillis: Long
) {
    val progress: Float
        get() = (totalMillis.toFloat() / targetMillis.coerceAtLeast(1L)).coerceIn(0f, 1f)
}

private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
    val repository = AppGraph.usageRepository(context)
    val targetMillis = ScreenTimeSettings.readTargetMillis(context)
    if (!repository.hasUsageAccess()) {
        return WidgetSnapshot(
            hasAccess = false,
            totalMillis = 0L,
            targetMillis = targetMillis,
        )
    }
    return WidgetSnapshot(
        hasAccess = true,
        totalMillis = repository.todayDeviceUsageMillis(),
        targetMillis = targetMillis,
    )
}

@Composable
private fun ScreenTimeWidgetContent(
    snapshot: WidgetSnapshot,
    ring: Bitmap?,
    grantAccess: String,
    openAppLabel: String,
    usageLabel: String,
    targetLabel: String,
    openApp: Intent,
    theme: WidgetTheme,
) {
    val size = LocalSize.current
    val wide = size.width >= 220.dp && size.width > size.height
    val compact = !wide && (size.width < 150.dp || size.height < 150.dp)
    val padding = if (compact) 8.dp else 12.dp
    val ringSize = when {
        wide -> 72.dp
        compact -> 44.dp
        else -> 64.dp
    }
    val titleSize = when {
        compact -> 18.sp
        wide -> 24.sp
        else -> 22.sp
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
                if (ring != null) {
                    Image(
                        provider = ImageProvider(ring),
                        contentDescription = null,
                        modifier = GlanceModifier.size(ringSize),
                        contentScale = androidx.glance.layout.ContentScale.Fit,
                    )
                    Spacer(modifier = GlanceModifier.width(12.dp))
                }
                Column(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ScreenTimeWidgetText(
                        snapshot = snapshot,
                        grantAccess = grantAccess,
                        openAppLabel = openAppLabel,
                        usageLabel = usageLabel,
                        targetLabel = targetLabel,
                        theme = theme,
                        titleSize = titleSize,
                        labelSize = labelSize,
                    )
                }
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
                if (ring != null) {
                    Image(
                        provider = ImageProvider(ring),
                        contentDescription = null,
                        modifier = GlanceModifier.size(ringSize),
                        contentScale = androidx.glance.layout.ContentScale.Fit,
                    )
                    Spacer(modifier = GlanceModifier.height(6.dp))
                }
                ScreenTimeWidgetText(
                    snapshot = snapshot,
                    grantAccess = grantAccess,
                    openAppLabel = openAppLabel,
                    usageLabel = usageLabel,
                    targetLabel = targetLabel,
                    theme = theme,
                    titleSize = titleSize,
                    labelSize = labelSize,
                )
            }
        }
    }
}

@Composable
private fun ScreenTimeWidgetText(
    snapshot: WidgetSnapshot,
    grantAccess: String,
    openAppLabel: String,
    usageLabel: String,
    targetLabel: String,
    theme: WidgetTheme,
    titleSize: androidx.compose.ui.unit.TextUnit,
    labelSize: androidx.compose.ui.unit.TextUnit,
) {
    if (!snapshot.hasAccess) {
        Text(
            text = grantAccess,
            style = widgetTitleStyle(
                fontSize = titleSize,
                color = theme.content,
                align = TextAlign.Center,
            ),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = openAppLabel,
            style = widgetLabelStyle(
                color = theme.muted,
                align = TextAlign.Center,
                fontSize = labelSize,
            ),
        )
    } else {
        Text(
            text = usageLabel,
            style = widgetTitleStyle(fontSize = titleSize, color = theme.content),
        )
        Text(
            text = targetLabel,
            style = widgetLabelStyle(color = theme.muted, fontSize = labelSize),
        )
    }
}

private fun usageRingBitmap(progress: Float, accent: Color, sizePx: Int = 192): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val stroke = sizePx * 0.12f
    val inset = stroke / 2f + 1f
    val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)
    val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = accent.copy(alpha = 0.22f).toArgb()
        strokeCap = Paint.Cap.ROUND
    }
    canvas.drawArc(oval, 0f, 360f, false, track)
    val sweep = 360f * progress.coerceIn(0f, 1f)
    if (sweep <= 0f) return bitmap
    val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = accent.toArgb()
        strokeCap = if (sweep >= 359f) Paint.Cap.BUTT else Paint.Cap.ROUND
    }
    if (sweep >= 359f) {
        canvas.drawArc(oval, 0f, 360f, false, arc)
    } else {
        canvas.drawArc(oval, -90f, sweep, false, arc)
    }
    return bitmap
}
