package me.ankitgrai.kaizen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.LocalTime
import me.ankitgrai.kaizen.data.reel.AppReelCount
import me.ankitgrai.kaizen.data.reel.DailyReelCount
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.chartDates
import me.ankitgrai.kaizen.domain.formatHourRange
import me.ankitgrai.kaizen.domain.formatWeekdayAbbrev
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.isFutureHour
import me.ankitgrai.kaizen.domain.periodLabel
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.ui.components.HourlyUsageChart
import me.ankitgrai.kaizen.ui.components.PeriodControls
import me.ankitgrai.kaizen.ui.components.rememberPeriodPagerState
import me.ankitgrai.kaizen.ui.components.rememberToday
import me.ankitgrai.kaizen.ui.components.ReelAppCountList
import me.ankitgrai.kaizen.ui.design.BackTopBar
import me.ankitgrai.kaizen.ui.design.BarChartStyle
import me.ankitgrai.kaizen.ui.design.BarEntry
import me.ankitgrai.kaizen.ui.design.SelectableBarChart
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.viewmodel.UsageViewModel

@Composable
fun ReelDetailScreen(
    onBack: () -> Unit,
    usageViewModel: UsageViewModel = viewModel(),
) {
    val reelDays by usageViewModel.reelDays.collectAsStateWithLifecycle()
    val reelHours by usageViewModel.reelHours.collectAsStateWithLifecycle()
    val reelApps = LocalScreenTimeSettings.current?.reelApps ?: emptySet()
    val today = rememberToday()
    val locale = LocalLocale.current.platformLocale
    val pager = rememberPeriodPagerState(today)
    var selectedHour by remember(pager.periodDate) {
        mutableIntStateOf(if (pager.periodDate == today) LocalTime.now().hour else -1)
    }

    LaunchedEffect(reelApps, today) {
        usageViewModel.refreshReel(reelApps)
    }

    LaunchedEffect(reelApps, pager.selectedDate, today) {
        usageViewModel.loadReelHours(pager.selectedDate, reelApps)
    }

    val chartDays = chartDates(pager.period, pager.periodDate)
    val selectedApps = appsOn(reelDays, pager.selectedDate, today)
    val selectedCount = reelDays[pager.selectedDate]?.sumOf { it.count } ?: 0
    val dayHours = reelHours.byDate[pager.selectedDate].orEmpty()
    val hoursAvailable = reelHoursAvailable(
        date = pager.selectedDate,
        today = today,
        tracked = pager.selectedDate in reelHours.trackedDates,
        dayCount = selectedCount,
    )
    val hourSum = dayHours.values.sumOf { apps -> apps.sumOf { it.count } }
    LaunchedEffect(pager.periodDate, dayHours, hoursAvailable) {
        if (selectedHour >= 0 || !hoursAvailable) return@LaunchedEffect
        selectedHour = dayHours
            .maxByOrNull { (_, apps) -> apps.sumOf { it.count } }
            ?.key
            ?: 0
    }
    val shownApps = if (hoursAvailable && pager.period == UsagePeriod.DAY && selectedHour in 0..23) {
        dayHours[selectedHour] ?: selectedApps.map { it.copy(count = 0) }
    } else {
        selectedApps
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BackTopBar(title = "Reel history", onBack = onBack, tintContent = false)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PeriodControls(
                state = pager,
                today = today,
                locale = locale,
                spacing = 16.dp,
                clampToToday = true,
            )
            if (pager.period == UsagePeriod.DAY) {
                ReelDayTotal(date = pager.selectedDate, count = selectedCount, today = today)
                if (hoursAvailable) {
                    ReelHourChart(
                        date = pager.selectedDate,
                        today = today,
                        countsByHour = dayHours.mapValues { (_, apps) ->
                            apps.sumOf { it.count }
                        },
                        selectedHour = selectedHour,
                        onHourSelected = { selectedHour = it },
                        partial = selectedCount > hourSum,
                    )
                } else {
                    ReelHoursUnavailable()
                }
            } else {
                ReelBarChart(
                    days = chartDays.map { date ->
                        DailyReelCount(
                            date = date,
                            count = reelDays[date]?.sumOf { it.count } ?: 0,
                        )
                    },
                    title = periodLabel(pager.periodDate, pager.period, locale),
                    period = pager.period,
                    selectedDate = pager.selectedDate,
                    today = today,
                    onDaySelected = { pager.selectDate(it) },
                )
            }
            if (shownApps.isNotEmpty()) {
                ReelAppsCard(
                    apps = shownApps,
                    date = pager.selectedDate,
                    today = today,
                    hour = if (hoursAvailable && pager.period == UsagePeriod.DAY) {
                        selectedHour
                    } else {
                        null
                    },
                )
            }
        }
    }
}

private fun reelHoursAvailable(
    date: LocalDate,
    today: LocalDate,
    tracked: Boolean,
    dayCount: Int,
): Boolean {
    if (date.isAfter(today)) return false
    return date == today || tracked || dayCount == 0
}

private fun appsOn(
    reelDays: Map<LocalDate, List<AppReelCount>>,
    date: LocalDate,
    today: LocalDate,
): List<AppReelCount> {
    reelDays[date]?.let { return it }
    return reelDays[today].orEmpty().map { it.copy(count = 0) }
}

@Composable
private fun ReelDayTotal(
    date: LocalDate,
    count: Int,
    today: LocalDate,
) {
    val locale = LocalLocale.current.platformLocale
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = if (date == today) "Today" else date.formatWeekdayDate(locale),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ReelAppsCard(
    apps: List<AppReelCount>,
    date: LocalDate,
    today: LocalDate,
    hour: Int? = null,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "By app",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = when {
                    hour != null && hour in 0..23 -> formatHourRange(hour, locale)
                    date == today -> "Today"
                    else -> date.formatWeekdayDate(locale)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            ReelAppCountList(apps = apps)
        }
    }
}

@Composable
private fun ReelHoursUnavailable() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Text(
            text = "Hourly reel counts aren't available for this day.",
            modifier = Modifier.padding(20.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReelHourChart(
    date: LocalDate,
    today: LocalDate,
    countsByHour: Map<Int, Int>,
    selectedHour: Int,
    onHourSelected: (Int) -> Unit,
    partial: Boolean,
) {
    val locale = LocalLocale.current.platformLocale
    val recorded = selectedHour in 0..23 && !isFutureHour(date, selectedHour, today)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Reels by hour",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(16.dp))
            HourlyUsageChart(
                date = date,
                usageByHour = countsByHour.mapValues { (_, count) -> count.toLong() },
                selectedHour = selectedHour,
                today = today,
                onHourSelected = onHourSelected,
                valueDescription = { count ->
                    if (count == 1L) "1 reel" else "$count reels"
                },
            )
            if (selectedHour in 0..23) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = formatHourRange(selectedHour, locale),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (recorded) {
                        (countsByHour[selectedHour] ?: 0).toString()
                    } else {
                        "—"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (partial) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Earlier swipes weren't saved by hour.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReelBarChart(
    days: List<DailyReelCount>,
    title: String,
    period: UsagePeriod,
    selectedDate: LocalDate,
    today: LocalDate,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val selected = days.firstOrNull { it.date == selectedDate }
        ?: days.lastOrNull { !it.date.isAfter(today) }
        ?: days.lastOrNull()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(16.dp))
            SelectableBarChart(
                entries = days.map { day ->
                    val future = day.date.isAfter(today)
                    val selectedBar = day.date == selected?.date
                    BarEntry(
                        id = day.date.toString(),
                        label = reelBarLabel(day.date, period, selectedBar, locale),
                        value = if (future) 0f else day.count.toFloat(),
                        showBar = !future,
                        clickable = !future,
                        valueLabel = if (!future && period == UsagePeriod.WEEK && day.count > 0) {
                            day.count.toString()
                        } else {
                            null
                        },
                        contentDescription = "${day.date.formatWeekdayDate(locale)}, ${day.count}",
                    )
                },
                selectedId = selected?.date?.toString(),
                onSelected = { onDaySelected(LocalDate.parse(it)) },
                style = if (period == UsagePeriod.MONTH) {
                    BarChartStyle.ReelMonth
                } else {
                    BarChartStyle.ReelWeek
                },
            )
            if (selected != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (selected.date == today) {
                        "Today"
                    } else {
                        selected.date.formatWeekdayDate(locale)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = selected.count.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun reelBarLabel(
    date: LocalDate,
    period: UsagePeriod,
    selected: Boolean,
    locale: java.util.Locale,
): String = when (period) {
    UsagePeriod.MONTH -> if (date.dayOfMonth == 1 || date.dayOfMonth % 5 == 0 || selected) {
        date.dayOfMonth.toString()
    } else {
        ""
    }
    else -> date.formatWeekdayAbbrev(locale)
}


