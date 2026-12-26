package me.ankitgrai.kaizen.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import me.ankitgrai.kaizen.ui.components.CreateCategoryDialog
import me.ankitgrai.kaizen.ui.components.SelectCategoryDialog
import me.ankitgrai.kaizen.ui.components.roundedClickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.LocalTime
import me.ankitgrai.kaizen.data.usage.DailyAppUsage
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.chartDates
import me.ankitgrai.kaizen.domain.formatDuration
import me.ankitgrai.kaizen.domain.isFutureHour
import me.ankitgrai.kaizen.domain.formatShortDayMonth
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.formatWeekdayShort
import me.ankitgrai.kaizen.ui.components.AppIcon
import me.ankitgrai.kaizen.ui.components.AppUsage
import me.ankitgrai.kaizen.ui.components.HourUsageDetail
import me.ankitgrai.kaizen.ui.components.HourlyUsageChart
import me.ankitgrai.kaizen.ui.components.PeriodControls
import me.ankitgrai.kaizen.ui.components.PeriodSummaryCard
import me.ankitgrai.kaizen.ui.components.rememberPeriodPagerState
import me.ankitgrai.kaizen.ui.components.rememberToday
import me.ankitgrai.kaizen.ui.design.BackTopBar
import me.ankitgrai.kaizen.ui.design.BarChartStyle
import me.ankitgrai.kaizen.ui.design.BarEntry
import me.ankitgrai.kaizen.ui.design.CenteredProgress
import me.ankitgrai.kaizen.ui.design.SelectableBarChart
import me.ankitgrai.kaizen.ui.design.UsageDetailCard
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.viewmodel.AppDetailsUiState
import me.ankitgrai.kaizen.viewmodel.AppHoursUiState
import me.ankitgrai.kaizen.viewmodel.UsageUiState
import me.ankitgrai.kaizen.viewmodel.UsageViewModel

@Composable
fun AppDetailsScreen(
    packageName: String,
    onBack: () -> Unit,
    usageViewModel: UsageViewModel = viewModel(),
) {
    val uiState by usageViewModel.uiState.collectAsStateWithLifecycle()
    val detailsState by usageViewModel.appDetailsState.collectAsStateWithLifecycle()
    val hoursState by usageViewModel.appHoursState.collectAsStateWithLifecycle()
    val categories by usageViewModel.categories.collectAsStateWithLifecycle()
    val overrides by usageViewModel.categoryOverrides.collectAsStateWithLifecycle()
    val hasCustomOverride = overrides.containsKey(packageName)

    LaunchedEffect(packageName) {
        usageViewModel.loadAppDetails(packageName)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        usageViewModel.refresh()
        usageViewModel.loadAppDetails(packageName)
    }

    AppDetailsContent(
        packageName = packageName,
        onBack = onBack,
        uiState = uiState,
        detailsState = detailsState,
        hoursState = hoursState,
        onLoadHours = { date -> usageViewModel.loadAppHours(packageName, date) },
        availableCategories = categories,
        hasCustomOverride = hasCustomOverride,
        onAssignCategory = { category -> usageViewModel.setAppCategory(packageName, category) },
        onResetCategory = { usageViewModel.resetAppCategory(packageName) },
        onCreateCategory = { name, onResult -> usageViewModel.addCategory(name, onResult) },
    )
}

@Composable
fun AppDetailsContent(
    packageName: String,
    onBack: () -> Unit,
    uiState: UsageUiState,
    detailsState: AppDetailsUiState,
    hoursState: AppHoursUiState = AppHoursUiState(),
    onLoadHours: (LocalDate) -> Unit = {},
    availableCategories: List<String> = emptyList(),
    hasCustomOverride: Boolean = false,
    onAssignCategory: (String) -> Unit = {},
    onResetCategory: () -> Unit = {},
    onCreateCategory: (String, (Result<Unit>) -> Unit) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val app = uiState.installedApps.firstOrNull { it.packageName == packageName }
    val todayUsage = app?.totalUsageMillis ?: 0L
    val totalUsage = uiState.totalUsageMillis
    val percentage = if (totalUsage > 0L) {
        todayUsage.toFloat() / totalUsage * 100f
    } else {
        0f
    }
    val today = rememberToday()
    val pager = rememberPeriodPagerState(today, key = packageName)
    var selectedHour by remember(packageName, pager.periodDate) {
        mutableIntStateOf(if (pager.periodDate == today) LocalTime.now().hour else -1)
    }
    LaunchedEffect(packageName, pager.period, pager.periodDate) {
        if (pager.period == UsagePeriod.DAY) onLoadHours(pager.periodDate)
    }
    LaunchedEffect(
        pager.period,
        pager.periodDate,
        hoursState.packageName,
        hoursState.date,
        hoursState.available,
        hoursState.hours,
    ) {
        if (pager.period != UsagePeriod.DAY) return@LaunchedEffect
        if (hoursState.packageName != packageName || hoursState.date != pager.periodDate) return@LaunchedEffect
        if (!hoursState.available || hoursState.isLoading || selectedHour >= 0) return@LaunchedEffect
        selectedHour = hoursState.hours.maxByOrNull { it.totalUsageMillis }?.hour ?: 0
    }
    val chartDays = appHistoryDays(
        dates = chartDates(pager.period, pager.periodDate),
        history = detailsState.history,
        today = today,
        todayUsage = todayUsage,
    )
    val selectedDay = chartDays.firstOrNull { it.date == pager.selectedDate }
        ?: chartDays.lastOrNull { !it.date.isAfter(today) }
    val recordedDays = chartDays.filter { it.recorded }
    val periodTotal = recordedDays.sumOf { it.millis }
    val periodAverage = if (recordedDays.isEmpty()) 0L else periodTotal / recordedDays.size
    val loadingEmpty = detailsState.isLoading && detailsState.history.isEmpty()

    var showSelectCategoryDialog by remember { mutableStateOf(false) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var createCategoryError by remember { mutableStateOf<String?>(null) }

    if (showSelectCategoryDialog) {
        SelectCategoryDialog(
            appName = app?.name ?: packageName,
            currentCategory = app?.category ?: "Other",
            availableCategories = availableCategories,
            hasCustomOverride = hasCustomOverride,
            onCategorySelected = { category ->
                onAssignCategory(category)
                showSelectCategoryDialog = false
            },
            onResetToDefault = {
                onResetCategory()
                showSelectCategoryDialog = false
            },
            onCreateCategoryClick = {
                showSelectCategoryDialog = false
                createCategoryError = null
                showCreateCategoryDialog = true
            },
            onDismiss = { showSelectCategoryDialog = false }
        )
    }

    if (showCreateCategoryDialog) {
        CreateCategoryDialog(
            errorMessage = createCategoryError,
            onDismiss = {
                showCreateCategoryDialog = false
                createCategoryError = null
            },
            onConfirm = { name ->
                onCreateCategory(name) { result ->
                    result.fold(
                        onSuccess = {
                            onAssignCategory(name)
                            showCreateCategoryDialog = false
                            createCategoryError = null
                        },
                        onFailure = { error ->
                            createCategoryError = error.message ?: "Failed to create category"
                        }
                    )
                }
            }
        )
    }

    Scaffold(
        topBar = {
            BackTopBar(
                title = app?.name?.let { "$it details" } ?: "App details",
                onBack = onBack,
                useDefaultColors = true,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AppIcon(
                    packageName = packageName,
                    initials = app?.initials ?: "?",
                    color = app?.color ?: MaterialTheme.colorScheme.primary,
                    size = 60.dp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = app?.name ?: packageName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .roundedClickable(RoundedCornerShape(8.dp)) {
                                showSelectCategoryDialog = true
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = app?.category ?: "Application",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit Category",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Today's Usage",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = formatDuration(todayUsage),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${percentage.toInt()}% of your total app usage",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            PeriodControls(
                state = pager,
                today = today,
                locale = locale,
                summary = {
                    PeriodSummaryCard(
                        period = pager.period,
                        totalMillis = periodTotal,
                        averageMillis = periodAverage,
                        recordedEmpty = recordedDays.isEmpty(),
                        loading = loadingEmpty,
                        error = detailsState.error,
                    )
                },
            )
            if (pager.period == UsagePeriod.DAY) {
                AppHourChart(
                    date = pager.periodDate,
                    today = today,
                    hoursState = hoursState,
                    packageName = packageName,
                    selectedHour = selectedHour,
                    onHourSelected = { selectedHour = it },
                )
            } else {
                AppHistoryChart(
                    days = chartDays,
                    period = pager.period,
                    selectedDay = selectedDay,
                    today = today,
                    loading = loadingEmpty,
                    error = detailsState.error,
                    onDaySelected = { pager.selectDate(it) },
                )
            }
            Button(
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        "package:$packageName".toUri(),
                    )
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("App info")
            }
        }
    }
}

private data class AppHistoryDay(
    val date: LocalDate,
    val millis: Long,
    val recorded: Boolean,
)

private fun appHistoryDays(
    dates: List<LocalDate>,
    history: List<DailyAppUsage>,
    today: LocalDate,
    todayUsage: Long,
): List<AppHistoryDay> {
    val byDate = history.associateBy { it.date }
    return dates.map { date ->
        val stored = byDate[date]
        val recorded = !date.isAfter(today) && (date == today || stored != null)
        val millis = when {
            date.isAfter(today) -> 0L
            date == today -> todayUsage
            stored != null -> stored.totalTimeInForeground
            else -> 0L
        }
        AppHistoryDay(date, millis, recorded)
    }
}

@Composable
private fun AppHourChart(
    date: LocalDate,
    today: LocalDate,
    hoursState: AppHoursUiState,
    packageName: String,
    selectedHour: Int,
    onHourSelected: (Int) -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val ready = hoursState.packageName == packageName &&
        hoursState.date == date &&
        !hoursState.isLoading
    val byHour = hoursState.hours.associate { it.hour to it.totalUsageMillis }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chartSurfaceColor())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Usage by hour",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        when {
            !ready -> CenteredProgress(height = 150.dp)
            !hoursState.available -> Text(
                text = "Hourly usage isn't available for this day.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> {
                HourlyUsageChart(
                    date = date,
                    usageByHour = byHour,
                    selectedHour = selectedHour,
                    today = today,
                    onHourSelected = onHourSelected,
                )
                if (selectedHour in 0..23) {
                    val recorded = !isFutureHour(date, selectedHour, today)
                    HourUsageDetail(
                        hour = selectedHour,
                        usageMillis = byHour[selectedHour] ?: 0L,
                        recorded = recorded,
                        locale = locale,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppHistoryChart(
    days: List<AppHistoryDay>,
    period: UsagePeriod,
    selectedDay: AppHistoryDay?,
    today: LocalDate,
    loading: Boolean,
    error: String?,
    onDaySelected: (LocalDate) -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chartSurfaceColor())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = if (period == UsagePeriod.MONTH) "Usage by day" else "Daily screen time",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        when {
            loading -> CenteredProgress(height = 150.dp)
            error != null && days.none { it.recorded } -> Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
            )
            else -> {
                SelectableBarChart(
                    entries = days.map { day ->
                        val selected = day.date == selectedDay?.date
                        BarEntry(
                            id = day.date.toString(),
                            label = appBarLabel(day.date, period, selected, locale),
                            value = day.millis.toFloat(),
                            showBar = day.recorded,
                            clickable = !day.date.isAfter(today),
                            contentDescription = "${day.date.formatWeekdayDate(locale)}, ${
                                if (day.recorded) formatDuration(day.millis) else "No usage data"
                            }",
                        )
                    },
                    selectedId = selectedDay?.date?.toString(),
                    onSelected = { onDaySelected(LocalDate.parse(it)) },
                    style = BarChartStyle.HistoryDays,
                )
                val day = selectedDay ?: return@Column
                UsageDetailCard(
                    title = day.date.formatWeekdayDate(locale),
                    subtitle = appDaySubtitle(day, today),
                    value = if (day.recorded) formatDuration(day.millis) else "—",
                )
            }
        }
    }
}

private fun appDaySubtitle(day: AppHistoryDay, today: LocalDate): String = when {
    !day.recorded -> "No usage data saved"
    day.date == today -> "Today's screen time"
    else -> "Screen time"
}

private fun appBarLabel(
    date: LocalDate,
    period: UsagePeriod,
    selected: Boolean,
    locale: java.util.Locale,
): String = when (period) {
    UsagePeriod.DAY -> date.formatShortDayMonth(locale)
    UsagePeriod.WEEK -> date.formatWeekdayShort(locale)
    UsagePeriod.MONTH -> if (date.dayOfMonth % 5 == 0 || selected) {
        date.dayOfMonth.toString()
    } else {
        ""
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@Preview(showBackground = true)
@Composable
private fun AppDetailsScreenPreview() {
    KaizenTheme(darkTheme = true) {
        AppDetailsContent(
            packageName = "com.google.android.youtube",
            onBack = {},
            uiState = UsageUiState(
                isLoading = false,
                hasUsageAccess = true,
                installedApps = listOf(
                    AppUsage(
                        name = "YouTube",
                        category = "Entertainment",
                        duration = "1h 42m",
                        initials = "YT",
                        color = Color(0xFFFF8178),
                        usageProgress = 0.35f,
                        packageName = "com.google.android.youtube",
                        totalUsageMillis = 6_120_000L,
                    ),
                ),
                totalUsageMillis = 18_000_000L,
            ),
            detailsState = AppDetailsUiState(
                isLoading = false,
                history = listOf(
                    DailyAppUsage(
                        date = LocalDate.now(),
                        packageName = "com.google.android.youtube",
                        totalTimeInForeground = 6_120_000L,
                    ),
                ),
            ),
        )
    }
}
