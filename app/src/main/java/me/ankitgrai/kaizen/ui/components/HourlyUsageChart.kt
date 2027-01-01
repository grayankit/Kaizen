package me.ankitgrai.kaizen.ui.components

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.ui.durationText
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import java.time.LocalDate
import java.util.Locale
import me.ankitgrai.kaizen.domain.formatDuration
import me.ankitgrai.kaizen.domain.formatHourRange
import me.ankitgrai.kaizen.domain.hourTickLabel
import me.ankitgrai.kaizen.domain.isFutureHour
import me.ankitgrai.kaizen.ui.design.BarChartStyle
import me.ankitgrai.kaizen.ui.design.LineChartStyle
import me.ankitgrai.kaizen.ui.design.LineEntry
import me.ankitgrai.kaizen.ui.design.SelectableUsageChart
import me.ankitgrai.kaizen.ui.design.UsageDetailCard

@Composable
fun HourlyUsageChart(
    date: LocalDate,
    usageByHour: Map<Int, Long>,
    selectedHour: Int,
    today: LocalDate,
    onHourSelected: (Int) -> Unit,
    valueDescription: (@Composable (Long) -> String)? = null,
) {
    val locale = LocalLocale.current.platformLocale
    val noUsageYet = stringResource(R.string.no_usage_yet)
    val entries = buildList {
        for (hour in 0..23) {
            val usage = usageByHour[hour] ?: 0L
            val future = isFutureHour(date, hour, today)
            val description = if (future) {
                noUsageYet
            } else {
                valueDescription?.invoke(usage) ?: durationText(usage)
            }
            add(
                LineEntry(
                    id = hour.toString(),
                    label = if (hour % 3 == 0 || hour == selectedHour) {
                        hourTickLabel(hour, locale)
                    } else {
                        ""
                    },
                    value = usage.toFloat(),
                    available = !future,
                    clickable = !future,
                    contentDescription = stringResource(
                        R.string.chart_point_description,
                        formatHourRange(hour, locale),
                        description,
                    ),
                )
            )
        }
    }
    SelectableUsageChart(
        entries = entries,
        selectedId = selectedHour.toString(),
        onSelected = { onHourSelected(it.toInt()) },
        lineStyle = LineChartStyle.History,
        barStyle = BarChartStyle.HistoryHours,
    )
}

@Composable
fun HourUsageDetail(
    hour: Int,
    usageMillis: Long?,
    recorded: Boolean,
    locale: Locale,
) {
    UsageDetailCard(
        title = formatHourRange(hour, locale),
        subtitle = if (recorded) {
            stringResource(R.string.screen_time_label)
        } else {
            stringResource(R.string.no_usage_yet)
        },
        value = if (recorded && usageMillis != null) durationText(usageMillis) else "—",
    )
}
