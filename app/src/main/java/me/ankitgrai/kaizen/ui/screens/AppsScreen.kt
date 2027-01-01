package me.ankitgrai.kaizen.ui.screens

import me.ankitgrai.kaizen.ui.categoryDisplayName
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.data.localizedMessage
import me.ankitgrai.kaizen.ui.durationText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import me.ankitgrai.kaizen.ui.components.AppSearchBar
import me.ankitgrai.kaizen.ui.components.AppUsageRow
import me.ankitgrai.kaizen.ui.components.CategoryFilter
import me.ankitgrai.kaizen.ui.components.CreateCategoryDialog
import me.ankitgrai.kaizen.ui.components.KaizenPullToRefresh
import me.ankitgrai.kaizen.ui.components.KaizenScrollItem
import me.ankitgrai.kaizen.ui.components.roundedClickable
import me.ankitgrai.kaizen.ui.design.CenteredProgress
import me.ankitgrai.kaizen.ui.design.PromptMessage
import me.ankitgrai.kaizen.ui.design.ScreenHeader
import me.ankitgrai.kaizen.ui.design.SelectableChip
import me.ankitgrai.kaizen.ui.design.UsageAccessPrompt
import me.ankitgrai.kaizen.ui.design.tabScreenPadding
import me.ankitgrai.kaizen.ui.theme.KaizenTheme
import me.ankitgrai.kaizen.ui.theme.MotionTokens
import me.ankitgrai.kaizen.viewmodel.UsageViewModel

private enum class AppSort(@StringRes val labelRes: Int) {
    MostUsed(R.string.apps_sort_most_used),
    LeastUsed(R.string.apps_sort_least_used),
    Alphabetical(R.string.apps_sort_alphabetical),
}

@Composable
fun AppsScreen(
    usageViewModel: UsageViewModel = viewModel(),
    onAppClick: (String) -> Unit = {}
) {
    var searchQuery by rememberSaveable {
        mutableStateOf("")
    }
    val context = LocalContext.current

    var selectedCategory by rememberSaveable {
        mutableStateOf("All")
    }

    var selectedSort by rememberSaveable { mutableStateOf(AppSort.MostUsed) }

    var sortMenuExpanded by remember {
        mutableStateOf(false)
    }

    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var createCategoryError by remember { mutableStateOf<String?>(null) }
    var showUnusedApps by rememberSaveable { mutableStateOf(false) }

    val categories by usageViewModel.categories.collectAsStateWithLifecycle()
    val uiState by usageViewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by usageViewModel.isRefreshing.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    if (showCreateCategoryDialog) {
        CreateCategoryDialog(
            errorMessage = createCategoryError,
            onInputChange = { createCategoryError = null },
            onDismiss = {
                showCreateCategoryDialog = false
                createCategoryError = null
            },
            onConfirm = { name ->
                usageViewModel.addCategory(name) { result ->
                    result.fold(
                        onSuccess = {
                            selectedCategory = name
                            showCreateCategoryDialog = false
                            createCategoryError = null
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

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        usageViewModel.refresh()
    }

    val unusedAppsCount = remember(uiState.installedApps) {
        uiState.installedApps.count { it.totalUsageMillis <= 0L }
    }

    val filteredApps = remember(
        uiState.installedApps,
        searchQuery,
        selectedCategory,
        selectedSort,
        showUnusedApps
    ) {
        val matchingApps = uiState.installedApps.filter { app ->
            val matchesSearch = app.name.contains(
                searchQuery,
                ignoreCase = true
            ) || app.packageName.contains(
                searchQuery,
                ignoreCase = true
            )
            val matchesCategory = when(selectedCategory) {
                "All" -> true
                else -> app.category == selectedCategory
            }
            val matchesUsage = showUnusedApps || app.totalUsageMillis > 0L
            matchesSearch && matchesCategory && matchesUsage
        }
        when (selectedSort) {
            AppSort.LeastUsed -> matchingApps.sortedBy { it.totalUsageMillis }
            AppSort.Alphabetical -> matchingApps.sortedBy { it.name.lowercase() }
            AppSort.MostUsed -> matchingApps.sortedByDescending { it.totalUsageMillis }
        }

    }

    val categoryTotalMillis = remember(uiState.installedApps, selectedCategory) {
        if (selectedCategory == "All") {
            uiState.totalUsageMillis
        } else {
            uiState.installedApps
                .filter { it.category.equals(selectedCategory, ignoreCase = true) }
                .sumOf { it.totalUsageMillis }
        }
    }

    val categoryAppsCount = remember(uiState.installedApps, selectedCategory) {
        if (selectedCategory == "All") {
            uiState.installedApps.size
        } else {
            uiState.installedApps.count { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    val categoryPercentage = remember(categoryTotalMillis, uiState.totalUsageMillis) {
        if (uiState.totalUsageMillis > 0L) {
            ((categoryTotalMillis.toDouble() / uiState.totalUsageMillis) * 100).toInt().coerceIn(0, 100)
        } else {
            0
        }
    }

    KaizenPullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = { scope.launch { usageViewModel.refreshAll() } },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = tabScreenPadding(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            ScreenHeader(title = stringResource(R.string.apps_title))
        }

        item {
            if (searchQuery.isBlank() && uiState.hasUsageAccess) {
                UsageSummaryCard(
                    totalUsageMillis = uiState.totalUsageMillis,
                    yesterdayUsageMillis = uiState.yesterdayUsageMillis,
                    appsUsed = uiState.installedApps.count { it.totalUsageMillis > 0L },
                )
            }
        }

        if (uiState.hasUsageAccess) {
        item {
            AppSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it }
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.apps_your_apps),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val selectedSortLabel = stringResource(selectedSort.labelRes)
                    val sortDescription = stringResource(
                        R.string.apps_sort_description,
                        selectedSortLabel,
                    )
                    Box {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .roundedClickable(RoundedCornerShape(50)) { sortMenuExpanded = true }
                                .semantics {
                                    role = Role.Button
                                    contentDescription = sortDescription
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.apps_sort_label, selectedSortLabel),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            AppSort.entries.forEach { option ->
                                val isSelected = option == selectedSort
                                DropdownMenuItem(
                                    text = { Text(stringResource(option.labelRes)) },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = stringResource(R.string.apps_selected),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        selectedSort = option
                                        sortMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
                CategoryFilter(
                    selectedCategory = selectedCategory,
                    onCategorySelected = { selectedCategory = it },
                    categories = listOf("All") + categories,
                    onAddCategoryClick = {
                        createCategoryError = null
                        showCreateCategoryDialog = true
                    }
                )
                if (unusedAppsCount > 0) {
                    SelectableChip(
                        label = if (showUnusedApps) {
                            pluralStringResource(
                                R.plurals.apps_hide_unused,
                                unusedAppsCount,
                                unusedAppsCount,
                            )
                        } else {
                            pluralStringResource(
                                R.plurals.apps_show_unused,
                                unusedAppsCount,
                                unusedAppsCount,
                            )
                        },
                        selected = showUnusedApps,
                        onClick = { showUnusedApps = !showUnusedApps },
                        selectedContainer = MaterialTheme.colorScheme.primaryContainer,
                        unselectedContainer = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContent = MaterialTheme.colorScheme.primary,
                        unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        selectedFontWeight = FontWeight.SemiBold,
                        role = Role.Checkbox,
                    )
                }
                AnimatedVisibility(
                    visible = selectedCategory != "All",
                    enter = fadeIn(
                        tween(MotionTokens.StandardMs, easing = FastOutSlowInEasing),
                    ) + expandVertically(
                        tween(MotionTokens.StandardMs, easing = FastOutSlowInEasing),
                    ),
                    exit = fadeOut(
                        tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing),
                    ) + shrinkVertically(
                        tween(MotionTokens.QuickMs, easing = FastOutSlowInEasing),
                    )
                ) {
                    CategoryUsageSummary(
                        category = selectedCategory,
                        totalUsageMillis = categoryTotalMillis,
                        appCount = categoryAppsCount,
                        percentageOfTotal = categoryPercentage
                    )
                }
            }
        }
        }

        when {
            !uiState.hasUsageAccess && !uiState.isLoading -> item {
                UsageAccessPrompt(onGrantAccess = { usageViewModel.openUsageAccessSettings() })
            }

            uiState.isLoading && uiState.installedApps.isEmpty() -> item {
                CenteredProgress(modifier = Modifier.padding(vertical = 32.dp))
            }

            uiState.error != null && uiState.installedApps.isEmpty() -> item {
                PromptMessage(
                    message = uiState.error ?: stringResource(R.string.apps_couldnt_load),
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = { usageViewModel.refresh() },
                    isError = true,
                )
            }

            filteredApps.isEmpty() -> item {
                val hasFilters = searchQuery.isNotBlank() || selectedCategory != "All"
                val hiddenUnused = !showUnusedApps && unusedAppsCount > 0
                Column(
                    modifier = Modifier.padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = when {
                            hiddenUnused && !hasFilters -> stringResource(R.string.apps_no_usage_today)
                            searchQuery.isNotBlank() && selectedCategory != "All" -> stringResource(
                                R.string.apps_no_match_query_category,
                                searchQuery,
                                categoryDisplayName(selectedCategory),
                            )
                            searchQuery.isNotBlank() ->
                                stringResource(R.string.apps_no_match_query, searchQuery)
                            selectedCategory != "All" ->
                                stringResource(
                                    R.string.apps_none_in_category,
                                    categoryDisplayName(selectedCategory),
                                )
                            else -> stringResource(R.string.apps_none_found)
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (hasFilters) {
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                selectedCategory = "All"
                            },
                        ) {
                            Text(stringResource(R.string.apps_clear_filters))
                        }
                    }
                    if (hiddenUnused) {
                        TextButton(onClick = { showUnusedApps = true }) {
                            Text(
                                pluralStringResource(
                                    R.plurals.apps_show_unused,
                                    unusedAppsCount,
                                    unusedAppsCount,
                                )
                            )
                        }
                    }
                }
            }

            else -> itemsIndexed(
                items = filteredApps,
                key = { _, app -> app.packageName }
            ) { index, app ->
                KaizenScrollItem(index = index) {
                    AppUsageRow(
                        app = app,
                        onClick = {
                            if (app.packageName.isNotBlank()) {
                                onAppClick(app.packageName)
                            }
                        }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
    }
}

@Composable
private fun UsageSummaryCard(
    totalUsageMillis: Long,
    yesterdayUsageMillis: Long?,
    appsUsed: Int
) {
    val formattedUsage = durationText(totalUsageMillis, alwaysShowHours = true)
    val comparison = remember(totalUsageMillis, yesterdayUsageMillis) {
        usageComparison(totalUsageMillis, yesterdayUsageMillis)
    }
    val comparisonLabel = when (comparison.direction) {
        UsageChangeDirection.Up -> stringResource(
            R.string.apps_percent_up,
            comparison.percent ?: 0,
        )
        UsageChangeDirection.Down -> stringResource(
            R.string.apps_percent_down,
            -(comparison.percent ?: 0),
        )
        UsageChangeDirection.None -> if (comparison.percent == null) {
            "—"
        } else {
            stringResource(R.string.apps_no_change)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 100.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.apps_total_usage_today),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = formattedUsage,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = pluralStringResource(R.plurals.apps_used, appsUsed, appsUsed),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = comparisonLabel,
                color = when (comparison.direction) {
                    UsageChangeDirection.None -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.primary
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = stringResource(R.string.apps_vs_yesterday),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private enum class UsageChangeDirection {
    Up,
    Down,
    None
}

private data class UsageComparison(
    val percent: Int?,
    val direction: UsageChangeDirection
)

private fun usageComparison(
    todayUsageMillis: Long,
    yesterdayUsageMillis: Long?
): UsageComparison {
    if (yesterdayUsageMillis == null || yesterdayUsageMillis == 0L) {
        return UsageComparison(null, UsageChangeDirection.None)
    }

    val percentage = (
        (todayUsageMillis - yesterdayUsageMillis).toDouble() /
            yesterdayUsageMillis * 100
        ).toInt()

    return when {
        percentage > 0 -> UsageComparison(percentage, UsageChangeDirection.Up)
        percentage < 0 -> UsageComparison(percentage, UsageChangeDirection.Down)
        else -> UsageComparison(0, UsageChangeDirection.None)
    }
}
@Composable
private fun CategoryUsageSummary(
    category: String,
    totalUsageMillis: Long,
    appCount: Int,
    percentageOfTotal: Int,
    modifier: Modifier = Modifier
) {
    val formattedDuration = durationText(totalUsageMillis, alwaysShowHours = true)
    val appCountText = pluralStringResource(R.plurals.apps_count, appCount, appCount)
    val categoryName = categoryDisplayName(category)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(
                R.string.apps_category_total_heading,
                categoryName.uppercase(),
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = formattedDuration,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(
                    R.string.apps_category_meta,
                    appCountText,
                    percentageOfTotal,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppsScreenPreview(){
    KaizenTheme(darkTheme = true) {
        AppsScreen()
    }
}

@Preview(showBackground = true)
@Composable
private fun CategoryUsageSummaryPreview() {
    KaizenTheme(darkTheme = true) {
        CategoryUsageSummary(
            category = "Social",
            totalUsageMillis = 8_100_000L,
            appCount = 3,
            percentageOfTotal = 45
        )
    }
}
