package me.ankitgrai.kaizen.ui.components

import me.ankitgrai.kaizen.ui.categoryDisplayName
import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.domain.AppCategory
import me.ankitgrai.kaizen.ui.design.SelectableChip

val APP_CATEGORIES = AppCategory.labels

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryFilter(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    categories: List<String> = APP_CATEGORIES,
    onAddCategoryClick: (() -> Unit)? = null,
) {
    val addCategoryDescription = stringResource(R.string.add_category)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        categories.forEach { category ->
            val selected = category == selectedCategory
            SelectableChip(
                label = categoryDisplayName(category),
                selected = selected,
                onClick = { onCategorySelected(category) },
                selectedContainer = MaterialTheme.colorScheme.primaryContainer,
                unselectedContainer = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContent = MaterialTheme.colorScheme.primary,
                unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
                selectedFontWeight = FontWeight.SemiBold,
            )
        }
        if (onAddCategoryClick != null) {
            SelectableChip(
                label = "+",
                selected = false,
                onClick = onAddCategoryClick,
                selectedContainer = MaterialTheme.colorScheme.primaryContainer,
                unselectedContainer = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContent = MaterialTheme.colorScheme.primary,
                unselectedContent = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                selectedFontWeight = FontWeight.Bold,
                unselectedFontWeight = FontWeight.Bold,
                role = null,
                modifier = Modifier.semantics {
                    contentDescription = addCategoryDescription
                    role = Role.Button
                },
            )
        }
    }
}

@Preview
@Composable
private fun CategoryFilterPreview() {
    CategoryFilter(
        selectedCategory = "All",
        onCategorySelected = {}
    )
}
