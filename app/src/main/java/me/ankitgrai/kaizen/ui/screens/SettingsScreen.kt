package me.ankitgrai.kaizen.ui.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import me.ankitgrai.kaizen.data.reel.ReelAppChoice
import me.ankitgrai.kaizen.data.reel.ReelApps
import me.ankitgrai.kaizen.data.reel.ReelSetup
import me.ankitgrai.kaizen.settings.LocalScreenTimeSettings
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.settings.formatScreenTimeTarget
import me.ankitgrai.kaizen.ui.components.AppIcon
import me.ankitgrai.kaizen.ui.design.BackTopBar
import me.ankitgrai.kaizen.ui.design.SelectableChip
import me.ankitgrai.kaizen.ui.settings.ScreenTimeTargetDialog
import me.ankitgrai.kaizen.ui.settings.SettingsCategoryRow
import me.ankitgrai.kaizen.ui.settings.SettingsEmptySearch
import me.ankitgrai.kaizen.ui.settings.SettingsMenuCard
import me.ankitgrai.kaizen.ui.settings.SettingsMenuDivider
import me.ankitgrai.kaizen.ui.settings.SettingsMenuHeader
import me.ankitgrai.kaizen.ui.settings.SettingsMenuRow
import me.ankitgrai.kaizen.ui.settings.SettingsMenuSwitch
import me.ankitgrai.kaizen.ui.settings.SettingsSearchField
import me.ankitgrai.kaizen.ui.settings.WidgetOpacityRow
import me.ankitgrai.kaizen.ui.theme.AppThemeId
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.ui.theme.LocalThemeSettings
import me.ankitgrai.kaizen.ui.theme.ThemeMode
import me.ankitgrai.kaizen.ui.theme.ThemeSettings
import me.ankitgrai.kaizen.viewmodel.UsageViewModel
import me.ankitgrai.kaizen.widget.WidgetSettings
import me.ankitgrai.kaizen.widget.WidgetUpdater

private enum class SettingsPage {
    Menu,
    ScreenTime,
    Reels,
    Appearance,
    Widgets,
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onManageCategories: () -> Unit = {},
    usageViewModel: UsageViewModel = viewModel(),
) {
    val settings = LocalThemeSettings.current ?: return
    val screenTime = LocalScreenTimeSettings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(SettingsPage.Menu) }
    var query by remember { mutableStateOf("") }
    var showTargetDialog by remember { mutableStateOf(false) }
    var widgetOpacity by remember { mutableIntStateOf(WidgetSettings.readOpacityPercent(context)) }
    var serviceOn by remember { mutableStateOf(ReelSetup.isEnabled(context)) }
    var reelChoices by remember { mutableStateOf(ReelApps.installedChoices(context)) }

    val categories by usageViewModel.categories.collectAsStateWithLifecycle()
    val customCategories by usageViewModel.customCategories.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        serviceOn = ReelSetup.isEnabled(context)
        val choices = ReelApps.installedChoices(context)
        reelChoices = choices
        screenTime?.syncReelApps(choices.map { it.packageName }.toSet())
    }

    val title = when (page) {
        SettingsPage.Menu -> "Settings"
        SettingsPage.ScreenTime -> "Screen time"
        SettingsPage.Reels -> "Reel counter"
        SettingsPage.Appearance -> "Appearance"
        SettingsPage.Widgets -> "Widgets"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BackTopBar(
            title = title,
            onBack = {
                if (page == SettingsPage.Menu) {
                    onBack()
                } else {
                    page = SettingsPage.Menu
                    query = ""
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            SettingsSearchField(
                query = query,
                onQueryChange = { query = it },
                hint = if (page == SettingsPage.Menu) "Search settings" else "Search $title",
            )
            Box(modifier = Modifier.padding(top = 16.dp)) {
                when (page) {
                    SettingsPage.Menu -> SettingsMenuPage(
                        query = query,
                        screenTime = screenTime,
                        serviceOn = serviceOn,
                        themeLabel = settings.themeId.label,
                        modeLabel = settings.mode.label,
                        widgetOpacity = widgetOpacity,
                        onOpen = {
                            page = it
                            query = ""
                        },
                    )
                    SettingsPage.ScreenTime -> ScreenTimePage(
                        query = query,
                        minutes = screenTime?.targetMinutes,
                        customCount = customCategories.size,
                        totalCount = categories.size,
                        onTarget = { showTargetDialog = true },
                        onManageCategories = onManageCategories,
                    )
                    SettingsPage.Reels -> ReelPage(
                        query = query,
                        serviceOn = serviceOn,
                        choices = reelChoices,
                        enabled = screenTime?.reelApps ?: emptySet(),
                        onOpenAccessibility = { ReelSetup.openAccessibilitySettings(context) },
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
                    SettingsPage.Widgets -> WidgetsPage(
                        query = query,
                        percent = widgetOpacity,
                        onPercentChange = { percent ->
                            widgetOpacity = percent
                            WidgetSettings.writeOpacityPercent(context, percent)
                            WidgetUpdater.publishAppearance(context)
                        },
                    )
                }
            }
        }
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

@Composable
private fun SettingsMenuPage(
    query: String,
    screenTime: ScreenTimeSettings?,
    serviceOn: Boolean,
    themeLabel: String,
    modeLabel: String,
    widgetOpacity: Int,
    onOpen: (SettingsPage) -> Unit,
) {
    val categories = listOf(
        SettingsCategory(
            group = "Usage",
            title = "Screen time",
            description = screenTime?.let { formatScreenTimeTarget(it.targetMinutes) }
                ?: "Daily target",
            icon = Icons.Outlined.Timer,
            page = SettingsPage.ScreenTime,
            terms = listOf("target", "maximum", "categories", "daily"),
        ),
        SettingsCategory(
            group = "Usage",
            title = "Reel counter",
            description = if (serviceOn) "Counting is on" else "Counting is off",
            icon = Icons.Outlined.PlayCircle,
            page = SettingsPage.Reels,
            terms = listOf("accessibility", "battery", "instagram", "youtube", "tiktok", "swipe"),
        ),
        SettingsCategory(
            group = "App",
            title = "Appearance",
            description = "$themeLabel · $modeLabel",
            icon = Icons.Outlined.Palette,
            page = SettingsPage.Appearance,
            terms = listOf("theme", "oled", "dark", "light", "material", "palette"),
        ),
        SettingsCategory(
            group = "App",
            title = "Widgets",
            description = "$widgetOpacity% background",
            icon = Icons.Outlined.Widgets,
            page = SettingsPage.Widgets,
            terms = listOf("opacity", "wallpaper", "home screen"),
        ),
    ).filter { category ->
        query.isBlank() || category.matches(query)
    }
    if (categories.isEmpty()) {
        SettingsEmptySearch(query)
        return
    }
    categories.groupBy { it.group }.forEach { (group, rows) ->
        SettingsMenuHeader(group)
        SettingsMenuCard {
            rows.forEachIndexed { index, category ->
                if (index > 0) SettingsMenuDivider()
                SettingsCategoryRow(
                    icon = category.icon,
                    title = category.title,
                    description = category.description,
                    onClick = { onOpen(category.page) },
                )
            }
        }
        Box(modifier = Modifier.padding(bottom = 16.dp))
    }
}

@Composable
private fun ScreenTimePage(
    query: String,
    minutes: Int?,
    customCount: Int,
    totalCount: Int,
    onTarget: () -> Unit,
    onManageCategories: () -> Unit,
) {
    val target = minutes?.let { formatScreenTimeTarget(it) } ?: "Unavailable"
    val categorySubtitle = if (customCount > 0) {
        "$customCount custom, ${totalCount - customCount} default"
    } else {
        "$totalCount default categories"
    }
    val rows = listOf(
        MenuItem("Maximum screen time", "Daily target for the overview ring", "target") {
            SettingsMenuRow(
                icon = Icons.Outlined.HourglassEmpty,
                title = "Maximum screen time",
                description = "Daily target for the overview ring",
                onClick = onTarget,
                trailing = {
                    Text(
                        text = target,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
            )
        },
        MenuItem("Manage categories", categorySubtitle, "categories") {
            SettingsCategoryRow(
                icon = Icons.Outlined.Category,
                title = "Manage categories",
                description = categorySubtitle,
                onClick = onManageCategories,
            )
        },
    ).matching(query)
    if (rows.isEmpty()) {
        SettingsEmptySearch(query)
        return
    }
    SettingsMenuHeader("Screen time")
    SettingsMenuCard {
        rows.forEachIndexed { index, item ->
            if (index > 0) SettingsMenuDivider()
            item.content()
        }
    }
}

@Composable
private fun ReelPage(
    query: String,
    serviceOn: Boolean,
    choices: List<ReelAppChoice>,
    enabled: Set<String>,
    onOpenAccessibility: () -> Unit,
    onOpenBattery: () -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
) {
    val setup = listOf(
        MenuItem(
            "Accessibility service",
            if (serviceOn) "On" else "Off. Allow restricted settings, then enable the service.",
            "accessibility",
        ) {
            SettingsMenuRow(
                icon = Icons.Outlined.PlayCircle,
                title = "Accessibility service",
                description = if (serviceOn) {
                    "On"
                } else {
                    "Off. Allow restricted settings, then enable the service."
                },
                onClick = onOpenAccessibility,
                trailing = {
                    Text(
                        text = "Open",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
            )
        },
        MenuItem("Battery", "Set use to Unrestricted", "battery") {
            SettingsMenuRow(
                icon = Icons.Outlined.BatteryChargingFull,
                title = "Battery",
                description = "Set use to Unrestricted",
                onClick = onOpenBattery,
                trailing = {
                    Text(
                        text = "Open",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
            )
        },
    ).matching(query)
    val apps = choices.filter { app ->
        query.isBlank() ||
            app.label.contains(query, ignoreCase = true) ||
            app.packageName.contains(query, ignoreCase = true)
    }
    val sharedLabels = apps.groupingBy { it.label }.eachCount().filterValues { it > 1 }.keys
    if (setup.isEmpty() && apps.isEmpty()) {
        SettingsEmptySearch(query)
        return
    }
    if (setup.isNotEmpty()) {
        SettingsMenuHeader("Service")
        SettingsMenuCard {
            setup.forEachIndexed { index, item ->
                if (index > 0) SettingsMenuDivider()
                item.content()
            }
        }
        Box(modifier = Modifier.padding(bottom = 16.dp))
    }
    SettingsMenuHeader("Apps")
    if (apps.isEmpty() && query.isBlank()) {
        Text(
            text = "No reel apps installed.",
            modifier = Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else if (apps.isNotEmpty()) {
        SettingsMenuCard {
            apps.forEachIndexed { index, app ->
                if (index > 0) SettingsMenuDivider()
                SettingsMenuSwitch(
                    title = app.label,
                    description = if (app.label in sharedLabels) app.packageName else null,
                    checked = app.packageName in enabled,
                    onCheckedChange = { onCheckedChange(app.packageName, it) },
                    leading = {
                        AppIcon(
                            packageName = app.packageName,
                            initials = app.label.firstOrNull()?.uppercase() ?: "?",
                            color = MaterialTheme.colorScheme.primary,
                            size = 28.dp,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun AppearancePage(
    query: String,
    themeId: AppThemeId,
    mode: ThemeMode,
    oled: Boolean,
    onTheme: (AppThemeId) -> Unit,
    onMode: (ThemeMode) -> Unit,
    onOled: (Boolean) -> Unit,
) {
    val themes = AppThemeId.entries.filter { theme ->
        query.isBlank() || theme.label.contains(query, ignoreCase = true)
    }
    val showMode = query.isBlank() || "mode" in query.lowercase() || mode.label.contains(query, true)
    val showOled = query.isBlank() || "oled" in query.lowercase() || "black" in query.lowercase()
    if (themes.isEmpty() && !showMode && !showOled) {
        SettingsEmptySearch(query)
        return
    }
    if (themes.isNotEmpty()) {
        SettingsMenuHeader("Colors")
        SettingsMenuCard {
            themes.forEachIndexed { index, theme ->
                if (index > 0) SettingsMenuDivider()
                val selected = theme == themeId
                SettingsMenuRow(
                    title = theme.label,
                    description = if (theme == AppThemeId.Material) {
                        "Follows your wallpaper"
                    } else {
                        "Dartotsu palette"
                    },
                    onClick = { onTheme(theme) },
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(theme.previewColor())
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                    },
                    trailing = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
        Box(modifier = Modifier.padding(bottom = 16.dp))
    }
    if (showMode || showOled) {
        SettingsMenuHeader("Display")
        SettingsMenuCard {
            if (showMode) {
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    SettingsMenuRow(
                        icon = Icons.Outlined.Palette,
                        title = "Theme mode",
                        description = mode.label,
                        onClick = null,
                    )
                    Row(
                        modifier = Modifier.padding(start = 54.dp, end = 16.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val scheme = MaterialTheme.colorScheme
                        ThemeMode.entries.forEach { choice ->
                            SelectableChip(
                                label = choice.label,
                                selected = choice == mode,
                                onClick = { onMode(choice) },
                                selectedContainer = scheme.primary,
                                unselectedContainer = scheme.surfaceContainerHigh,
                                selectedContent = scheme.onPrimary,
                                unselectedContent = scheme.onSurfaceVariant,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
            if (showMode && showOled) SettingsMenuDivider()
            if (showOled) {
                SettingsMenuSwitch(
                    icon = Icons.Outlined.DarkMode,
                    title = "OLED black",
                    description = "Pure black background in dark mode",
                    checked = oled,
                    onCheckedChange = onOled,
                )
            }
        }
    }
}

@Composable
private fun WidgetsPage(
    query: String,
    percent: Int,
    onPercentChange: (Int) -> Unit,
) {
    val needle = query.trim()
    val matches = needle.isBlank() ||
        listOf("opacity", "widget", "background", "wallpaper").any {
            it.contains(needle, ignoreCase = true)
        }
    if (!matches) {
        SettingsEmptySearch(query)
        return
    }
    SettingsMenuHeader("Home screen")
    SettingsMenuCard {
        WidgetOpacityRow(percent = percent, onPercentChange = onPercentChange)
    }
}

private data class SettingsCategory(
    val group: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val page: SettingsPage,
    val terms: List<String>,
) {
    fun matches(query: String): Boolean {
        val needle = query.trim()
        return title.contains(needle, ignoreCase = true) ||
            description.contains(needle, ignoreCase = true) ||
            terms.any { it.contains(needle, ignoreCase = true) }
    }
}

private data class MenuItem(
    val title: String,
    val description: String,
    val term: String,
    val content: @Composable () -> Unit,
)

private fun List<MenuItem>.matching(query: String): List<MenuItem> {
    if (query.isBlank()) return this
    return filter {
        it.title.contains(query, ignoreCase = true) ||
            it.description.contains(query, ignoreCase = true) ||
            it.term.contains(query, ignoreCase = true)
    }
}

@Composable
private fun AppThemeId.previewColor() = when (this) {
    AppThemeId.Material -> MaterialTheme.colorScheme.primary
    else -> colorScheme(dark = true).primary
}

@RequiresApi(Build.VERSION_CODES.S)
@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    val context = LocalContext.current
    val themeSettings = remember { ThemeSettings(context) }
    val screenTimeSettings = remember { ScreenTimeSettings(context) }
    CompositionLocalProvider(
        LocalThemeSettings provides themeSettings,
        LocalScreenTimeSettings provides screenTimeSettings,
    ) {
        KaizenTheme(dynamicColor = false) {
            SettingsScreen(onBack = {})
        }
    }
}
