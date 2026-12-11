package me.ankitgrai.kaizen.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.Locale
import me.ankitgrai.kaizen.domain.UsagePeriod
import me.ankitgrai.kaizen.domain.canAdvance
import me.ankitgrai.kaizen.domain.formatDuration
import me.ankitgrai.kaizen.domain.periodLabel
import me.ankitgrai.kaizen.domain.shiftPeriod
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor

@Stable
class PeriodPagerState internal constructor(
    initialPeriod: UsagePeriod,
    initialDate: LocalDate,
) {
    var period by mutableStateOf(initialPeriod)
        private set
    var periodDate by mutableStateOf(initialDate)
        private set
    var selectedDate by mutableStateOf(initialDate)
        private set

    fun selectPeriod(choice: UsagePeriod, today: LocalDate) {
        period = choice
        periodDate = today
        selectedDate = today
    }

    fun shift(steps: Long, today: LocalDate, clampToToday: Boolean = false) {
        val next = shiftPeriod(periodDate, period, steps)
        periodDate = next
        selectedDate = if (clampToToday) next.coerceAtMost(today) else next
    }

    fun selectDate(date: LocalDate) {
        selectedDate = date
    }
}

@Composable
fun rememberPeriodPagerState(
    today: LocalDate,
    initialPeriod: UsagePeriod = UsagePeriod.WEEK,
    key: Any? = Unit,
): PeriodPagerState {
    return remember(key) { PeriodPagerState(initialPeriod, today) }
}

@Composable
fun PeriodControls(
    state: PeriodPagerState,
    today: LocalDate,
    locale: Locale,
    modifier: Modifier = Modifier,
    spacing: Dp = 18.dp,
    clampToToday: Boolean = false,
    summary: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        PeriodSelector(
            selectedPeriod = state.period,
            onPeriodSelected = { state.selectPeriod(it, today) },
            modifier = Modifier.fillMaxWidth(),
        )
        summary?.invoke()
        PeriodNavigation(
            label = periodLabel(state.periodDate, state.period, locale),
            canGoForward = canAdvance(state.periodDate, state.period, today),
            onPrevious = { state.shift(-1, today, clampToToday) },
            onNext = { state.shift(1, today, clampToToday) },
        )
    }
}

@Composable
fun PeriodSummaryCard(
    period: UsagePeriod,
    totalMillis: Long,
    averageMillis: Long,
    recordedEmpty: Boolean,
    loading: Boolean,
    error: String?,
    modifier: Modifier = Modifier,
    loadingCaption: String = "Fetching usage",
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chartSurfaceColor())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = periodUsageHeading(period),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (loading) "Loading..." else formatDuration(totalMillis),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = periodSummaryCaption(
                loading = loading,
                error = error,
                recordedEmpty = recordedEmpty,
                averageMillis = averageMillis,
                loadingCaption = loadingCaption,
            ),
            color = if (error != null && !loading) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontSize = 11.sp,
        )
    }
}

private fun periodUsageHeading(period: UsagePeriod): String = when (period) {
    UsagePeriod.DAY -> "DAILY USAGE"
    UsagePeriod.WEEK -> "WEEKLY USAGE"
    UsagePeriod.MONTH -> "MONTHLY USAGE"
}

private fun periodSummaryCaption(
    loading: Boolean,
    error: String?,
    recordedEmpty: Boolean,
    averageMillis: Long,
    loadingCaption: String,
): String {
    if (loading) return loadingCaption
    if (error != null) return error
    if (recordedEmpty) return "No recorded usage available for this period"
    return "Average per recorded day: ${formatDuration(averageMillis)}"
}
