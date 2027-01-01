package me.ankitgrai.kaizen.ui.screens

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.data.localizedMessage
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ankitgrai.kaizen.alerts.GoalAlertScheduler
import me.ankitgrai.kaizen.alerts.hasNotificationPermission
import me.ankitgrai.kaizen.data.backup.BackupRepository
import me.ankitgrai.kaizen.data.reel.ReelAppChoice
import me.ankitgrai.kaizen.data.reel.ReelApps
import me.ankitgrai.kaizen.data.reel.ReelSetup
import me.ankitgrai.kaizen.settings.GoalSettings
import me.ankitgrai.kaizen.settings.GraphSettings
import me.ankitgrai.kaizen.settings.GraphStyle
import me.ankitgrai.kaizen.settings.LocalGoalSettings
import me.ankitgrai.kaizen.settings.LocalGraphSettings
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.ui.design.BackTopBar
import me.ankitgrai.kaizen.ui.settings.BackupDialog
import me.ankitgrai.kaizen.ui.settings.BackupDialogState
import me.ankitgrai.kaizen.ui.settings.ScreenTimeTargetDialog
import me.ankitgrai.kaizen.ui.settings.SettingsSearchField
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.ui.theme.LocalThemeSettings
import me.ankitgrai.kaizen.ui.theme.ThemeSettings
import me.ankitgrai.kaizen.viewmodel.UsageViewModel
import me.ankitgrai.kaizen.widget.WidgetSettings
import me.ankitgrai.kaizen.widget.WidgetUpdater

enum class SettingsPage {
    Menu,
    ScreenTime,
    CategoryGoals,
    Alerts,
    Reels,
    Appearance,
    Graph,
    Widgets,
    Backup,
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    page: SettingsPage = SettingsPage.Menu,
    onOpenPage: (SettingsPage) -> Unit = {},
    onManageCategories: () -> Unit = {},
    usageViewModel: UsageViewModel = viewModel(),
) {
    val settings = LocalThemeSettings.current ?: return
    val screenTime = LocalScreenTimeSettings.current
    val graphSettings = LocalGraphSettings.current
    val goalSettings = LocalGoalSettings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var query by rememberSaveable { mutableStateOf("") }
    var showTargetDialog by remember { mutableStateOf(false) }
    var widgetOpacity by remember { mutableIntStateOf(WidgetSettings.readOpacityPercent(context)) }
    var serviceOn by remember { mutableStateOf(ReelSetup.isEnabled(context)) }
    var reelChoices by remember { mutableStateOf<List<ReelAppChoice>>(emptyList()) }
    var backupDialog by remember { mutableStateOf<BackupDialogState?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    var notificationPermissionGranted by remember {
        mutableStateOf(hasNotificationPermission(context))
    }
    var pendingAlertsEnable by remember { mutableStateOf(false) }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    val backupRepository = remember(context) { BackupRepository(context) }

    val categories by usageViewModel.categories.collectAsStateWithLifecycle()
    val customCategories by usageViewModel.customCategories.collectAsStateWithLifecycle()
    val usageUiState by usageViewModel.uiState.collectAsStateWithLifecycle()
    val reelCountsToday by usageViewModel.reelCountsToday.collectAsStateWithLifecycle()
    val categoryUsage = remember(usageUiState.apps) {
        usageUiState.apps
            .groupBy { it.category }
            .mapValues { (_, apps) -> apps.sumOf { it.totalUsageMillis } }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationPermissionGranted = hasNotificationPermission(context)
        if (granted && pendingAlertsEnable) {
            goalSettings?.selectAlertsEnabled(true)
            GoalAlertScheduler.sync(context)
        } else if (!granted) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.settings_notifications_off_snackbar),
                    actionLabel = context.getString(R.string.settings_open_system_settings),
                )
                if (result == SnackbarResult.ActionPerformed) {
                    openNotificationSettings(context)
                }
            }
        }
        pendingAlertsEnable = false
    }
    val requestNotificationPermission = {
        if (hasNotificationPermission(context)) {
            notificationPermissionGranted = true
        } else {
            val activity = context.findActivity()
            val rationale = activity != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
            if (permissionRequested && !rationale) {
                openNotificationSettings(context)
            } else {
                permissionRequested = true
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                backupBusy = true
                try {
                    val backup = backupRepository.exportTo(uri)
                    backupDialog = BackupDialogState.ExportSuccess(backup.summary)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    backupDialog = BackupDialogState.Error(
                        title = context.getString(R.string.settings_error_export_backup_title),
                        message = error.localizedMessage(
                            context,
                            R.string.settings_error_export_backup_message,
                        ),
                    )
                } finally {
                    backupBusy = false
                }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                backupBusy = true
                try {
                    val summary = backupRepository.exportCsvTo(uri)
                    backupDialog = BackupDialogState.CsvExportSuccess(summary)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    backupDialog = BackupDialogState.Error(
                        title = context.getString(R.string.settings_error_export_csv_title),
                        message = error.localizedMessage(
                            context,
                            R.string.settings_error_export_csv_message,
                        ),
                    )
                } finally {
                    backupBusy = false
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                backupBusy = true
                try {
                    val backup = backupRepository.readFrom(uri)
                    backupDialog = BackupDialogState.ImportConfirm(backup)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    backupDialog = BackupDialogState.Error(
                        title = context.getString(R.string.settings_error_import_backup_title),
                        message = error.localizedMessage(
                            context,
                            R.string.settings_error_import_backup_message,
                        ),
                    )
                } finally {
                    backupBusy = false
                }
            }
        }
    }

    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    LaunchedEffect(lifecycleState) {
        if (lifecycleState != Lifecycle.State.RESUMED) return@LaunchedEffect
        serviceOn = ReelSetup.isEnabled(context)
        val notificationsAllowed = hasNotificationPermission(context)
        notificationPermissionGranted = notificationsAllowed
        if (pendingAlertsEnable) {
            if (notificationsAllowed) {
                goalSettings?.selectAlertsEnabled(true)
                GoalAlertScheduler.sync(context)
            }
            pendingAlertsEnable = false
        }
        usageViewModel.refresh()
        val choices = withContext(Dispatchers.IO) {
            ReelApps.installedChoices(context)
        }
        reelChoices = choices
        screenTime?.syncReelApps(choices.map { it.packageName }.toSet())
        usageViewModel.refreshReel(screenTime?.reelApps ?: emptySet())
    }

    val title = when (page) {
        SettingsPage.Menu -> stringResource(R.string.settings_title)
        SettingsPage.ScreenTime -> stringResource(R.string.settings_screen_time)
        SettingsPage.CategoryGoals -> stringResource(R.string.settings_category_goals)
        SettingsPage.Alerts -> stringResource(R.string.settings_alerts)
        SettingsPage.Reels -> stringResource(R.string.settings_reel_counter)
        SettingsPage.Appearance -> stringResource(R.string.settings_appearance)
        SettingsPage.Graph -> stringResource(R.string.settings_graph)
        SettingsPage.Widgets -> stringResource(R.string.settings_widgets)
        SettingsPage.Backup -> stringResource(R.string.settings_backup)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            BackTopBar(
                title = title,
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
            ) {
                if (page == SettingsPage.Menu) {
                    SettingsSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        hint = stringResource(R.string.search_settings),
                    )
                }
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    when (page) {
                        SettingsPage.Menu -> SettingsMenuPage(
                            query = query,
                            screenTime = screenTime,
                            serviceOn = serviceOn,
                            themeLabel = settings.themeId.label,
                            modeLabel = stringResource(settings.mode.labelRes),
                            graphStyle = graphSettings?.style ?: GraphStyle.Line,
                            widgetOpacity = widgetOpacity,
                            categoryGoalCount = goalSettings?.categoryGoals?.size ?: 0,
                            alertsEnabled = goalSettings?.alertsEnabled ?: false,
                            notificationPermissionGranted = notificationPermissionGranted,
                            onOpen = onOpenPage,
                        )
                        SettingsPage.ScreenTime -> ScreenTimePage(
                            query = query,
                            minutes = screenTime?.targetMinutes,
                            customCount = customCategories.size,
                            totalCount = categories.size,
                            onTarget = { showTargetDialog = true },
                            onManageCategories = onManageCategories,
                            hasUsageAccess = usageUiState.hasUsageAccess,
                            onOpenUsageAccess = { usageViewModel.openUsageAccessSettings() },
                        )
                        SettingsPage.CategoryGoals -> CategoryGoalsPage(
                            query = query,
                            categories = categories,
                            goals = goalSettings?.categoryGoals ?: emptyMap(),
                            todayUsage = categoryUsage,
                            onSetGoal = { category, minutes ->
                                goalSettings?.setCategoryGoal(category, minutes)
                                GoalAlertScheduler.checkNow(context)
                            },
                            onRemoveGoal = { category ->
                                val previousGoal = goalSettings?.categoryGoals?.get(category)
                                goalSettings?.removeCategoryGoal(category)
                                GoalAlertScheduler.checkNow(context)
                                if (previousGoal != null) {
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = context.getString(
                                                R.string.settings_category_goal_removed_snackbar,
                                                category,
                                            ),
                                            actionLabel = context.getString(R.string.action_undo),
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            goalSettings?.setCategoryGoal(category, previousGoal)
                                            GoalAlertScheduler.checkNow(context)
                                        }
                                    }
                                }
                            },
                        )
                        SettingsPage.Alerts -> AlertsPage(
                            query = query,
                            alertsEnabled = goalSettings?.alertsEnabled ?: false,
                            screenTimeAlert = goalSettings?.screenTimeAlert ?: true,
                            categoryAlert = goalSettings?.categoryAlert ?: true,
                            reelAlert = goalSettings?.reelAlert ?: true,
                            reelTargetSwipes = goalSettings?.reelTargetSwipes
                                ?: GoalSettings.DEFAULT_REEL_TARGET,
                            targetMinutes = screenTime?.targetMinutes
                                ?: ScreenTimeSettings.DEFAULT_TARGET_MINUTES,
                            hasNotificationPermission = notificationPermissionGranted,
                            onAlertsEnabled = { enabled ->
                                if (!enabled) {
                                    goalSettings?.selectAlertsEnabled(false)
                                    GoalAlertScheduler.sync(context)
                                } else if (hasNotificationPermission(context)) {
                                    goalSettings?.selectAlertsEnabled(true)
                                    GoalAlertScheduler.sync(context)
                                } else {
                                    pendingAlertsEnable = true
                                    requestNotificationPermission()
                                }
                            },
                            onScreenTimeAlert = { enabled ->
                                goalSettings?.selectScreenTimeAlert(enabled)
                                GoalAlertScheduler.checkNow(context)
                            },
                            onCategoryAlert = { enabled ->
                                goalSettings?.selectCategoryAlert(enabled)
                                GoalAlertScheduler.checkNow(context)
                            },
                            onReelAlert = { enabled ->
                                goalSettings?.selectReelAlert(enabled)
                                GoalAlertScheduler.checkNow(context)
                            },
                            onReelTargetChange = { swipes ->
                                goalSettings?.selectReelTargetSwipes(swipes)
                            },
                            onReelTargetChangeFinished = {
                                GoalAlertScheduler.checkNow(context)
                            },
                            onRequestPermission = {
                                pendingAlertsEnable = false
                                requestNotificationPermission()
                            },
                        )
                        SettingsPage.Reels -> ReelPage(
                            query = query,
                            serviceOn = serviceOn,
                            choices = reelChoices,
                            enabled = screenTime?.reelApps ?: emptySet(),
                            onOpenAccessibility = { ReelSetup.openAccessibilitySettings(context) },
                            onOpenAppInfo = { ReelSetup.openAppInfoSettings(context) },
                            onOpenBattery = { ReelSetup.openBatterySettings(context) },
                            onCheckedChange = { packageName, enabled ->
                                val installed = reelChoices.map { it.packageName }.toSet()
                                val base = screenTime?.reelApps?.filter { it in installed }?.toSet()
                                    ?: emptySet()
                                screenTime?.selectReelApps(
                                    if (enabled) base + packageName else base - packageName,
                                )
                            },
                        )
                        SettingsPage.Appearance -> AppearancePage(
                            query = query,
                            themeId = settings.themeId,
                            mode = settings.mode,
                            oled = settings.oled,
                            onTheme = settings::selectTheme,
                            onMode = settings::selectMode,
                            onOled = settings::selectOled,
                        )
                        SettingsPage.Graph -> GraphPage(
                            query = query,
                            style = graphSettings?.style ?: GraphStyle.Line,
                            onStyle = { style -> graphSettings?.selectStyle(style) },
                        )
                        SettingsPage.Widgets -> WidgetsPage(
                            query = query,
                            percent = widgetOpacity,
                            onPercentChange = { percent ->
                                widgetOpacity = percent
                                WidgetSettings.writeOpacityPercent(context, percent)
                                WidgetUpdater.publishAppearance(context)
                            },
                            todayUsageMillis = usageUiState.totalUsageMillis,
                            targetMinutes = screenTime?.targetMinutes
                                ?: ScreenTimeSettings.DEFAULT_TARGET_MINUTES,
                            countingEnabled = serviceOn,
                            reelsToday = reelCountsToday.sumOf { it.count },
                        )
                        SettingsPage.Backup -> BackupPage(
                            query = query,
                            busy = backupBusy,
                            onExport = {
                                exportLauncher.launch("kaizen-backup-${LocalDate.now()}.json")
                            },
                            onExportCsv = {
                                csvExportLauncher.launch("kaizen-csv-${LocalDate.now()}.zip")
                            },
                            onImport = {
                                importLauncher.launch(arrayOf("*/*"))
                            },
                        )
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }

    backupDialog?.let { dialog ->
        BackupDialog(
            state = dialog,
            onDismiss = { backupDialog = null },
            onConfirmImport = {
                val pending = (dialog as? BackupDialogState.ImportConfirm)?.backup
                if (pending != null) {
                    backupDialog = null
                    scope.launch {
                        backupBusy = true
                        try {
                            backupRepository.importBackup(pending)
                            settings.syncFromStore()
                            screenTime?.syncFromStore()
                            graphSettings?.syncFromStore()
                            goalSettings?.syncFromStore()
                            notificationPermissionGranted = hasNotificationPermission(context)
                            widgetOpacity = WidgetSettings.readOpacityPercent(context)
                            WidgetUpdater.publishAppearance(context)
                            WidgetUpdater.publish(context)
                            GoalAlertScheduler.sync(context)
                            usageViewModel.refreshAll()
                            backupDialog = BackupDialogState.ImportSuccess(pending.summary)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            backupDialog = BackupDialogState.Error(
                                title = context.getString(R.string.settings_error_import_backup_title),
                                message = error.localizedMessage(
                                    context,
                                    R.string.settings_error_import_apply_message,
                                ),
                            )
                        } finally {
                            backupBusy = false
                        }
                    }
                }
            },
        )
    }

    if (showTargetDialog && screenTime != null) {
        ScreenTimeTargetDialog(
            initialMinutes = screenTime.targetMinutes,
            onDismiss = { showTargetDialog = false },
            onConfirm = { minutes ->
                screenTime.selectTargetMinutes(minutes)
                showTargetDialog = false
                GoalAlertScheduler.sync(context)
                scope.launch { WidgetUpdater.update(context) }
            },
        )
    }
}

private fun openNotificationSettings(context: Context) {
    runCatching {
        val intent = Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        val fallback = Intent(
            AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.parse("package:${context.packageName}"),
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(fallback) }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@RequiresApi(Build.VERSION_CODES.S)
@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    val context = LocalContext.current
    val themeSettings = remember { ThemeSettings(context) }
    val screenTimeSettings = remember { ScreenTimeSettings(context) }
    val graphSettings = remember { GraphSettings(context) }
    val goalSettings = remember { GoalSettings(context) }
    CompositionLocalProvider(
        LocalThemeSettings provides themeSettings,
        LocalScreenTimeSettings provides screenTimeSettings,
        LocalGraphSettings provides graphSettings,
        LocalGoalSettings provides goalSettings,
    ) {
        KaizenTheme(dynamicColor = false) {
            SettingsScreen(onBack = {})
        }
    }
}
