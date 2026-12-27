package me.ankitgrai.kaizen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import me.ankitgrai.kaizen.domain.categorizeApp
import me.ankitgrai.kaizen.ui.components.AppIcon
import me.ankitgrai.kaizen.ui.components.AppSearchBar
import me.ankitgrai.kaizen.ui.components.CreateCategoryDialog
import me.ankitgrai.kaizen.ui.components.SelectCategoryDialog
import me.ankitgrai.kaizen.ui.components.roundedClickable
import me.ankitgrai.kaizen.ui.design.BackTopBar
import me.ankitgrai.kaizen.ui.design.SelectableChip
import me.ankitgrai.kaizen.ui.design.UsageAccessPrompt
import me.ankitgrai.kaizen.viewmodel.UsageViewModel

private data class PendingCategoryAssignment(
    val packageName: String,
    val previousCategory: String,
    val hadOverride: Boolean,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageCategoriesScreen(
    onBack: () -> Unit,
    usageViewModel: UsageViewModel = viewModel(),
) {
    val scheme = MaterialTheme.colorScheme
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showCategoryChange(
        message: String,
        packageName: String,
        previousCategory: String,
        hadOverride: Boolean,
    ) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(message = message, actionLabel = "Undo")
            if (result == SnackbarResult.ActionPerformed) {
                if (hadOverride) {
                    usageViewModel.setAppCategory(packageName, previousCategory)
                } else {
                    usageViewModel.resetAppCategory(packageName)
                }
            }
        }
    }

    val categories by usageViewModel.categories.collectAsStateWithLifecycle()
    val customCategories by usageViewModel.customCategories.collectAsStateWithLifecycle()
    val overrides by usageViewModel.categoryOverrides.collectAsStateWithLifecycle()
    val uiState by usageViewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        usageViewModel.refresh()
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilterCategory by rememberSaveable { mutableStateOf("All") }
    var showOnlyCustomOverrides by rememberSaveable { mutableStateOf(false) }

    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var createCategoryError by remember { mutableStateOf<String?>(null) }
    var categoryToDelete by remember { mutableStateOf<String?>(null) }
    var pendingCategoryAssignment by remember {
        mutableStateOf<PendingCategoryAssignment?>(null)
    }

    // Dialog for picking a category for a specific app
    var selectedAppForCategoryPicker by remember { mutableStateOf<Pair<String, String>?>(null) } // (packageName, appName)

    val customCategoryNames = remember(customCategories) {
        customCategories.map { it.name }.toSet()
    }

    // App count by category
    val categoryAppCounts = remember(uiState.installedApps) {
        uiState.installedApps.groupingBy { it.category }.eachCount()
    }

    // Filter apps based on search, selected category chip, and custom override toggle
    val filteredApps = remember(
        uiState.installedApps,
        searchQuery,
        selectedFilterCategory,
        showOnlyCustomOverrides,
        overrides
    ) {
        uiState.installedApps.filter { app ->
            val matchesSearch = searchQuery.isBlank() ||
                app.name.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)

            val matchesCategory = when (selectedFilterCategory) {
                "All" -> true
                else -> app.category.equals(selectedFilterCategory, ignoreCase = true)
            }

            val matchesCustomOnly = !showOnlyCustomOverrides || overrides.containsKey(app.packageName)

            matchesSearch && matchesCategory && matchesCustomOnly
        }.sortedBy { it.name.lowercase() }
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
                usageViewModel.addCategory(name) { result ->
                    result.fold(
                        onSuccess = {
                            pendingCategoryAssignment?.let { pending ->
                                usageViewModel.setAppCategory(pending.packageName, name)
                                showCategoryChange(
                                    message = "Moved to $name",
                                    packageName = pending.packageName,
                                    previousCategory = pending.previousCategory,
                                    hadOverride = pending.hadOverride,
                                )
                            }
                            pendingCategoryAssignment = null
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

    if (categoryToDelete != null) {
        val targetName = categoryToDelete!!
        val appCount = categoryAppCounts[targetName] ?: 0
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Delete '$targetName'?") },
            text = {
                Text(
                    if (appCount > 0) {
                        "This will remove the category. $appCount apps assigned to it will revert to their default category."
                    } else {
                        "Are you sure you want to delete this custom category?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        usageViewModel.deleteCategory(targetName)
                        if (selectedFilterCategory == targetName) {
                            selectedFilterCategory = "All"
                        }
                        categoryToDelete = null
                    }
                ) {
                    Text("Delete", color = scheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (selectedAppForCategoryPicker != null) {
        val (pkgName, appName) = selectedAppForCategoryPicker!!
        val currentCategory = uiState.installedApps.firstOrNull { it.packageName == pkgName }?.category
            ?: "Other"
        val hasOverride = overrides.containsKey(pkgName)
        val defaultCategory = categorizeApp(pkgName, appName)

        SelectCategoryDialog(
            appName = appName,
            currentCategory = currentCategory,
            availableCategories = categories,
            hasCustomOverride = hasOverride,
            defaultCategory = defaultCategory,
            onCategorySelected = { cat ->
                usageViewModel.setAppCategory(pkgName, cat)
                selectedAppForCategoryPicker = null
                showCategoryChange(
                    message = "Moved to $cat",
                    packageName = pkgName,
                    previousCategory = currentCategory,
                    hadOverride = hasOverride,
                )
            },
            onResetToDefault = {
                usageViewModel.resetAppCategory(pkgName)
                selectedAppForCategoryPicker = null
                showCategoryChange(
                    message = "Category reset",
                    packageName = pkgName,
                    previousCategory = currentCategory,
                    hadOverride = hasOverride,
                )
            },
            onCreateCategoryClick = {
                pendingCategoryAssignment = PendingCategoryAssignment(
                    packageName = pkgName,
                    previousCategory = currentCategory,
                    hadOverride = hasOverride,
                )
                selectedAppForCategoryPicker = null
                createCategoryError = null
                showCreateCategoryDialog = true
            },
            onDismiss = { selectedAppForCategoryPicker = null }
        )
    }

    if (!uiState.hasUsageAccess && !uiState.isLoading) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background),
        ) {
            BackTopBar(
                title = "Manage categories",
                onBack = onBack,
                useDefaultColors = true,
            )
            UsageAccessPrompt(
                onGrantAccess = { usageViewModel.openUsageAccessSettings() },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = scheme.background,
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .background(scheme.background)
    ) {
        BackTopBar(
            title = "Manage categories",
            onBack = onBack,
            useDefaultColors = true,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Category Strip with Create Action
            item(key = "categories-header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Categories",
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onBackground,
                        )
                        FilledTonalButton(
                            onClick = {
                                pendingCategoryAssignment = null
                                createCategoryError = null
                                showCreateCategoryDialog = true
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "New category",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Category chips wrap instead of hiding entries off-screen.
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val allCount = uiState.installedApps.size
                        CategoryFilterPill(
                            label = "All ($allCount)",
                            isSelected = selectedFilterCategory == "All",
                            onClick = { selectedFilterCategory = "All" }
                        )

                        categories.forEach { categoryName ->
                            val count = categoryAppCounts[categoryName] ?: 0
                            val isCustom = categoryName in customCategoryNames
                            val isSelected = selectedFilterCategory == categoryName

                            CategoryFilterPill(
                                label = "$categoryName ($count)",
                                isSelected = isSelected,
                                isCustom = isCustom,
                                onClick = { selectedFilterCategory = categoryName },
                                onDelete = if (isCustom) {
                                    { categoryToDelete = categoryName }
                                } else null
                            )
                        }
                    }
                }
            }

            // Search & Sub-Filter Row
            item(key = "search-filter-section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${filteredApps.size} apps found",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
            SelectableChip(
                label = "Edited only",
                selected = showOnlyCustomOverrides,
                onClick = { showOnlyCustomOverrides = !showOnlyCustomOverrides },
                selectedContainer = scheme.primaryContainer,
                unselectedContainer = scheme.surfaceContainerHigh,
                selectedContent = scheme.primary,
                unselectedContent = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
                selectedFontWeight = FontWeight.SemiBold,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                role = Role.Checkbox,
            )
                        }
                    }
                }
            }

            // Installed Apps List
            if (filteredApps.isEmpty()) {
                item(key = "empty-apps") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No apps match the selected criteria.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(filteredApps, key = { it.packageName }) { app ->
                    val hasOverride = overrides.containsKey(app.packageName)
                    val defaultCategory = categorizeApp(app.packageName, app.name)
                    AppCategoryManagementRow(
                        name = app.name,
                        packageName = app.packageName,
                        initials = app.initials,
                        color = app.color,
                        category = app.category,
                        defaultCategory = defaultCategory,
                        hasCustomOverride = hasOverride,
                        onSelectCategory = {
                            selectedAppForCategoryPicker = app.packageName to app.name
                        },
                        onResetCategory = {
                            val previousCategory = app.category
                            usageViewModel.resetAppCategory(app.packageName)
                            showCategoryChange(
                                message = "Category reset",
                                packageName = app.packageName,
                                previousCategory = previousCategory,
                                hadOverride = hasOverride,
                            )
                        }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    isSelected: Boolean,
    isCustom: Boolean = false,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val containerColor = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHigh
    val contentColor = if (isSelected) scheme.primary else scheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .then(
                if (isCustom && !isSelected) {
                    Modifier.border(1.dp, scheme.outlineVariant, RoundedCornerShape(50))
                } else Modifier
            )
            .roundedClickable(RoundedCornerShape(50), onClick = onClick)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
            .padding(
                start = 14.dp,
                end = 0.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.widthIn(max = 220.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onDelete != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .roundedClickable(CircleShape, onClick = onDelete)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Delete $label"
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    tint = scheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(14.dp))
        }
    }
}

@Composable
private fun AppCategoryManagementRow(
    name: String,
    packageName: String,
    initials: String,
    color: androidx.compose.ui.graphics.Color,
    category: String,
    defaultCategory: String,
    hasCustomOverride: Boolean,
    onSelectCategory: () -> Unit,
    onResetCategory: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceVariant)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppIcon(
                packageName = packageName,
                initials = initials,
                color = color,
                size = 42.dp,
                backgroundColor = scheme.surfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Interactive category badge
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (hasCustomOverride) scheme.primaryContainer else scheme.surfaceContainerHigh
                    )
                    .roundedClickable(RoundedCornerShape(10.dp), onClick = onSelectCategory)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = category,
                    modifier = Modifier.widthIn(max = 108.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasCustomOverride) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = "Change Category",
                    tint = if (hasCustomOverride) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Quick reset button if overridden
            if (hasCustomOverride) {
                IconButton(
                    onClick = onResetCategory,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reset to $defaultCategory",
                        tint = scheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
