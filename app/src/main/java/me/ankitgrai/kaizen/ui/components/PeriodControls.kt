package me.ankitgrai.kaizen.ui.components

import androidx.compose.ui.res.stringResource
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.ui.durationText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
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
import me.ankitgrai.kaizen.domain.periodLabel
import me.ankitgrai.kaizen.domain.shiftPeriod
import me.ankitgrai.kaizen.ui.theme.chartSurfaceColor

@Stable
class PeriodPagerState internal constructor(
    initialPeriod: UsagePeriod,
    initialDate: LocalDate,
    initialSelectedDate: LocalDate = initialDate,
) {
    var period by mutableStateOf(initialPeriod)
        private set
    var periodDate by mutableStateOf(initialDate)
        private set
    var selectedDate by mutableStateOf(initialSelectedDate)
        private set

    fun selectPeriod(choice: UsagePeriod, today: LocalDate) {
        period = choice
        val chosen = selectedDate.coerceAtMost(today)
        periodDate = chosen
        selectedDate = chosen
    }

    fun shift(steps: Long, today: LocalDate, clampToToday: Boolean = false) {
        val next = shiftPeriod(periodDate, period, steps)
        periodDate = next
        selectedDate = if (clampToToday) next.coerceAtMost(today) else next
    }

    fun selectDate(date: LocalDate) {
        selectedDate = date
    }

    fun jumpTo(date: LocalDate, today: LocalDate) {
        val chosen = date.coerceAtMost(today)
        periodDate = chosen
        selectedDate = chosen
    }

    fun jumpToDay(date: LocalDate, today: LocalDate) {
        val chosen = date.coerceAtMost(today)
        period = UsagePeriod.DAY
        periodDate = chosen
        selectedDate = chosen
    }
}

private val PeriodPagerStateSaver = listSaver<PeriodPagerState, Any>(
    save = { state ->
        listOf(
            state.period.name,
            state.periodDate.toEpochDay(),
            state.selectedDate.toEpochDay(),
        )
    },
    restore = { values ->
        PeriodPagerState(
            initialPeriod = UsagePeriod.valueOf(values[0] as String),
            initialDate = LocalDate.ofEpochDay(values[1] as Long),
            initialSelectedDate = LocalDate.ofEpochDay(values[2] as Long),
        )
    },
)

@Composable
fun rememberPeriodPagerState(
    today: LocalDate,
    initialPeriod: UsagePeriod = UsagePeriod.WEEK,
    key: Any? = Unit,
): PeriodPagerState {
    return rememberSaveable(key, saver = PeriodPagerStateSaver) {
        PeriodPagerState(initialPeriod, today)
    }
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
    val label = periodLabel(state.periodDate, state.period, locale)
    var picking by remember { mutableStateOf(false) }
    Box {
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
                label = label,
                canGoForward = canAdvance(state.periodDate, state.period, today),
                onPrevious = { state.shift(-1, today, clampToToday) },
                onNext = { state.shift(1, today, clampToToday) },
                onPick = { picking = true },
                pickDescription = pickDescription(state.period, label),
            )
        }
        if (picking) {
            PeriodPickerSheet(
                period = state.period,
                selected = state.selectedDate,
                today = today,
                locale = locale,
                onSelect = { date ->
                    state.jumpTo(date, today)
                    picking = false
                },
                onDismiss = { picking = false },
            )
        }
    }
}

@Composable
private fun pickDescription(period: UsagePeriod, label: String): String = stringResource(
    when (period) {
        UsagePeriod.DAY -> R.string.period_choose_day_desc
        UsagePeriod.WEEK -> R.string.period_choose_week_desc
        UsagePeriod.MONTH -> R.string.period_choose_month_desc
    },
    label,
)

@Composable
fun PeriodSummaryCard(
    period: UsagePeriod,
    totalMillis: Long,
    averageMillis: Long,
    recordedEmpty: Boolean,
    loading: Boolean,
    error: String?,
    modifier: Modifier = Modifier,
    loadingCaption: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    val heading = periodUsageHeading(period)
    val resolvedLoadingCaption = loadingCaption ?: stringResource(R.string.period_fetching_usage)
    val caption = periodSummaryCaption(
        loading = loading,
        error = error,
        recordedEmpty = recordedEmpty,
        averageMillis = averageMillis,
        loadingCaption = resolvedLoadingCaption,
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(chartSurfaceColor())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = heading,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (loading) {
                stringResource(R.string.loading_dots)
            } else {
                durationText(totalMillis)
            },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = caption,
            color = if (error != null && !loading) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            style = MaterialTheme.typography.bodySmall,
        )
        if (error != null && !loading && onRetry != null) {
            TextButton(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
private fun periodUsageHeading(period: UsagePeriod): String = stringResource(
    when (period) {
        UsagePeriod.DAY -> R.string.period_daily_usage
        UsagePeriod.WEEK -> R.string.period_weekly_usage
        UsagePeriod.MONTH -> R.string.period_monthly_usage
    },
)

@Composable
private fun periodSummaryCaption(
    loading: Boolean,
    error: String?,
    recordedEmpty: Boolean,
    averageMillis: Long,
    loadingCaption: String,
): String {
    if (loading) return loadingCaption
    if (error != null) return error
    if (recordedEmpty) return stringResource(R.string.period_no_usage_recorded)
    return stringResource(R.string.period_daily_average, durationText(averageMillis))
}
