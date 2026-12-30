package me.ankitgrai.kaizen.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.launch
import me.ankitgrai.kaizen.data.reel.AppReelCount
import me.ankitgrai.kaizen.data.reel.ReelSetup
import me.ankitgrai.kaizen.data.usage.DailyDeviceUsage
import me.ankitgrai.kaizen.domain.formatDuration
import me.ankitgrai.kaizen.domain.formatShortWeekdayDate
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.formatWeekdayNarrow
import me.ankitgrai.kaizen.domain.greetingForHour
import me.ankitgrai.kaizen.domain.weekDates
import me.ankitgrai.kaizen.settings.LocalGoalSettings
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.settings.formatScreenTimeTarget
import me.ankitgrai.kaizen.ui.components.CategoryGoalsCard
import me.ankitgrai.kaizen.ui.components.CircularUsageIndicator
import me.ankitgrai.kaizen.ui.components.KaizenPullToRefresh
import me.ankitgrai.kaizen.ui.components.PickupMetricsCard
import me.ankitgrai.kaizen.ui.components.ReelCountCard
import me.ankitgrai.kaizen.ui.components.rememberToday
import me.ankitgrai.kaizen.ui.design.BarChartStyle
import me.ankitgrai.kaizen.ui.design.CenteredProgress
import me.ankitgrai.kaizen.ui.design.LineChartStyle
import me.ankitgrai.kaizen.ui.design.LineEntry
import me.ankitgrai.kaizen.ui.design.MostUsedApps
import me.ankitgrai.kaizen.ui.design.PromptMessage
import me.ankitgrai.kaizen.ui.design.SelectableUsageChart
import me.ankitgrai.kaizen.ui.design.tabScreenPadding
import me.ankitgrai.kaizen.ui.theme.MotionTokens
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.viewmodel.DayAppsUiState
import me.ankitgrai.kaizen.viewmodel.HistoryUiState
import me.ankitgrai.kaizen.viewmodel.UsageUiState
import me.ankitgrai.kaizen.viewmodel.UsageViewModel

@Composable
fun OverviewScreen(
    onAppClick: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onEditCategoryGoals: () -> Unit = {},
    onSeeReelHistory: () -> Unit = {},
    onSetupReels: () -> Unit = {},
    usageViewModel: UsageViewModel = viewModel(),
) {
    val uiState by usageViewModel.uiState.collectAsStateWithLifecycle()
    val historyState by usageViewModel.historyState.collectAsStateWithLifecycle()
    val dayAppsState by usageViewModel.dayAppsState.collectAsStateWithLifecycle()
    val isRefreshing by usageViewModel.isRefreshing.collectAsStateWithLifecycle()
    val reelCountsToday by usageViewModel.reelCountsToday.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = rememberToday()
    var selectedDateEpochDay by rememberSaveable(today) { mutableLongStateOf(today.toEpochDay()) }
    val selectedDate = LocalDate.ofEpochDay(selectedDateEpochDay)
    var countingEnabled by remember { mutableStateOf(ReelSetup.isEnabled(context)) }
    val targetUsageMillis = LocalScreenTimeSettings.current?.targetMillis
        ?: (ScreenTimeSettings.DEFAULT_TARGET_MINUTES * 60_000L)
    val reelApps = LocalScreenTimeSettings.current?.reelApps ?: emptySet()
    val categoryGoals = LocalGoalSettings.current?.categoryGoals ?: emptyMap()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        countingEnabled = ReelSetup.isEnabled(context)
        usageViewModel.refresh()
        usageViewModel.refreshHistory()
        usageViewModel.refreshReel(reelApps)
    }

    LaunchedEffect(today) {
        usageViewModel.refresh()
    }

    LaunchedEffect(selectedDate, historyState.days) {
        usageViewModel.loadMostUsed(selectedDate)
    }

    OverviewContent(
        uiState = uiState,
        historyState = historyState,
        dayAppsState = dayAppsState,
        isRefreshing = isRefreshing,
        selectedDate = selectedDate,
        reelCountsToday = reelCountsToday,
        countingEnabled = countingEnabled,
        onDateSelected = { selectedDateEpochDay = it.toEpochDay() },
        onRefreshAll = { scope.launch { usageViewModel.refreshAll() } },
        onGrantAccess = { usageViewModel.openUsageAccessSettings() },
        onRefreshUsage = { usageViewModel.refresh() },
        onAppClick = onAppClick,
        onOpenSettings = onOpenSettings,
        onEditCategoryGoals = onEditCategoryGoals,
        onSeeReelHistory = onSeeReelHistory,
        onSetupReels = onSetupReels,
        onRetryDayApps = { usageViewModel.loadMostUsed(selectedDate) },
        targetUsageMillis = targetUsageMillis,
        categoryGoals = categoryGoals,
    )
}

@Composable
fun OverviewContent(
    modifier: Modifier = Modifier,
    uiState: UsageUiState,
    historyState: HistoryUiState,
    dayAppsState: DayAppsUiState,
    isRefreshing: Boolean,
    selectedDate: LocalDate,
    reelCountsToday: List<AppReelCount> = emptyList(),
    countingEnabled: Boolean = false,
    onDateSelected: (LocalDate) -> Unit,
    onRefreshAll: () -> Unit,
    onGrantAccess: () -> Unit,
    onRefreshUsage: () -> Unit,
    onAppClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onEditCategoryGoals: () -> Unit = {},
    onSeeReelHistory: () -> Unit = {},
    onSetupReels: () -> Unit = {},
    onRetryDayApps: () -> Unit = {},
    targetUsageMillis: Long = ScreenTimeSettings.DEFAULT_TARGET_MINUTES * 60_000L,
    categoryGoals: Map<String, Int> = emptyMap(),
) {
    val categoryUsage = remember(uiState.apps) {
        uiState.apps
            .groupBy { it.category }
            .mapValues { (_, apps) -> apps.sumOf { it.totalUsageMillis } }
    }
    KaizenPullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = onRefreshAll,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(tabScreenPadding()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = greetingForHour(LocalTime.now().hour),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            UsageSummary(
                totalUsageMillis = uiState.totalUsageMillis,
                isLoading = uiState.isLoading && uiState.totalUsageMillis == 0L,
                hasUsageAccess = uiState.hasUsageAccess,
                error = uiState.error,
                onGrantAccess = onGrantAccess,
                onRefresh = onRefreshUsage,
                targetUsageMillis = targetUsageMillis,
            )

            ReelCountCard(
                apps = reelCountsToday,
                countingEnabled = countingEnabled,
                onSeeHistory = onSeeReelHistory,
                onSetupReels = onSetupReels,
            )

            if (uiState.hasUsageAccess && uiState.todayUnlocks != null) {
                PickupMetricsCard(
                    unlocks = uiState.todayUnlocks,
                    firstPickupMinute = uiState.firstPickupMinute,
                    averageUnlocks7d = uiState.averageUnlocks7d,
                    averageDays = uiState.unlockAverageDays,
                )
            }

            if (uiState.hasUsageAccess && categoryGoals.isNotEmpty()) {
                CategoryGoalsCard(
                    goals = categoryGoals,
                    categoryUsage = categoryUsage,
                    onEdit = onEditCategoryGoals,
                )
            }

            WeeklyUsageCard(
                days = historyState.days,
                selectedDate = selectedDate,
                onDaySelected = onDateSelected,
                isLoading = historyState.isLoading && historyState.days.isEmpty(),
                error = historyState.error?.takeIf { historyState.days.isEmpty() },
                onRetry = onRefreshAll,
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Most used",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                val locale = LocalLocale.current.platformLocale
                val formattedDate = remember(selectedDate, locale) {
                    if (selectedDate == LocalDate.now()) {
                        "Your top apps today"
                    } else {
                        "Your top apps on ${selectedDate.formatShortWeekdayDate(locale)}"
                    }
                }

                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (dayAppsState.error != null && dayAppsState.apps.isEmpty()) {
                    PromptMessage(
                        message = dayAppsState.error ?: "Couldn't load app usage.",
                        actionLabel = "Retry",
                        onAction = onRetryDayApps,
                        isError = true,
                    )
                } else {
                    MostUsedApps(
                        apps = dayAppsState.apps,
                        isLoading = dayAppsState.isLoading && dayAppsState.apps.isEmpty(),
                        emptyText = "No usage recorded.",
                        blockedText = if (!uiState.hasUsageAccess) {
                            "Grant access to see apps."
                        } else {
                            null
                        },
                        onAppClick = { app ->
                            if (app.packageName.isNotBlank()) onAppClick(app.packageName)
                        },
                        animate = true,
                        compactLoading = true,
                    )
                }
            }
        }
    }
}

@Composable
fun UsageSummary(
    modifier: Modifier = Modifier,
    totalUsageMillis: Long,
    isLoading: Boolean,
    hasUsageAccess: Boolean,
    error: String?,
    onGrantAccess: () -> Unit,
    onRefresh: () -> Unit,
    targetUsageMillis: Long = ScreenTimeSettings.DEFAULT_TARGET_MINUTES * 60_000L,
) {
    val targetText = formatScreenTimeTarget((targetUsageMillis / 60_000L).toInt())
    val targetMillis = targetUsageMillis.coerceAtLeast(1L)
    val ratio = totalUsageMillis.toFloat() / targetMillis
    val percent = ((totalUsageMillis.toDouble() / targetMillis) * 100.0).roundToInt()
    val ringVisible = hasUsageAccess && !isLoading && error == null
    val animatedRatio by animateFloatAsState(
        targetValue = if (ringVisible) ratio else 0f,
        animationSpec = tween(
            durationMillis = MotionTokens.EmphasizedMs,
            easing = FastOutSlowInEasing,
        ),
        label = "usageRingProgress",
    )
    val shownPercent = (animatedRatio * 100f).roundToInt()
    val countFraction = if (ratio > 0f) (animatedRatio / ratio).coerceIn(0f, 1f) else 0f
    val shownUsageMillis = (totalUsageMillis * countFraction).roundToLong()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "TODAY'S USAGE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
            when {
                !hasUsageAccess -> {
                    Text(
                        text = "Access required",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Button(onClick = onGrantAccess) {
                        Text("Grant access")
                    }
                }

                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                error != null -> {
                    Text(
                        text = "Unable to load usage",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(onClick = onRefresh) {
                        Text("Retry")
                    }
                }

                else -> {
                    Text(
                        text = formatDuration(shownUsageMillis),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "of $targetText target",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (ringVisible) {
            CircularUsageIndicator(
                size = 96.dp,
                strokeWidth = 10.dp,
                progress = animatedRatio,
                label = "$shownPercent%",
                contentDescription = "Today's usage: ${formatDuration(totalUsageMillis)}, " +
                    "$percent% of the $targetText daily target",
            )
        }
    }
}

@Composable
fun WeeklyUsageCard(
    days: List<DailyDeviceUsage>,
    selectedDate: LocalDate,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    error: String? = null,
    onRetry: () -> Unit = {},
) {
    val today = rememberToday()
    val locale = LocalLocale.current.platformLocale
    val targetUsageMillis = LocalScreenTimeSettings.current?.targetMillis

    val (week, selectedDay) = remember(days, selectedDate, today) {
        val byDate = days.associateBy { it.date }
        val weekList = weekDates(today).map { date ->
            byDate[date] ?: DailyDeviceUsage(
                date = date,
                totalUsageMillis = 0L,
                recorded = false,
            )
        }
        val selected = weekList.firstOrNull { it.date == selectedDate }
            ?: weekList.last { !it.date.isAfter(today) }
        weekList to selected
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = chartSurfaceColor()),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "This week",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            when {
                isLoading -> CenteredProgress(height = 120.dp)
                error != null -> PromptMessage(
                    message = error,
                    actionLabel = "Retry",
                    onAction = onRetry,
                    isError = true,
                )
                else -> {
                    SelectableUsageChart(
                        entries = week.map { day ->
                            val future = day.date.isAfter(today)
                            LineEntry(
                                id = day.date.toString(),
                                label = day.date.formatWeekdayNarrow(locale),
                                value = day.totalUsageMillis.toFloat(),
                                available = day.recorded && !future,
                                clickable = !future,
                                contentDescription = when {
                                    future -> "${day.date.dayOfWeek.name}, No usage yet"
                                    !day.recorded -> "${day.date.dayOfWeek.name}, No usage data"
                                    else -> "${day.date.dayOfWeek.name}, ${formatDuration(day.totalUsageMillis)}"
                                },
                            )
                        },
                        selectedId = selectedDay.date.toString(),
                        onSelected = { onDaySelected(LocalDate.parse(it)) },
                        lineStyle = LineChartStyle.OverviewWeek,
                        barStyle = BarChartStyle.OverviewWeek,
                        targetValue = targetUsageMillis?.toFloat(),
                    )

                    Text(
                        text = selectedDay.date.formatWeekdayDate(locale),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )

                    AnimatedContent(
                        targetState = selectedDay.date to selectedDay.totalUsageMillis,
                        transitionSpec = {
                            fadeIn(tween(MotionTokens.StandardMs, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing))
                        },
                        label = "selectedDayUsage",
                    ) { (date, millis) ->
                        val recorded = week.firstOrNull { it.date == date }?.recorded == true
                        Text(
                            text = when {
                                date.isAfter(today) -> "No usage yet"
                                !recorded -> "No data saved"
                                else -> formatDuration(millis)
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

