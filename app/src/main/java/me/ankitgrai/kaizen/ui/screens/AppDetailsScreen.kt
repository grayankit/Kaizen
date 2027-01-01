package me.ankitgrai.kaizen.ui.screens

import me.ankitgrai.kaizen.ui.categoryDisplayName
import me.ankitgrai.kaizen.data.localizedMessage
import me.ankitgrai.kaizen.ui.durationText
import me.ankitgrai.kaizen.ui.goalDurationText
import me.ankitgrai.kaizen.ui.screenTimeTargetText
import me.ankitgrai.kaizen.ui.usageDurationText
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import me.ankitgrai.kaizen.ui.components.CreateCategoryDialog
import me.ankitgrai.kaizen.ui.components.SelectCategoryDialog
import me.ankitgrai.kaizen.ui.components.roundedClickable
import me.ankitgrai.kaizen.ui.design.UsageAccessPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.launch
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.data.usage.DailyAppUsage
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.categorizeApp
import me.ankitgrai.kaizen.domain.chartDates
import me.ankitgrai.kaizen.domain.isFutureHour
import me.ankitgrai.kaizen.domain.formatShortDayMonth
import me.ankitgrai.kaizen.domain.formatWeekdayDate
import me.ankitgrai.kaizen.domain.formatWeekdayShort
import me.ankitgrai.kaizen.settings.LocalGoalSettings
import me.ankitgrai.kaizen.settings.snapGoalMinutes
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
import me.ankitgrai.kaizen.ui.design.CenteredProgress
import me.ankitgrai.kaizen.ui.design.LineChartStyle
import me.ankitgrai.kaizen.ui.design.LineEntry
import me.ankitgrai.kaizen.ui.design.SelectableUsageChart
import me.ankitgrai.kaizen.ui.design.UsageDetailCard
import me.ankitgrai.kaizen.ui.settings.AppGoalDialog
import me.ankitgrai.kaizen.ui.theme.CHART_MIN_NON_TEXT_CONTRAST
import me.ankitgrai.kaizen.ui.theme.CHART_SELECTED_CONTRAST
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.ui.theme.chartUsageTrackColor
import me.ankitgrai.kaizen.ui.theme.ensureContrast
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
    val goalSettings = LocalGoalSettings.current
    val hasCustomOverride = overrides.containsKey(packageName)

    LaunchedEffect(packageName) {
        usageViewModel.loadAppDetails(packageName)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        usageViewModel.refresh()
        usageViewModel.loadAppDetails(packageName)
    }

    if (!uiState.hasUsageAccess && !uiState.isLoading) {
        Scaffold(
            topBar = {
                BackTopBar(
                    title = stringResource(R.string.app_details_title),
                    onBack = onBack,
                    useDefaultColors = true,
                )
            },
        ) { innerPadding ->
            UsageAccessPrompt(
                onGrantAccess = { usageViewModel.openUsageAccessSettings() },
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }
        return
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
        onRetryDetails = { usageViewModel.loadAppDetails(packageName) },
        appGoalMinutes = goalSettings?.appGoals?.get(packageName),
        onSetAppGoal = { minutes -> goalSettings?.setAppGoal(packageName, minutes) },
        onRemoveAppGoal = { goalSettings?.removeAppGoal(packageName) },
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
    onRetryDetails: () -> Unit = {},
    appGoalMinutes: Int? = null,
    onSetAppGoal: (Int) -> Unit = {},
    onRemoveAppGoal: () -> Unit = {},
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showSelectCategoryDialog by remember { mutableStateOf(false) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var showAppGoalDialog by remember(packageName) { mutableStateOf(false) }
    var createCategoryError by remember { mutableStateOf<String?>(null) }
    var pendingCategoryAssignment by remember { mutableStateOf<PendingAppCategoryAssignment?>(null) }

    if (showSelectCategoryDialog) {
        SelectCategoryDialog(
            appName = app?.name ?: packageName,
            currentCategory = app?.category ?: "Other",
            availableCategories = availableCategories,
            hasCustomOverride = hasCustomOverride,
            defaultCategory = categorizeApp(packageName, app?.name ?: packageName),
            onCategorySelected = { category ->
                val previousCategory = app?.category ?: category
                val hadOverride = hasCustomOverride
                onAssignCategory(category)
                showSelectCategoryDialog = false
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(
                            R.string.snackbar_moved_to,
                            context.categoryDisplayName(category),
                        ),
                        actionLabel = context.getString(R.string.action_undo),
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        if (hadOverride) {
                            onAssignCategory(previousCategory)
                        } else {
                            onResetCategory()
                        }
                    }
                }
            },
            onResetToDefault = {
                val previousCategory = app?.category ?: "Other"
                val hadOverride = hasCustomOverride
                onResetCategory()
                showSelectCategoryDialog = false
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_category_reset),
                        actionLabel = context.getString(R.string.action_undo),
                    )
                    if (result == SnackbarResult.ActionPerformed && hadOverride) {
                        onAssignCategory(previousCategory)
                    }
                }
            },
            onCreateCategoryClick = {
                pendingCategoryAssignment = PendingAppCategoryAssignment(
                    previousCategory = app?.category ?: "Other",
                    hadOverride = hasCustomOverride,
                )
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
            onInputChange = { createCategoryError = null },
            onDismiss = {
                showCreateCategoryDialog = false
                createCategoryError = null
                pendingCategoryAssignment = null
            },
            onConfirm = { name ->
                onCreateCategory(name) { result ->
                    result.fold(
                        onSuccess = {
                            val pending = pendingCategoryAssignment
                            onAssignCategory(name)
                            showCreateCategoryDialog = false
                            createCategoryError = null
                            pendingCategoryAssignment = null
                            if (pending != null) {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val snackbar = snackbarHostState.showSnackbar(
                                        message = context.getString(
                                            R.string.snackbar_moved_to,
                                            context.categoryDisplayName(name),
                                        ),
                                        actionLabel = context.getString(R.string.action_undo),
                                    )
                                    if (snackbar == SnackbarResult.ActionPerformed) {
                                        if (pending.hadOverride) {
                                            onAssignCategory(pending.previousCategory)
                                        } else {
                                            onResetCategory()
                                        }
                                    }
                                }
                            }
                        },
                        onFailure = { error ->
                            createCategoryError = error.localizedMessage(
                                context,
                                R.string.error_create_category,
                            )
                        }
                    )
                }
            }
        )
    }

    if (showAppGoalDialog) {
        AppGoalDialog(
            appName = app?.name ?: packageName,
            currentGoalMinutes = appGoalMinutes,
            usedMillis = todayUsage,
            onDismiss = { showAppGoalDialog = false },
            onSave = { minutes ->
                onSetAppGoal(snapGoalMinutes(minutes))
                showAppGoalDialog = false
            },
            onRemove = {
                onRemoveAppGoal()
                showAppGoalDialog = false
            },
        )
    }

    Scaffold(
        topBar = {
            BackTopBar(
                title = app?.name?.let {
                    stringResource(R.string.app_details_title_named, it)
                } ?: stringResource(R.string.app_details_title),
                onBack = onBack,
                useDefaultColors = true,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                    backgroundColor = MaterialTheme.colorScheme.background,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = app?.name ?: packageName,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    val categoryLabel = app?.category?.let { categoryDisplayName(it) }
                        ?: stringResource(R.string.app_details_application)
                    val categoryDescription = stringResource(
                        R.string.app_details_change_category,
                        categoryLabel,
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .semantics {
                                role = Role.Button
                                contentDescription = categoryDescription
                            }
                            .roundedClickable(RoundedCornerShape(12.dp)) {
                                showSelectCategoryDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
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
                        text = stringResource(R.string.today_usage_heading),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = usageDurationText(todayUsage),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(
                            R.string.app_details_today_percent,
                            percentage.toInt(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            AppGoalCard(
                appName = app?.name ?: packageName,
                goalMinutes = appGoalMinutes,
                usedMillis = todayUsage,
                onEdit = { showAppGoalDialog = true },
            )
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
                        onRetry = onRetryDetails,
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
                    onRetry = { onLoadHours(pager.periodDate) },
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
                    onRetry = onRetryDetails,
                )
            }
            OutlinedButton(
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
                Text(stringResource(R.string.app_details_app_info))
            }
        }
    }
}

private data class AppHistoryDay(
    val date: LocalDate,
    val millis: Long,
    val recorded: Boolean,
)

@Composable
private fun AppGoalCard(
    appName: String,
    goalMinutes: Int?,
    usedMillis: Long,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = chartSurfaceColor()
    val scheme = MaterialTheme.colorScheme
    val track = chartUsageTrackColor(scheme)
    val goalMillis = goalMinutes?.let { it * 60_000L }
    val fraction = if (goalMillis != null && goalMillis > 0L) {
        (usedMillis.toFloat() / goalMillis).coerceIn(0f, 1f)
    } else {
        0f
    }
    val over = goalMillis != null && usedMillis >= goalMillis
    val statusColor = ensureContrast(
        if (over) scheme.tertiary else scheme.primary,
        card,
        CHART_SELECTED_CONTRAST,
    )
    val fill = ensureContrast(
        if (over) scheme.tertiary else scheme.primary,
        card,
        CHART_MIN_NON_TEXT_CONTRAST,
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = card),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_goal_title),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (goalMinutes == null) {
                        Text(
                            text = stringResource(R.string.app_goal_helper),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(
                            if (goalMinutes == null) {
                                R.string.app_goal_set
                            } else {
                                R.string.app_goal_edit
                            }
                        )
                    )
                }
            }
            if (goalMinutes != null && goalMillis != null) {
                val usedText = goalDurationText(usedMillis)
                val goalText = screenTimeTargetText(goalMinutes)
                val progressDescription = stringResource(
                    if (over) {
                        R.string.app_goal_description_reached
                    } else {
                        R.string.app_goal_description
                    },
                    appName,
                    usedText,
                    goalText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                if (over) R.string.app_goal_reached else R.string.app_goal_today
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (over) statusColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(
                                R.string.app_goal_used_of_goal,
                                usedText,
                                goalText,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(track)
                            .clearAndSetSemantics {
                                contentDescription = progressDescription
                                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(RoundedCornerShape(50))
                                .background(fill),
                        )
                    }
                }
            }
        }
    }
}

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
    onRetry: () -> Unit = {},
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
            text = stringResource(R.string.usage_by_hour),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        when {
            !ready -> CenteredProgress(height = 150.dp)
            hoursState.error != null -> Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = hoursState.error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            !hoursState.available -> Text(
                text = stringResource(R.string.hourly_data_unavailable),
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
    onRetry: () -> Unit = {},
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
            text = if (period == UsagePeriod.MONTH) {
                stringResource(R.string.usage_by_day)
            } else {
                stringResource(R.string.daily_screen_time)
            },
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        when {
            loading -> CenteredProgress(height = 150.dp)
            error != null && days.none { it.recorded } -> Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            days.none { it.millis > 0L } -> Text(
                text = if (days.none { it.recorded }) {
                    stringResource(R.string.no_usage_recorded)
                } else {
                    stringResource(R.string.no_screen_time_recorded)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> {
                SelectableUsageChart(
                    entries = days.map { day ->
                        val selected = day.date == selectedDay?.date
                        val future = day.date.isAfter(today)
                        LineEntry(
                            id = day.date.toString(),
                            label = appLineLabel(day.date, period, selected, locale),
                            value = day.millis.toFloat(),
                            available = day.recorded && !future,
                            clickable = !future,
                            contentDescription = stringResource(
                                R.string.chart_point_description,
                                day.date.formatWeekdayDate(locale),
                                if (day.recorded) {
                                    durationText(day.millis)
                                } else {
                                    stringResource(R.string.no_usage_data)
                                },
                            ),
                        )
                    },
                    selectedId = selectedDay?.date?.toString(),
                    onSelected = { onDaySelected(LocalDate.parse(it)) },
                    lineStyle = LineChartStyle.History,
                    barStyle = BarChartStyle.HistoryDays,
                )
                val day = selectedDay ?: return@Column
                UsageDetailCard(
                    title = day.date.formatWeekdayDate(locale),
                    subtitle = appDaySubtitle(day, today),
                    value = if (day.recorded) durationText(day.millis) else "—",
                )
            }
        }
    }
}

@Composable
private fun appDaySubtitle(day: AppHistoryDay, today: LocalDate): String = when {
    !day.recorded -> stringResource(R.string.no_data_saved)
    day.date == today -> stringResource(R.string.today_screen_time)
    else -> stringResource(R.string.screen_time_label)
}

private fun appLineLabel(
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

private data class PendingAppCategoryAssignment(
    val previousCategory: String,
    val hadOverride: Boolean,
)
