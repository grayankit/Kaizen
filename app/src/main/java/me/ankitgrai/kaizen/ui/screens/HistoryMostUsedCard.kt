package me.ankitgrai.kaizen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.Locale
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.formatShortDayMonth
import me.ankitgrai.kaizen.ui.design.MostUsedApps
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor
import me.ankitgrai.kaizen.viewmodel.PeriodAppsUiState

@Composable
internal fun HistoryMostUsedCard(
    selectedPeriod: UsagePeriod,
    periodDate: LocalDate,
    periodLabel: String,
    periodAppsState: PeriodAppsUiState,
    periodStart: LocalDate,
    periodEnd: LocalDate,
    locale: Locale,
    onAppClick: (String) -> Unit,
) {
    val ready = periodAppsState.startDate == periodStart &&
        periodAppsState.endDate == periodEnd
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chartSurfaceColor())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Most used apps",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = mostUsedSubtitle(selectedPeriod, periodDate, periodLabel, locale),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        MostUsedApps(
            apps = periodAppsState.apps,
            isLoading = !ready || periodAppsState.isLoading,
            emptyText = "No app usage recorded for this period.",
            onAppClick = { app ->
                if (app.packageName.isNotBlank()) onAppClick(app.packageName)
            },
            itemSpacing = 12.dp,
            emptyFontSize = 12.sp,
        )
    }
}

private fun mostUsedSubtitle(
    period: UsagePeriod,
    periodDate: LocalDate,
    periodLabel: String,
    locale: Locale,
): String = when (period) {
    UsagePeriod.DAY -> "Time used on ${periodDate.formatShortDayMonth(locale)}"
    UsagePeriod.WEEK -> "Time used from $periodLabel"
    UsagePeriod.MONTH -> "Time used in $periodLabel"
}
