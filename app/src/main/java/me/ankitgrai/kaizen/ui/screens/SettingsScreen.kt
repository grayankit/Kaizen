package me.ankitgrai.kaizen.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import me.ankitgrai.kaizen.data.backup.BackupRepository
import me.ankitgrai.kaizen.data.reel.ReelAppChoice
import me.ankitgrai.kaizen.data.reel.ReelApps
import me.ankitgrai.kaizen.data.reel.ReelSetup
import me.ankitgrai.kaizen.settings.GraphSettings
import me.ankitgrai.kaizen.settings.GraphStyle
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var showTargetDialog by remember { mutableStateOf(false) }
    var widgetOpacity by remember { mutableIntStateOf(WidgetSettings.readOpacityPercent(context)) }
    var serviceOn by remember { mutableStateOf(ReelSetup.isEnabled(context)) }
    var reelChoices by remember { mutableStateOf<List<ReelAppChoice>>(emptyList()) }
    var backupDialog by remember { mutableStateOf<BackupDialogState?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    val backupRepository = remember(context) { BackupRepository(context) }

    val categories by usageViewModel.categories.collectAsStateWithLifecycle()
    val customCategories by usageViewModel.customCategories.collectAsStateWithLifecycle()
    val usageUiState by usageViewModel.uiState.collectAsStateWithLifecycle()
    val reelCountsToday by usageViewModel.reelCountsToday.collectAsStateWithLifecycle()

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
                        title = "Couldn't export backup",
                        message = error.message ?: "Unable to write the backup file.",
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
                        title = "Couldn't import backup",
                        message = error.message ?: "The selected file isn't a valid Kaizen backup.",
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
        usageViewModel.refresh()
        val choices = withContext(Dispatchers.IO) {
            ReelApps.installedChoices(context)
        }
        reelChoices = choices
        screenTime?.syncReelApps(choices.map { it.packageName }.toSet())
        usageViewModel.refreshReel(screenTime?.reelApps ?: emptySet())
    }

    val title = when (page) {
        SettingsPage.Menu -> "Settings"
        SettingsPage.ScreenTime -> "Screen time"
        SettingsPage.Reels -> "Reel counter"
        SettingsPage.Appearance -> "Appearance"
        SettingsPage.Graph -> "Graph"
        SettingsPage.Widgets -> "Widgets"
        SettingsPage.Backup -> "Backup & restore"
    }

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
                    hint = "Search settings",
                )
            }
            Column(modifier = Modifier.padding(top = 16.dp)) {
                when (page) {
                    SettingsPage.Menu -> SettingsMenuPage(
                        query = query,
                        screenTime = screenTime,
                        serviceOn = serviceOn,
                        themeLabel = settings.themeId.label,
                        modeLabel = settings.mode.label,
                        graphStyle = graphSettings?.style ?: GraphStyle.Line,
                        widgetOpacity = widgetOpacity,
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
                        onImport = {
                            importLauncher.launch(arrayOf("*/*"))
                        },
                    )
                }
            }
        }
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
                            widgetOpacity = WidgetSettings.readOpacityPercent(context)
                            WidgetUpdater.publishAppearance(context)
                            WidgetUpdater.publish(context)
                            usageViewModel.refreshAll()
                            backupDialog = BackupDialogState.ImportSuccess(pending.summary)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            backupDialog = BackupDialogState.Error(
                                title = "Couldn't import backup",
                                message = error.message ?: "Unable to import the backup file.",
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
                scope.launch { WidgetUpdater.update(context) }
            },
        )
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    val context = LocalContext.current
    val themeSettings = remember { ThemeSettings(context) }
    val screenTimeSettings = remember { ScreenTimeSettings(context) }
    val graphSettings = remember { GraphSettings(context) }
    CompositionLocalProvider(
        LocalThemeSettings provides themeSettings,
        LocalScreenTimeSettings provides screenTimeSettings,
        LocalGraphSettings provides graphSettings,
    ) {
        KaizenTheme(dynamicColor = false) {
            SettingsScreen(onBack = {})
        }
    }
}
