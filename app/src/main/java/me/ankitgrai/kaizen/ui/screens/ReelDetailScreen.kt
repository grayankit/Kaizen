package me.ankitgrai.kaizen.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import me.ankitgrai.kaizen.R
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.LocalTime
import me.ankitgrai.kaizen.data.reel.AppReelCount
import me.ankitgrai.kaizen.data.reel.DailyReelCount
import me.ankitgrai.kaizen.data.reel.ReelSetup
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.chartDates
import me.ankitgrai.kaizen.domain.formatHourRange
import me.ankitgrai.kaizen.domain.formatWeekdayAbbrev
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.isFutureHour
import me.ankitgrai.kaizen.settings.GoalSettings
import me.ankitgrai.kaizen.settings.LocalGoalSettings
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.ui.components.HourlyUsageChart
import me.ankitgrai.kaizen.ui.components.PeriodControls
import me.ankitgrai.kaizen.ui.components.rememberPeriodPagerState
import me.ankitgrai.kaizen.ui.components.rememberToday
import me.ankitgrai.kaizen.ui.components.ReelAppCountList
import me.ankitgrai.kaizen.ui.design.BackTopBar
import me.ankitgrai.kaizen.ui.design.BarChartStyle
import me.ankitgrai.kaizen.ui.design.LineChartStyle
import me.ankitgrai.kaizen.ui.design.LineEntry
import me.ankitgrai.kaizen.ui.design.SelectableUsageChart
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.viewmodel.UsageViewModel

@Composable
fun ReelDetailScreen(
    onBack: () -> Unit,
    onSetupReels: () -> Unit = {},
    usageViewModel: UsageViewModel = viewModel(),
) {
    val reelDays by usageViewModel.reelDays.collectAsStateWithLifecycle()
    val reelHours by usageViewModel.reelHours.collectAsStateWithLifecycle()
    val reelApps = LocalScreenTimeSettings.current?.reelApps ?: emptySet()
    val reelTargetSwipes = LocalGoalSettings.current?.reelTargetSwipes
        ?: GoalSettings.DEFAULT_REEL_TARGET
    val today = rememberToday()
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current
    var countingEnabled by remember { mutableStateOf(ReelSetup.isEnabled(context)) }
    val pager = rememberPeriodPagerState(today)
    var selectedHour by remember(pager.periodDate) {
        mutableIntStateOf(if (pager.periodDate == today) LocalTime.now().hour else -1)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        countingEnabled = ReelSetup.isEnabled(context)
        usageViewModel.refreshReel(reelApps)
        usageViewModel.loadReelHours(pager.selectedDate, reelApps)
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
    val hasDayHistory = selectedCount > 0 || pager.selectedDate in reelHours.trackedDates
    val periodHistory = chartDays.filter { !it.isAfter(today) }.sumOf { date ->
        reelDays[date]?.sumOf { it.count } ?: 0
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BackTopBar(title = stringResource(R.string.reel_history_title), onBack = onBack, tintContent = false)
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
            if (!countingEnabled) {
                ReelCountingOffCard(onSetupReels = onSetupReels)
            }
            if (pager.period == UsagePeriod.DAY) {
                if (countingEnabled || hasDayHistory) {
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
                }
            } else if (countingEnabled || periodHistory > 0) {
                ReelTrendChart(
                    days = chartDays.map { date ->
                        DailyReelCount(
                            date = date,
                            count = reelDays[date]?.sumOf { it.count } ?: 0,
                        )
                    },
                    title = stringResource(R.string.reel_daily_counts),
                    period = pager.period,
                    countingEnabled = countingEnabled,
                    selectedDate = pager.selectedDate,
                    today = today,
                    targetSwipes = reelTargetSwipes,
                    onDaySelected = { pager.selectDate(it) },
                )
            }
            val visibleApps = shownApps.filter { it.count > 0 }
            if (visibleApps.isNotEmpty()) {
                ReelAppsCard(
                    apps = visibleApps,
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
                text = if (date == today) {
                    stringResource(R.string.period_today)
                } else {
                    date.formatWeekdayDate(locale)
                },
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
                text = stringResource(R.string.reel_by_app),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = when {
                    hour != null && hour in 0..23 -> formatHourRange(hour, locale)
                    date == today -> stringResource(R.string.period_today)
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
private fun ReelCountingOffCard(
    onSetupReels: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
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
            text = stringResource(R.string.hourly_data_unavailable),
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
                text = stringResource(R.string.reel_reels_by_hour),
                modifier = Modifier.semantics { heading() },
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
                    pluralStringResource(R.plurals.reel_count, count.toInt(), count.toInt())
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
                    text = stringResource(R.string.reel_earlier_hours_not_saved),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReelTrendChart(
    days: List<DailyReelCount>,
    title: String,
    period: UsagePeriod,
    countingEnabled: Boolean,
    selectedDate: LocalDate,
    today: LocalDate,
    targetSwipes: Int,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val selected = days.firstOrNull { it.date == selectedDate }
        ?: days.lastOrNull { !it.date.isAfter(today) }
        ?: days.lastOrNull()
    val periodTotal = days.filter { !it.date.isAfter(today) }.sumOf { it.count }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (periodTotal == 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.reel_none_counted),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            Spacer(modifier = Modifier.height(16.dp))
            SelectableUsageChart(
                entries = days.map { day ->
                    val future = day.date.isAfter(today)
                    val selectedDay = day.date == selected?.date
                    LineEntry(
                        id = day.date.toString(),
                        label = reelLineLabel(day.date, period, selectedDay, locale),
                        value = if (future) 0f else day.count.toFloat(),
                        available = !future,
                        clickable = !future,
                        valueLabel = if (!future && period == UsagePeriod.WEEK && day.count > 0) {
                            day.count.toString()
                        } else {
                            null
                        },
                        contentDescription = stringResource(
                            R.string.chart_point_description,
                            day.date.formatWeekdayDate(locale),
                            day.count.toString(),
                        ),
                    )
                },
                selectedId = selected?.date?.toString(),
                onSelected = { onDaySelected(LocalDate.parse(it)) },
                lineStyle = LineChartStyle.Reels,
                barStyle = if (period == UsagePeriod.MONTH) {
                    BarChartStyle.ReelMonth
                } else {
                    BarChartStyle.ReelWeek
                },
                targetValue = targetSwipes.toFloat(),
            )
            if (selected != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (selected.date == today) {
                        stringResource(R.string.period_today)
                    } else {
                        selected.date.formatWeekdayDate(locale)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!countingEnabled && selected.count == 0) {
                    Text(
                        text = stringResource(R.string.counting_off),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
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
}

private fun reelLineLabel(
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


