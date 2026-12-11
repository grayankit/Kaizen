package me.ankitgrai.kaizen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowLeft
import androidx.compose.material.icons.automirrored.outlined.ArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import me.ankitgrai.kaizen.data.reel.AppReelCount
import me.ankitgrai.kaizen.data.reel.DailyReelCount
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.canAdvance
import me.ankitgrai.kaizen.domain.chartDates
import me.ankitgrai.kaizen.domain.formatWeekdayAbbrev
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.periodLabel
import me.ankitgrai.kaizen.domain.shiftPeriod
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.ui.components.PeriodSelector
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
    val reelApps = LocalScreenTimeSettings.current?.reelApps ?: emptySet()
    val today = remember { LocalDate.now() }
    val locale = LocalLocale.current.platformLocale
    var period by remember { mutableStateOf(UsagePeriod.WEEK) }
    var periodDate by remember { mutableStateOf(today) }
    var selectedDate by remember { mutableStateOf(today) }

    LaunchedEffect(reelApps) {
        usageViewModel.refreshReel(reelApps)
    }

    val chartDays = chartDates(period, periodDate)
    val selectedApps = appsOn(reelDays, selectedDate, today)
    val selectedCount = reelDays[selectedDate]?.sumOf { it.count } ?: 0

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
            PeriodSelector(
                selectedPeriod = period,
                onPeriodSelected = { choice ->
                    period = choice
                    periodDate = today
                    selectedDate = today
                },
                modifier = Modifier.fillMaxWidth(),
            )
            PeriodNavigation(
                label = periodLabel(periodDate, period, locale),
                canGoForward = canAdvance(periodDate, period, today),
                onPrevious = {
                    periodDate = shiftPeriod(periodDate, period, -1)
                    selectedDate = periodDate.coerceAtMost(today)
                },
                onNext = {
                    periodDate = shiftPeriod(periodDate, period, 1)
                    selectedDate = periodDate.coerceAtMost(today)
                },
            )
            if (period == UsagePeriod.DAY) {
                ReelDayTotal(date = selectedDate, count = selectedCount, today = today)
            } else {
                ReelBarChart(
                    days = chartDays.map { date ->
                        DailyReelCount(
                            date = date,
                            count = reelDays[date]?.sumOf { it.count } ?: 0,
                        )
                    },
                    title = periodLabel(periodDate, period, locale),
                    period = period,
                    selectedDate = selectedDate,
                    today = today,
                    onDaySelected = { selectedDate = it },
                )
            }
            if (selectedApps.isNotEmpty()) {
                ReelAppsCard(
                    apps = selectedApps,
                    date = selectedDate,
                    today = today,
                )
            }
        }
    }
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
                text = if (date == today) "Today" else date.formatWeekdayDate(locale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            ReelAppCountList(apps = apps)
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

@Composable
private fun PeriodNavigation(
    label: String,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowLeft,
            contentDescription = "Previous period",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.clickable(onClick = onPrevious),
        )
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowRight,
            contentDescription = "Next period",
            tint = if (canGoForward) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)
            },
            modifier = Modifier.clickable(enabled = canGoForward, onClick = onNext),
        )
    }
}
