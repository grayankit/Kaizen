package me.ankitgrai.kaizen.ui.screens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.data.reel.ReelAppChoice
import me.ankitgrai.kaizen.settings.GraphStyle
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.settings.formatScreenTimeTarget
import me.ankitgrai.kaizen.ui.components.AppIcon
import me.ankitgrai.kaizen.ui.design.SelectableChip
import me.ankitgrai.kaizen.ui.settings.GraphStylePreviewCard
import me.ankitgrai.kaizen.ui.settings.SettingsCategoryRow
import me.ankitgrai.kaizen.ui.settings.SettingsEmptySearch
import me.ankitgrai.kaizen.ui.settings.SettingsMenuCard
import me.ankitgrai.kaizen.ui.settings.SettingsMenuDivider
import me.ankitgrai.kaizen.ui.settings.SettingsMenuHeader
import me.ankitgrai.kaizen.ui.settings.SettingsMenuRow
import me.ankitgrai.kaizen.ui.settings.SettingsMenuSwitch
import me.ankitgrai.kaizen.ui.settings.ThemePickerSheet
import me.ankitgrai.kaizen.ui.settings.WidgetOpacityRow
import me.ankitgrai.kaizen.ui.theme.AppThemeId
import me.ankitgrai.kaizen.ui.theme.ThemeMode

@Composable
internal fun SettingsMenuPage(
    query: String,
    screenTime: ScreenTimeSettings?,
    serviceOn: Boolean,
    themeLabel: String,
    modeLabel: String,
    graphStyle: GraphStyle,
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
        SettingsCategory(
            group = "Graph",
            title = "Chart style",
            description = graphStyle.label,
            icon = Icons.Outlined.ShowChart,
            page = SettingsPage.Graph,
            terms = listOf("graph", "chart", "line", "bar", "style", "visual"),
        ),
        SettingsCategory(
            group = "Data",
            title = "Backup & restore",
            description = "Export or import your data",
            icon = Icons.Outlined.ImportExport,
            page = SettingsPage.Backup,
            terms = listOf("export", "import", "backup", "restore", "json", "file", "data"),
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
internal fun ScreenTimePage(
    query: String,
    minutes: Int?,
    customCount: Int,
    totalCount: Int,
    onTarget: () -> Unit,
    onManageCategories: () -> Unit,
    hasUsageAccess: Boolean = true,
    onOpenUsageAccess: () -> Unit = {},
) {
    val target = minutes?.let { formatScreenTimeTarget(it) } ?: "Unavailable"
    val categorySubtitle = if (customCount > 0) {
        "$customCount custom, ${totalCount - customCount} default"
    } else {
        "$totalCount default categories"
    }
    val rows = listOf(
        MenuItem("Daily target", "Your goal for today's screen time", "target") {
            SettingsMenuRow(
                icon = Icons.Outlined.HourglassEmpty,
                title = "Daily target",
                description = "Your goal for today's screen time",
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
        MenuItem(
            "Usage access",
            if (hasUsageAccess) "On" else "Off. Required to read screen time",
            "permission usage access screen time",
        ) {
            SettingsCategoryRow(
                icon = Icons.Outlined.Timer,
                title = "Usage access",
                description = if (hasUsageAccess) {
                    "On"
                } else {
                    "Off. Required to read screen time"
                },
                onClick = onOpenUsageAccess,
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
internal fun ReelPage(
    query: String,
    serviceOn: Boolean,
    choices: List<ReelAppChoice>,
    enabled: Set<String>,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenBattery: () -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
) {
    val setup = buildList {
        add(
            MenuItem(
                "Accessibility service",
                if (serviceOn) {
                    "On"
                } else {
                    "Off. Enable it in Accessibility settings."
                },
                "accessibility",
            ) {
                SettingsMenuRow(
                    icon = Icons.Outlined.PlayCircle,
                    title = "Accessibility service",
                    description = if (serviceOn) {
                        "On"
                    } else {
                        "Off. Enable it in Accessibility settings."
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
        )
        if (!serviceOn) {
            add(
                MenuItem(
                    "Kaizen App info",
                    "If Android blocks the service, open the ⋮ menu to allow restricted settings.",
                    "restricted app info menu",
                ) {
                    SettingsMenuRow(
                        icon = Icons.Outlined.Settings,
                        title = "Kaizen App info",
                        description = "If Android blocks the service, open the ⋮ menu to allow restricted settings.",
                        onClick = onOpenAppInfo,
                        trailing = {
                            Text(
                                text = "Open",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                    )
                },
            )
        }
        add(
            MenuItem("Battery", "Set battery use to Unrestricted", "battery") {
                SettingsMenuRow(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = "Battery",
                    description = "Set battery use to Unrestricted",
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
        )
    }.matching(query)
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
        Text(
            text = "Counts swipes while Kaizen is closed. It checks view IDs to tell the player from the home feed, and does not read captions, names, or messages.",
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
                            backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        )
                    },
                )
            }
        }
    }
}

@Composable
internal fun GraphPage(
    query: String,
    style: GraphStyle,
    onStyle: (GraphStyle) -> Unit,
) {
    val needle = query.trim()
    val show = needle.isBlank() ||
        listOf("graph", "chart", "line", "bar", "style", "visual").any {
            it.contains(needle, ignoreCase = true)
        }
    if (!show) {
        SettingsEmptySearch(query)
        return
    }
    SettingsMenuHeader("Style")
    SettingsMenuCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ShowChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Chart style",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = style.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GraphStyle.entries.forEach { choice ->
                    GraphStylePreviewCard(
                        style = choice,
                        selected = choice == style,
                        onClick = { onStyle(choice) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AppearancePage(
    query: String,
    themeId: AppThemeId,
    mode: ThemeMode,
    oled: Boolean,
    onTheme: (AppThemeId) -> Unit,
    onMode: (ThemeMode) -> Unit,
    onOled: (Boolean) -> Unit,
) {
    var showThemePicker by remember { mutableStateOf(false) }
    val showColors = query.isBlank() ||
        listOf("appearance", "theme", "color", "palette", themeId.label).any {
            it.contains(query.trim(), ignoreCase = true)
        }
    val showMode = query.isBlank() || "mode" in query.lowercase() || mode.label.contains(query, true)
    val showOled = query.isBlank() || "oled" in query.lowercase() || "black" in query.lowercase()
    if (!showColors && !showMode && !showOled) {
        SettingsEmptySearch(query)
        return
    }
    if (showColors) {
        SettingsMenuHeader("Colors")
        SettingsMenuCard {
            SettingsCategoryRow(
                icon = Icons.Outlined.Palette,
                title = "Color theme",
                description = themeId.label,
                onClick = { showThemePicker = true },
            )
        }
        Box(modifier = Modifier.padding(bottom = 16.dp))
    }
    if (showThemePicker) {
        ThemePickerSheet(
            selected = themeId,
            dark = when (mode) {
                ThemeMode.Dark -> true
                ThemeMode.Light -> false
                ThemeMode.System -> isSystemInDarkTheme()
            },
            onSelect = onTheme,
            onDismiss = { showThemePicker = false },
        )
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
internal fun BackupPage(
    query: String,
    busy: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    val rows = listOf(
        MenuItem(
            "Export backup",
            "Save usage history, reel counts, categories, and settings",
            "export save backup json file data",
        ) {
            SettingsMenuRow(
                icon = Icons.Outlined.FileUpload,
                title = "Export backup",
                description = if (busy) {
                    "Working…"
                } else {
                    "Save usage history, reel counts, categories, and settings"
                },
                onClick = if (busy) null else onExport,
            )
        },
        MenuItem(
            "Import backup",
            "Replace local data with a Kaizen backup file",
            "import restore backup json file data",
        ) {
            SettingsMenuRow(
                icon = Icons.Outlined.FileDownload,
                title = "Import backup",
                description = if (busy) {
                    "Working…"
                } else {
                    "Replace local data with a Kaizen backup file"
                },
                onClick = if (busy) null else onImport,
            )
        },
    ).matching(query)
    if (rows.isEmpty()) {
        SettingsEmptySearch(query)
        return
    }
    SettingsMenuHeader("Data")
    SettingsMenuCard {
        rows.forEachIndexed { index, item ->
            if (index > 0) SettingsMenuDivider()
            item.content()
        }
    }
    Text(
        text = "Backups are plain JSON files and stay on the device or location you choose. System permissions and the accessibility service aren't included.",
        modifier = Modifier.padding(start = 8.dp, top = 14.dp, end = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun WidgetsPage(
    query: String,
    percent: Int,
    onPercentChange: (Int) -> Unit,
    todayUsageMillis: Long,
    targetMinutes: Int,
    countingEnabled: Boolean,
    reelsToday: Int,
) {
    val needle = query.trim()
    val matches = needle.isBlank() ||
        listOf(
            "opacity",
            "widget",
            "background",
            "wallpaper",
            "home screen",
            "add",
        ).any {
            it.contains(needle, ignoreCase = true)
        }
    if (!matches) {
        SettingsEmptySearch(query)
        return
    }
    SettingsMenuHeader("Home screen")
    SettingsMenuCard {
        WidgetOpacityRow(
            percent = percent,
            onPercentChange = onPercentChange,
            todayUsageMillis = todayUsageMillis,
            targetMinutes = targetMinutes,
            countingEnabled = countingEnabled,
            reelsToday = reelsToday,
        )
    }
    Text(
        text = "To add a widget, touch and hold an empty spot on your home screen, tap Widgets, then choose Kaizen. Both widgets use this background opacity.",
        modifier = Modifier.padding(start = 8.dp, top = 14.dp, end = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
