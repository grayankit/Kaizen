package me.ankitgrai.kaizen.ui.components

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
    valueDescription: (Long) -> String = { formatDuration(it) },
) {
    val locale = LocalLocale.current.platformLocale
    SelectableUsageChart(
        entries = (0..23).map { hour ->
            val usage = usageByHour[hour] ?: 0L
            val future = isFutureHour(date, hour, today)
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
                contentDescription = buildString {
                    append(formatHourRange(hour, locale))
                    append(", ")
                    append(if (future) "No usage yet" else valueDescription(usage))
                },
            )
        },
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
        subtitle = if (recorded) "Screen time" else "No usage yet",
        value = if (recorded && usageMillis != null) formatDuration(usageMillis) else "—",
    )
}
