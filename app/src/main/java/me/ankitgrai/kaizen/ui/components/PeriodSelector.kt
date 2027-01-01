package me.ankitgrai.kaizen.ui.components

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.ui.design.SelectableChip
import me.ankitgrai.kaizen.ui.theme.KaizenTheme

@Composable
fun PeriodSelector(
    selectedPeriod: UsagePeriod,
    onPeriodSelected: (UsagePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                RoundedCornerShape(18.dp),
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        UsagePeriod.entries.forEach { period ->
            val selected = period == selectedPeriod
            SelectableChip(
                label = periodLabel(period),
                selected = selected,
                onClick = { onPeriodSelected(period) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                style = MaterialTheme.typography.labelMedium,
                selectedFontWeight = FontWeight.SemiBold,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                fill = true,
                role = Role.Tab,
                selectedContainer = MaterialTheme.colorScheme.primaryContainer,
                unselectedContainer = Color.Transparent,
                selectedContent = MaterialTheme.colorScheme.primary,
                unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun PeriodSelectorPreview() {
    KaizenTheme(darkTheme = true) {
        PeriodSelector(
            selectedPeriod = UsagePeriod.DAY,
            onPeriodSelected = {},
        )
    }
}

@Composable
private fun periodLabel(period: UsagePeriod): String = stringResource(
    when (period) {
        UsagePeriod.DAY -> R.string.period_day
        UsagePeriod.WEEK -> R.string.period_week
        UsagePeriod.MONTH -> R.string.period_month
    },
)
