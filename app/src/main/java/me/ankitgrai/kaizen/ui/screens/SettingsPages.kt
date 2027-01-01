package me.ankitgrai.kaizen.ui.screens

import me.ankitgrai.kaizen.ui.categoryDisplayName
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.ui.goalDurationText
import me.ankitgrai.kaizen.ui.reelTargetText
import me.ankitgrai.kaizen.ui.screenTimeTargetText

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.data.reel.ReelAppChoice
import me.ankitgrai.kaizen.domain.initials
import me.ankitgrai.kaizen.settings.GoalSettings
import me.ankitgrai.kaizen.settings.GraphStyle
import me.ankitgrai.kaizen.settings.ScreenTimeSettings
import me.ankitgrai.kaizen.settings.snapGoalMinutes
import me.ankitgrai.kaizen.settings.snapReelTargetSwipes
import me.ankitgrai.kaizen.ui.components.AppIcon
import me.ankitgrai.kaizen.ui.design.SelectableChip
import me.ankitgrai.kaizen.ui.settings.CategoryGoalDialog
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
    categoryGoalCount: Int = 0,
    alertsEnabled: Boolean = false,
    notificationPermissionGranted: Boolean = true,
    onOpen: (SettingsPage) -> Unit,
) {
    val screenTimeDescription = screenTime?.let { screenTimeTargetText(it.targetMinutes) }
        ?: stringResource(R.string.settings_daily_target)
    val categoryGoalDescription = pluralStringResource(
        R.plurals.settings_goal_count,
        categoryGoalCount,
        categoryGoalCount,
    )
    val alertsDescription = when {
        !alertsEnabled -> stringResource(R.string.state_off)
        !notificationPermissionGranted -> stringResource(R.string.settings_alerts_on_needs_permission)
        else -> stringResource(R.string.state_on)
    }
    val reelCounterDescription = if (serviceOn) {
        stringResource(R.string.settings_counting_on)
    } else {
        stringResource(R.string.counting_off)
    }
    val appearanceDescription = stringResource(
        R.string.settings_appearance_summary,
        themeLabel,
        modeLabel,
    )
    val widgetsDescription = stringResource(
        R.string.settings_widget_opacity_summary,
        widgetOpacity,
    )
    val graphStyleDescription = stringResource(graphStyle.labelRes)
    val categories = listOf(
        SettingsCategory(
            group = stringResource(R.string.settings_group_usage),
            title = stringResource(R.string.settings_screen_time),
            description = screenTimeDescription,
            icon = Icons.Outlined.Timer,
            page = SettingsPage.ScreenTime,
            terms = listOf("target", "maximum", "categories", "daily"),
        ),
        SettingsCategory(
            group = stringResource(R.string.settings_group_usage),
            title = stringResource(R.string.settings_category_goals),
            description = categoryGoalDescription,
            icon = Icons.Outlined.Flag,
            page = SettingsPage.CategoryGoals,
            terms = listOf("goal", "category", "limit", "target", "social", "video", "daily"),
        ),
        SettingsCategory(
            group = stringResource(R.string.settings_group_usage),
            title = stringResource(R.string.settings_alerts),
            description = alertsDescription,
            icon = Icons.Outlined.Notifications,
            page = SettingsPage.Alerts,
            terms = listOf("notification", "reminder", "target", "goal", "reel", "swipe", "quiet"),
        ),
        SettingsCategory(
            group = stringResource(R.string.settings_group_usage),
            title = stringResource(R.string.settings_reel_counter),
            description = reelCounterDescription,
            icon = Icons.Outlined.PlayCircle,
            page = SettingsPage.Reels,
            terms = listOf("accessibility", "battery", "instagram", "youtube", "tiktok", "swipe"),
        ),
        SettingsCategory(
            group = stringResource(R.string.settings_group_app),
            title = stringResource(R.string.settings_appearance),
            description = appearanceDescription,
            icon = Icons.Outlined.Palette,
            page = SettingsPage.Appearance,
            terms = listOf("theme", "oled", "dark", "light", "material", "palette"),
        ),
        SettingsCategory(
            group = stringResource(R.string.settings_group_app),
            title = stringResource(R.string.settings_widgets),
            description = widgetsDescription,
            icon = Icons.Outlined.Widgets,
            page = SettingsPage.Widgets,
            terms = listOf("opacity", "wallpaper", "home screen"),
        ),
        SettingsCategory(
            group = stringResource(R.string.settings_group_graph),
            title = stringResource(R.string.settings_chart_style),
            description = graphStyleDescription,
            icon = Icons.Outlined.ShowChart,
            page = SettingsPage.Graph,
            terms = listOf("graph", "chart", "line", "bar", "style", "visual"),
        ),
        SettingsCategory(
            group = stringResource(R.string.settings_group_data),
            title = stringResource(R.string.settings_backup),
            description = stringResource(R.string.settings_backup_description),
            icon = Icons.Outlined.ImportExport,
            page = SettingsPage.Backup,
            terms = listOf("export", "import", "backup", "restore", "json", "csv", "file", "data"),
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
    val target = minutes?.let { screenTimeTargetText(it) }
        ?: stringResource(R.string.value_unavailable)
    val categorySubtitle = if (customCount > 0) {
        stringResource(
            R.string.settings_categories_summary,
            customCount,
            totalCount - customCount,
        )
    } else {
        stringResource(R.string.settings_categories_default_summary, totalCount)
    }
    val targetTitle = stringResource(R.string.settings_daily_target)
    val manageCategoriesTitle = stringResource(R.string.settings_manage_categories)
    val usageAccessTitle = stringResource(R.string.settings_usage_access)
    val usageAccessOn = stringResource(R.string.state_on)
    val usageAccessOff = stringResource(R.string.settings_usage_access_off)
    val rows = listOf(
        MenuItem(targetTitle, stringResource(R.string.settings_todays_goal), "target") {
            SettingsMenuRow(
                icon = Icons.Outlined.HourglassEmpty,
                title = targetTitle,
                description = null,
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
        MenuItem(
            manageCategoriesTitle,
            categorySubtitle,
            "categories",
        ) {
            SettingsCategoryRow(
                icon = Icons.Outlined.Category,
                title = manageCategoriesTitle,
                description = categorySubtitle,
                onClick = onManageCategories,
            )
        },
        MenuItem(
            usageAccessTitle,
            if (hasUsageAccess) usageAccessOn else usageAccessOff,
            "permission usage access screen time",
        ) {
            SettingsCategoryRow(
                icon = Icons.Outlined.Timer,
                title = usageAccessTitle,
                description = if (hasUsageAccess) usageAccessOn else usageAccessOff,
                onClick = onOpenUsageAccess,
            )
        },
    ).matching(query)
    if (rows.isEmpty()) {
        SettingsEmptySearch(query)
        return
    }
    SettingsMenuHeader(stringResource(R.string.settings_targets_access_header))
    SettingsMenuCard {
        rows.forEachIndexed { index, item ->
            if (index > 0) SettingsMenuDivider()
            item.content()
        }
    }
}

@Composable
internal fun CategoryGoalsPage(
    query: String,
    categories: List<String>,
    goals: Map<String, Int>,
    todayUsage: Map<String, Long>,
    onSetGoal: (String, Int) -> Unit,
    onRemoveGoal: (String) -> Unit,
) {
    var editingCategory by remember { mutableStateOf<String?>(null) }
    val needle = query.trim()
    val matchesPage = needle.isBlank() ||
        listOf("goal", "category", "limit", "target", "daily").any {
            it.contains(needle, ignoreCase = true)
        }
    val shown = if (matchesPage) {
        categories
    } else {
        categories.filter { it.contains(needle, ignoreCase = true) }
    }
    if (shown.isEmpty()) {
        SettingsEmptySearch(query)
        return
    }
    SettingsMenuHeader(stringResource(R.string.settings_daily_goals_header))
    SettingsMenuCard {
        shown.forEachIndexed { index, category ->
            if (index > 0) SettingsMenuDivider()
            val goal = goals[category]
            val used = todayUsage[category] ?: 0L
            SettingsMenuRow(
                title = categoryDisplayName(category),
                description = if (goal != null) {
                    stringResource(
                        R.string.settings_category_goal_today_set,
                        goalDurationText(used),
                        screenTimeTargetText(goal),
                    )
                } else {
                    stringResource(
                        R.string.settings_category_goal_today_none,
                        goalDurationText(used),
                    )
                },
                onClick = { editingCategory = category },
                leading = {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initials(category),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                trailing = {
                    Text(
                        text = goal?.let { screenTimeTargetText(it) }
                            ?: stringResource(R.string.action_set),
                        color = if (goal != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                },
            )
        }
    }
    Text(
        text = stringResource(R.string.settings_daily_goals_helper),
        modifier = Modifier.padding(start = 8.dp, top = 14.dp, end = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    editingCategory?.let { category ->
        CategoryGoalDialog(
            category = categoryDisplayName(category),
            currentGoalMinutes = goals[category],
            usedMillis = todayUsage[category] ?: 0L,
            onDismiss = { editingCategory = null },
            onSave = { minutes ->
                onSetGoal(category, snapGoalMinutes(minutes))
                editingCategory = null
            },
            onRemove = {
                onRemoveGoal(category)
                editingCategory = null
            },
        )
    }
}

@Composable
internal fun AlertsPage(
    query: String,
    alertsEnabled: Boolean,
    screenTimeAlert: Boolean,
    categoryAlert: Boolean,
    reelAlert: Boolean,
    reelTargetSwipes: Int,
    targetMinutes: Int,
    hasNotificationPermission: Boolean,
    onAlertsEnabled: (Boolean) -> Unit,
    onScreenTimeAlert: (Boolean) -> Unit,
    onCategoryAlert: (Boolean) -> Unit,
    onReelAlert: (Boolean) -> Unit,
    onReelTargetChange: (Int) -> Unit,
    onReelTargetChangeFinished: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    val needle = query.trim()
    val matches = needle.isBlank() ||
        listOf(
            "alert",
            "notification",
            "reminder",
            "goal",
            "target",
            "quiet",
            "reel",
            "swipe",
            "screen",
        ).any { it.contains(needle, ignoreCase = true) }
    if (!matches) {
        SettingsEmptySearch(query)
        return
    }
    SettingsMenuHeader(stringResource(R.string.settings_notifications_header))
    SettingsMenuCard {
        if (!hasNotificationPermission) {
            SettingsMenuRow(
                icon = Icons.Outlined.NotificationsOff,
                title = stringResource(R.string.settings_notification_permission),
                description = stringResource(R.string.settings_notification_permission_off),
                onClick = onRequestPermission,
                trailing = {
                    Text(
                        text = stringResource(R.string.action_allow),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
            )
            SettingsMenuDivider()
        }
        SettingsMenuSwitch(
            icon = Icons.Outlined.Notifications,
            title = stringResource(R.string.settings_goal_alerts),
            description = stringResource(R.string.settings_goal_alerts_desc),
            checked = alertsEnabled,
            onCheckedChange = onAlertsEnabled,
        )
    }
    Box(modifier = Modifier.padding(bottom = 16.dp))
    if (alertsEnabled) {
        SettingsMenuHeader(stringResource(R.string.settings_alert_when_header))
        SettingsMenuCard {
            SettingsMenuSwitch(
                title = stringResource(R.string.settings_alert_screen_time_target),
                description = stringResource(
                    R.string.settings_alert_screen_time_desc,
                    screenTimeTargetText(targetMinutes),
                ),
                checked = screenTimeAlert,
                onCheckedChange = onScreenTimeAlert,
            )
            SettingsMenuDivider()
            SettingsMenuSwitch(
                title = stringResource(R.string.settings_alert_category_goals),
                description = stringResource(R.string.settings_alert_category_desc),
                checked = categoryAlert,
                onCheckedChange = onCategoryAlert,
            )
            SettingsMenuDivider()
            SettingsMenuSwitch(
                title = stringResource(R.string.settings_alert_reel_swipes),
                description = stringResource(
                    R.string.settings_alert_reel_desc,
                    reelTargetText(reelTargetSwipes),
                ),
                checked = reelAlert,
                onCheckedChange = onReelAlert,
            )
            if (reelAlert) {
                SettingsMenuDivider()
                ReelTargetRow(
                    swipes = reelTargetSwipes,
                    onChange = onReelTargetChange,
                    onChangeFinished = onReelTargetChangeFinished,
                )
            }
        }
        Text(
            text = stringResource(R.string.settings_alert_schedule_helper),
            modifier = Modifier.padding(start = 8.dp, top = 14.dp, end = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Text(
            text = stringResource(R.string.settings_alert_off_helper),
            modifier = Modifier.padding(start = 8.dp, top = 14.dp, end = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReelTargetRow(
    swipes: Int,
    onChange: (Int) -> Unit,
    onChangeFinished: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val sliderDescription = stringResource(R.string.settings_reel_target_desc)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_reel_target),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = reelTargetText(swipes),
                modifier = Modifier.padding(start = 12.dp),
                color = scheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Slider(
            value = swipes.toFloat(),
            onValueChange = { raw ->
                val next = snapReelTargetSwipes(raw)
                if (next != swipes) onChange(next)
            },
            onValueChangeFinished = onChangeFinished,
            valueRange = GoalSettings.MIN_REEL_TARGET.toFloat()..
                GoalSettings.MAX_REEL_TARGET.toFloat(),
            modifier = Modifier.semantics {
                contentDescription = sliderDescription
            },
        )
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
    val openLabel = stringResource(R.string.action_open)
    val serviceOnText = stringResource(R.string.state_on)
    val serviceOffText = stringResource(R.string.settings_accessibility_off)
    val accessibilityTitle = stringResource(R.string.settings_accessibility_service)
    val appInfoTitle = stringResource(R.string.settings_kaizen_app_info)
    val appInfoDescription = stringResource(R.string.settings_kaizen_app_info_desc)
    val batteryTitle = stringResource(R.string.settings_battery)
    val batteryDescription = stringResource(R.string.settings_battery_desc)
    val setup = buildList {
        add(
            MenuItem(
                accessibilityTitle,
                if (serviceOn) serviceOnText else serviceOffText,
                "accessibility",
            ) {
                SettingsMenuRow(
                    icon = Icons.Outlined.PlayCircle,
                    title = accessibilityTitle,
                    description = if (serviceOn) serviceOnText else serviceOffText,
                    onClick = onOpenAccessibility,
                    trailing = {
                        Text(
                            text = openLabel,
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
                    appInfoTitle,
                    appInfoDescription,
                    "restricted app info menu",
                ) {
                    SettingsMenuRow(
                        icon = Icons.Outlined.Settings,
                        title = appInfoTitle,
                        description = appInfoDescription,
                        onClick = onOpenAppInfo,
                        trailing = {
                            Text(
                                text = openLabel,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                    )
                },
            )
        }
        add(
            MenuItem(batteryTitle, batteryDescription, "battery") {
                SettingsMenuRow(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = batteryTitle,
                    description = batteryDescription,
                    onClick = onOpenBattery,
                    trailing = {
                        Text(
                            text = openLabel,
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
        SettingsMenuHeader(stringResource(R.string.settings_service_header))
        Text(
            text = stringResource(R.string.settings_reels_service_note),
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
    SettingsMenuHeader(stringResource(R.string.settings_reels_apps_header))
    if (apps.isEmpty() && query.isBlank()) {
        Text(
            text = stringResource(R.string.settings_no_reel_apps),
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
    SettingsMenuHeader(stringResource(R.string.settings_style_header))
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
                Text(
                    text = stringResource(R.string.settings_chart_style),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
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
    val oledAvailable = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val showColors = query.isBlank() ||
        listOf("appearance", "theme", "color", "palette", themeId.label).any {
            it.contains(query.trim(), ignoreCase = true)
        }
    val modeLabel = stringResource(mode.labelRes)
    val showMode = query.isBlank() || "mode" in query.lowercase() || modeLabel.contains(query, true)
    val showOled = query.isBlank() || "oled" in query.lowercase() || "black" in query.lowercase()
    if (!showColors && !showMode && !showOled) {
        SettingsEmptySearch(query)
        return
    }
    if (showColors) {
        SettingsMenuHeader(stringResource(R.string.settings_colors_header))
        SettingsMenuCard {
            SettingsCategoryRow(
                icon = Icons.Outlined.Palette,
                title = stringResource(R.string.settings_color_theme),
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
        SettingsMenuHeader(stringResource(R.string.settings_display_header))
        SettingsMenuCard {
            if (showMode) {
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    SettingsMenuRow(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.settings_theme_mode),
                        description = null,
                        onClick = null,
                    )
                    Row(
                        modifier = Modifier.padding(start = 54.dp, end = 16.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val scheme = MaterialTheme.colorScheme
                        ThemeMode.entries.forEach { choice ->
                            SelectableChip(
                                label = stringResource(choice.labelRes),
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
                    title = stringResource(R.string.settings_oled_black),
                    description = if (oledAvailable) {
                        stringResource(R.string.settings_oled_desc)
                    } else {
                        stringResource(R.string.settings_oled_dark_only)
                    },
                    checked = oled,
                    onCheckedChange = onOled,
                    enabled = oledAvailable,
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
    onExportCsv: () -> Unit,
    onImport: () -> Unit,
) {
    val rows = listOf(
        MenuItem(
            stringResource(R.string.settings_export_backup),
            stringResource(R.string.settings_export_backup_desc),
            "export save backup json file data",
        ) {
            SettingsMenuRow(
                icon = Icons.Outlined.FileUpload,
                title = stringResource(R.string.settings_export_backup),
                description = if (busy) {
                    stringResource(R.string.working_dots)
                } else {
                    stringResource(R.string.settings_export_backup_desc)
                },
                onClick = if (busy) null else onExport,
            )
        },
        MenuItem(
            stringResource(R.string.settings_export_csv),
            stringResource(R.string.settings_export_csv_desc),
            "export csv spreadsheet excel sheet table zip file data",
        ) {
            SettingsMenuRow(
                icon = Icons.Outlined.TableChart,
                title = stringResource(R.string.settings_export_csv),
                description = if (busy) {
                    stringResource(R.string.working_dots)
                } else {
                    stringResource(R.string.settings_export_csv_desc)
                },
                onClick = if (busy) null else onExportCsv,
            )
        },
        MenuItem(
            stringResource(R.string.settings_import_backup),
            stringResource(R.string.settings_import_backup_desc),
            "import restore backup json file data",
        ) {
            SettingsMenuRow(
                icon = Icons.Outlined.FileDownload,
                title = stringResource(R.string.settings_import_backup),
                description = if (busy) {
                    stringResource(R.string.working_dots)
                } else {
                    stringResource(R.string.settings_import_backup_desc)
                },
                onClick = if (busy) null else onImport,
            )
        },
    ).matching(query)
    if (rows.isEmpty()) {
        SettingsEmptySearch(query)
        return
    }
    SettingsMenuHeader(stringResource(R.string.settings_data_header))
    SettingsMenuCard {
        rows.forEachIndexed { index, item ->
            if (index > 0) SettingsMenuDivider()
            item.content()
        }
    }
    Text(
        text = stringResource(R.string.settings_backup_local_note),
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
    SettingsMenuHeader(stringResource(R.string.settings_home_screen_header))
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
        text = stringResource(R.string.settings_widgets_note),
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
