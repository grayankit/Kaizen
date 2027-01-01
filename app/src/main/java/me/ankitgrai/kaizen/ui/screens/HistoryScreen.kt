package me.ankitgrai.kaizen.ui.screens

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.launch
import me.ankitgrai.kaizen.data.usage.DailyDeviceUsage
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.historyPeriod
import me.ankitgrai.kaizen.domain.periodLabel
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.ui.components.KaizenPullToRefresh
import me.ankitgrai.kaizen.ui.components.PeriodControls
import me.ankitgrai.kaizen.ui.components.PeriodSummaryCard
import me.ankitgrai.kaizen.ui.components.rememberPeriodPagerState
import me.ankitgrai.kaizen.ui.components.rememberToday
import me.ankitgrai.kaizen.ui.design.ScreenHeader
import me.ankitgrai.kaizen.ui.design.UsageAccessPrompt
import me.ankitgrai.kaizen.ui.design.tabScreenPadding
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.viewmodel.DayHoursUiState
import me.ankitgrai.kaizen.viewmodel.HistoryUiState
import me.ankitgrai.kaizen.viewmodel.PeriodAppsUiState
import me.ankitgrai.kaizen.viewmodel.UsageViewModel
import me.ankitgrai.kaizen.viewmodel.WeeklyCheckInUiState

@Composable
fun HistoryScreen(
    onAppClick: (String) -> Unit = {},
    usageViewModel: UsageViewModel = viewModel(),
) {
    val uiState by usageViewModel.uiState.collectAsStateWithLifecycle()
    val historyState by usageViewModel.historyState.collectAsStateWithLifecycle()
    val dayHoursState by usageViewModel.dayHoursState.collectAsStateWithLifecycle()
    val periodAppsState by usageViewModel.periodAppsState.collectAsStateWithLifecycle()
    val weeklyCheckInState by usageViewModel.weeklyCheckInState.collectAsStateWithLifecycle()
    val isRefreshing by usageViewModel.isRefreshing.collectAsStateWithLifecycle()
    val reelApps = LocalScreenTimeSettings.current?.reelApps ?: emptySet()
    val scope = rememberCoroutineScope()
    var refreshVersion by remember { mutableIntStateOf(0) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        usageViewModel.refresh()
        usageViewModel.refreshWeeklyCheckIn(reelApps)
        scope.launch {
            usageViewModel.refreshHistory()
            refreshVersion++
        }
    }

    HistoryContent(
        hasUsageAccess = uiState.hasUsageAccess || uiState.isLoading,
        onGrantAccess = { usageViewModel.openUsageAccessSettings() },
        historyState = historyState,
        dayHoursState = dayHoursState,
        periodAppsState = periodAppsState,
        weeklyCheckInState = weeklyCheckInState,
        isRefreshing = isRefreshing,
        onRefresh = {
            usageViewModel.refreshWeeklyCheckIn(reelApps)
            scope.launch {
                usageViewModel.refreshAll()
                refreshVersion++
            }
        },
        onLoadDayHours = usageViewModel::loadDayHours,
        onLoadMostUsedForPeriod = usageViewModel::loadMostUsedForPeriod,
        onAppClick = onAppClick,
        refreshVersion = refreshVersion,
    )
}

@Composable
fun HistoryContent(
    hasUsageAccess: Boolean = true,
    onGrantAccess: () -> Unit = {},
    historyState: HistoryUiState,
    dayHoursState: DayHoursUiState = DayHoursUiState(),
    periodAppsState: PeriodAppsUiState = PeriodAppsUiState(),
    weeklyCheckInState: WeeklyCheckInUiState = WeeklyCheckInUiState(),
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onLoadDayHours: (LocalDate) -> Unit = {},
    onLoadMostUsedForPeriod: (LocalDate, LocalDate) -> Unit = { _, _ -> },
    onAppClick: (String) -> Unit = {},
    refreshVersion: Int = 0,
) {
    val today = rememberToday()
    val locale = LocalLocale.current.platformLocale
    val pager = rememberPeriodPagerState(today)
    var selectedHour by remember(pager.periodDate) {
        mutableIntStateOf(defaultSelectedHour(pager.periodDate, today))
    }
    val period = historyPeriod(
        days = historyState.days,
        selectedPeriod = pager.period,
        periodDate = pager.periodDate,
        selectedDate = pager.selectedDate,
        today = today,
    )

    SyncHistoryLoads(
        selectedPeriod = pager.period,
        periodDate = pager.periodDate,
        historyDays = historyState.days,
        dayHoursState = dayHoursState,
        selectedHour = selectedHour,
        periodStart = period.periodStart,
        periodEnd = period.periodEnd,
        onLoadDayHours = onLoadDayHours,
        onLoadMostUsedForPeriod = onLoadMostUsedForPeriod,
        onSelectHour = { selectedHour = it },
        refreshVersion = refreshVersion,
    )

    KaizenPullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(tabScreenPadding()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ScreenHeader(title = stringResource(R.string.history_title))
            if (!hasUsageAccess) {
                UsageAccessPrompt(onGrantAccess = onGrantAccess)
            } else {
                PeriodControls(
                    state = pager,
                    today = today,
                    locale = locale,
                    spacing = 20.dp,
                    summary = {
                        PeriodSummaryCard(
                            period = pager.period,
                            totalMillis = period.totalUsage,
                            averageMillis = period.averageUsage,
                            recordedEmpty = period.recordedDays.isEmpty(),
                            loading = historyState.isLoading && historyState.days.isEmpty(),
                            error = historyState.error,
                        )
                    },
                )
                HistoryHeatmapCard(
                    days = historyState.days,
                    selectedDate = pager.selectedDate,
                    today = today,
                    locale = locale,
                    onDaySelected = { pager.jumpToDay(it, today) },
                    isLoading = historyState.isLoading && historyState.days.isEmpty(),
                    error = historyState.error,
                    onRetry = onRefresh,
                )
                HistoryChartCard(
                    historyState = historyState,
                    selectedPeriod = pager.period,
                    periodDate = pager.periodDate,
                    chartDays = period.chartDays,
                    selectedDay = period.selectedDay,
                    dayHoursState = dayHoursState,
                    selectedHour = selectedHour,
                    today = today,
                    locale = locale,
                    onHourSelected = { selectedHour = it },
                    onDaySelected = { pager.selectDate(it) },
                    onRetry = onRefresh,
                )
                HistoryWeeklyCheckInCard(
                    state = weeklyCheckInState,
                    onRetry = onRefresh,
                )
                HistoryMostUsedCard(
                    selectedPeriod = pager.period,
                    periodDate = pager.periodDate,
                    periodLabel = periodLabel(pager.periodDate, pager.period, locale),
                    periodAppsState = periodAppsState,
                    periodStart = period.periodStart,
                    periodEnd = period.periodEnd,
                    locale = locale,
                    onAppClick = onAppClick,
                    onRetry = {
                        onLoadMostUsedForPeriod(period.periodStart, period.periodEnd)
                    },
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun defaultSelectedHour(periodDate: LocalDate, today: LocalDate): Int {
    return if (periodDate == today) LocalTime.now().hour else -1
}

@Composable
private fun SyncHistoryLoads(
    selectedPeriod: UsagePeriod,
    periodDate: LocalDate,
    historyDays: List<DailyDeviceUsage>,
    dayHoursState: DayHoursUiState,
    selectedHour: Int,
    periodStart: LocalDate,
    periodEnd: LocalDate,
    onLoadDayHours: (LocalDate) -> Unit,
    onLoadMostUsedForPeriod: (LocalDate, LocalDate) -> Unit,
    onSelectHour: (Int) -> Unit,
    refreshVersion: Int,
) {
    LaunchedEffect(selectedPeriod, periodDate, historyDays, refreshVersion) {
        if (selectedPeriod == UsagePeriod.DAY) onLoadDayHours(periodDate)
    }
    LaunchedEffect(periodDate, dayHoursState.date, dayHoursState.hours, selectedPeriod) {
        selectBusiestHour(selectedPeriod, periodDate, dayHoursState, selectedHour, onSelectHour)
    }
    LaunchedEffect(periodStart, periodEnd, historyDays, refreshVersion) {
        onLoadMostUsedForPeriod(periodStart, periodEnd)
    }
}

private fun selectBusiestHour(
    selectedPeriod: UsagePeriod,
    periodDate: LocalDate,
    dayHoursState: DayHoursUiState,
    selectedHour: Int,
    onSelectHour: (Int) -> Unit,
) {
    if (selectedPeriod != UsagePeriod.DAY) return
    if (dayHoursState.date != periodDate || dayHoursState.hours.isEmpty()) return
    if (selectedHour >= 0) return
    onSelectHour(dayHoursState.hours.maxBy { it.totalUsageMillis }.hour)
}

@RequiresApi(Build.VERSION_CODES.S)
@Preview(showBackground = true)
@Composable
private fun HistoryScreenPreview() {
    val today = LocalDate.now()
    val startOfWeek = today.with(DayOfWeek.MONDAY)
    val sampleDays = (0..6).map { offset ->
        DailyDeviceUsage(
            date = startOfWeek.plusDays(offset.toLong()),
            totalUsageMillis = (offset + 1) * 3_600_000L,
        )
    }

    KaizenTheme(darkTheme = true) {
        HistoryContent(
            historyState = HistoryUiState(
                isLoading = false,
                days = sampleDays,
            ),
        )
    }
}
