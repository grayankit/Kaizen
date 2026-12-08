package me.ankitgrai.kaizen.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import me.ankitgrai.kaizen.data.reel.AppReelCount
import me.ankitgrai.kaizen.data.reel.DailyReelCount
import me.ankitgrai.kaizen.domain.formatWeekdayAbbrev
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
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
    var selectedDate by remember { mutableStateOf(today) }

    LaunchedEffect(reelApps) {
        usageViewModel.refreshReel(reelApps)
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
            ReelBarChart(
                days = reelDays.map { (date, apps) ->
                    DailyReelCount(date = date, count = apps.sumOf { it.count })
                },
                selectedDate = selectedDate,
                onDaySelected = { selectedDate = it },
            )
            val selectedApps = reelDays[selectedDate].orEmpty()
            if (selectedApps.isNotEmpty()) {
                ReelAppsCard(apps = selectedApps, date = selectedDate, today = today)
            }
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
    selectedDate: LocalDate,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val locale = LocalLocale.current.platformLocale
    val filled = remember(days, today) {
        val byDate = days.associateBy { it.date }
        (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            byDate[date] ?: DailyReelCount(date = date, count = 0)
        }
    }
    val selected = filled.firstOrNull { it.date == selectedDate } ?: filled.last()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Last 7 days",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(16.dp))
            SelectableBarChart(
                entries = filled.map { day ->
                    BarEntry(
                        id = day.date.toString(),
                        label = day.date.formatWeekdayAbbrev(locale),
                        value = day.count.toFloat(),
                        valueLabel = if (day.count > 0) day.count.toString() else null,
                        contentDescription = "${day.date.formatWeekdayDate(locale)}, ${day.count}",
                    )
                },
                selectedId = selected.date.toString(),
                onSelected = { onDaySelected(LocalDate.parse(it)) },
                style = BarChartStyle.ReelWeek,
            )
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
