package me.ankitgrai.kaizen.ui.components

import me.ankitgrai.kaizen.ui.categoryDisplayName
import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.ui.theme.appAccentColor
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.ui.theme.chartUsageTrackColor

data class AppUsage(
    val name: String,
    val category: String,
    val duration: String,
    val initials: String,
    val color: Color,
    val usageProgress: Float,
    val packageName: String = "",
    val totalUsageMillis: Long = 0L
)

@Composable
fun AppUsageRow(
    app: AppUsage,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val cardColor = chartSurfaceColor()
    val accentColor = appAccentColor(MaterialTheme.colorScheme, app.color)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .roundedClickable(RoundedCornerShape(17.dp), onClick = onClick)
            .background(cardColor)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(
                packageName = app.packageName,
                initials = app.initials,
                color = app.color,
                size = 44.dp,
                backgroundColor = cardColor,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = app.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = categoryDisplayName(app.category),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = app.duration,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        R.string.percent_value,
                        (app.usageProgress.coerceIn(0f, 1f) * 100).toInt(),
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        if (app.totalUsageMillis > 0L || app.usageProgress > 0f) {
            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(chartUsageTrackColor(MaterialTheme.colorScheme)))
            {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(
                            app.usageProgress.coerceIn(0f,1f)
                        )
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(accentColor)
                )
            }
        }
    }
}


@Preview
@Composable

private fun PreviewAppUsageRow() {
    KaizenTheme(darkTheme = true) {
        AppUsageRow(
            app = AppUsage(
                name = "YouTube",
                category = "Entertainment",
                duration = "1h 42m",
                initials = "YT",
                color = Color(0xFFFF8178),
                usageProgress = 0.35f,
                packageName = "com.google.android.youtube",
                totalUsageMillis = 6_120_000L
            ),
            onClick = {}
        )
    }
}
