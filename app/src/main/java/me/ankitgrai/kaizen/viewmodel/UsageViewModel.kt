package me.ankitgrai.kaizen.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.ankitgrai.kaizen.R
import me.ankitgrai.kaizen.AppGraph
import me.ankitgrai.kaizen.data.local.CustomCategoryEntity
import me.ankitgrai.kaizen.data.reel.AppReelCount
import me.ankitgrai.kaizen.data.reel.ReelHourHistory
import me.ankitgrai.kaizen.data.reel.ReelRepository
import me.ankitgrai.kaizen.data.usage.AppUsageInfo
import me.ankitgrai.kaizen.domain.AppCategory
import me.ankitgrai.kaizen.domain.categorizeApp
import me.ankitgrai.kaizen.domain.weeklyCheckIn
import me.ankitgrai.kaizen.ui.components.AppUsage
import me.ankitgrai.kaizen.ui.mapping.toAppUsage
import me.ankitgrai.kaizen.ui.mapping.toUnusedApp
import me.ankitgrai.kaizen.ui.durationText
import me.ankitgrai.kaizen.ui.usageDurationText

class UsageViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val repository = AppGraph.usageRepository(application)
    private val reelRepository = ReelRepository(application)
    private val categoryRepository = AppGraph.categoryRepository(application)
    private var enabledReelApps: Set<String> = emptySet()

    val customCategories: StateFlow<List<CustomCategoryEntity>> = categoryRepository.observeCustomCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val categories: StateFlow<List<String>> = customCategories
        .map { custom -> AppCategory.defaultCategories + custom.map { it.name } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppCategory.defaultCategories
        )

    val categoryOverrides: StateFlow<Map<String, String>> = categoryRepository.observeAppCategoryOverrides()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap()
        )

    private val _uiState = MutableStateFlow(UsageUiState())
    val uiState: StateFlow<UsageUiState> = _uiState.asStateFlow()

    private val _appDetailsState = MutableStateFlow(AppDetailsUiState())
    val appDetailsState: StateFlow<AppDetailsUiState> = _appDetailsState.asStateFlow()
    private var appDetailsLoad = 0

    private val _appHoursState = MutableStateFlow(AppHoursUiState())
    val appHoursState: StateFlow<AppHoursUiState> = _appHoursState.asStateFlow()
    private var appHoursLoad = 0

    private val _dayAppsState = MutableStateFlow(DayAppsUiState())
    val dayAppsState: StateFlow<DayAppsUiState> = _dayAppsState.asStateFlow()
    private var dayAppsLoad = 0

    private val _periodAppsState = MutableStateFlow(PeriodAppsUiState())
    val periodAppsState: StateFlow<PeriodAppsUiState> = _periodAppsState.asStateFlow()
    private var periodAppsLoad = 0

    private val _historyState = MutableStateFlow(HistoryUiState())
    val historyState: StateFlow<HistoryUiState> = _historyState.asStateFlow()
    private var historyLoad = 0

    private val _weeklyCheckInState = MutableStateFlow(WeeklyCheckInUiState())
    val weeklyCheckInState: StateFlow<WeeklyCheckInUiState> = _weeklyCheckInState.asStateFlow()
    private var weeklyCheckInLoad = 0

    private val _dayHoursState = MutableStateFlow(DayHoursUiState())
    val dayHoursState: StateFlow<DayHoursUiState> = _dayHoursState.asStateFlow()
    private var dayHoursLoad = 0

    private val _reelCountsToday = MutableStateFlow<List<AppReelCount>>(emptyList())
    val reelCountsToday: StateFlow<List<AppReelCount>> = _reelCountsToday.asStateFlow()

    private val _reelDays = MutableStateFlow<Map<LocalDate, List<AppReelCount>>>(emptyMap())
    val reelDays: StateFlow<Map<LocalDate, List<AppReelCount>>> = _reelDays.asStateFlow()

    private val _reelHours = MutableStateFlow(ReelHourHistory())
    val reelHours: StateFlow<ReelHourHistory> = _reelHours.asStateFlow()
    private var reelLoad = 0
    private var reelHoursLoad = 0
    private var todayLoad = 0

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        viewModelScope.launch {
            categoryOverrides.collect { overrides ->
                _uiState.update { current ->
                    current.copy(
                        apps = current.apps.withCategories(overrides),
                        installedApps = current.installedApps.withCategories(overrides)
                    )
                }
                _dayAppsState.update { current ->
                    current.copy(apps = current.apps.withCategories(overrides))
                }
                _periodAppsState.update { current ->
                    current.copy(apps = current.apps.withCategories(overrides))
                }
            }
        }
    }

    private fun List<AppUsage>.withCategories(
        overrides: Map<String, String>,
    ): List<AppUsage> = map { app ->
        app.copy(
            category = overrides[app.packageName]
                ?: categorizeApp(app.packageName, app.name)
        )
    }

    fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            refreshToday(force)
        }
    }

    fun refreshReel(enabledApps: Set<String>) {
        enabledReelApps = enabledApps
        viewModelScope.launch { refreshReelNow() }
    }

    fun loadReelHours(
        date: LocalDate,
        enabledApps: Set<String> = enabledReelApps,
    ) {
        val load = ++reelHoursLoad
        viewModelScope.launch {
            runCatching { reelRepository.historyByHour(date, enabledApps) }
                .onSuccess { hours ->
                    if (load == reelHoursLoad) _reelHours.value = hours
                }
        }
    }

    fun refreshHistory(force: Boolean = false, days: Int = 90) {
        viewModelScope.launch {
            refreshHistoryNow(force, days)
        }
    }

    fun refreshWeeklyCheckIn(enabledApps: Set<String>) {
        viewModelScope.launch {
            refreshWeeklyCheckInNow(enabledApps)
        }
    }

    suspend fun refreshAll() {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        try {
            refreshToday(force = true)
            refreshHistoryNow(force = false)
            refreshReelNow()
        } finally {
            _isRefreshing.value = false
        }
    }

    fun openUsageAccessSettings() {
        repository.openUsageAccessSettings()
    }

    fun loadAppHours(packageName: String, date: LocalDate) {
        val load = ++appHoursLoad
        viewModelScope.launch {
            _appHoursState.value = AppHoursUiState(
                packageName = packageName,
                date = date,
                isLoading = true,
            )
            try {
                val usage = repository.getAppHourlyUsage(packageName, date)
                if (load != appHoursLoad) return@launch
                _appHoursState.value = AppHoursUiState(
                    packageName = packageName,
                    date = date,
                    hours = usage.hours,
                    available = usage.available,
                )
            } catch (_: Exception) {
                if (load != appHoursLoad) return@launch
                _appHoursState.value = AppHoursUiState(
                    packageName = packageName,
                    date = date,
                    error = getApplication<Application>().getString(R.string.error_load_hourly),
                )
            }
        }
    }

    fun loadDayHours(date: LocalDate) {
        val load = ++dayHoursLoad
        viewModelScope.launch {
            _dayHoursState.value = DayHoursUiState(date = date, isLoading = true)
            try {
                val hours = repository.getHourlyDeviceUsage(date)
                if (load != dayHoursLoad) return@launch
                _dayHoursState.value = DayHoursUiState(
                    date = date,
                    isLoading = false,
                    hours = hours,
                    available = hours.isNotEmpty(),
                )
            } catch (_: Exception) {
                if (load != dayHoursLoad) return@launch
                _dayHoursState.value = DayHoursUiState(
                    date = date,
                    isLoading = false,
                    error = getApplication<Application>().getString(R.string.error_load_hourly),
                )
            }
        }
    }

    fun loadMostUsed(date: LocalDate, limit: Int = 5) {
        val load = ++dayAppsLoad
        viewModelScope.launch {
            _dayAppsState.value = _dayAppsState.value.copy(
                date = date,
                isLoading = true,
                error = null,
            )
            try {
                val apps = topApps(date, date, limit)
                if (load != dayAppsLoad) return@launch
                _dayAppsState.value = DayAppsUiState(date = date, apps = apps)
            } catch (_: Exception) {
                if (load != dayAppsLoad) return@launch
                _dayAppsState.value = DayAppsUiState(
                    date = date,
                    error = getApplication<Application>().getString(R.string.error_load_app_usage),
                )
            }
        }
    }

    fun loadMostUsedForPeriod(
        startDate: LocalDate,
        endDate: LocalDate,
        limit: Int = 5,
    ) {
        val load = ++periodAppsLoad
        viewModelScope.launch {
            _periodAppsState.value = PeriodAppsUiState(
                startDate = startDate,
                endDate = endDate,
                isLoading = true,
            )
            try {
                val apps = topApps(startDate, endDate, limit)
                if (load != periodAppsLoad) return@launch
                _periodAppsState.value = PeriodAppsUiState(
                    startDate = startDate,
                    endDate = endDate,
                    apps = apps,
                )
            } catch (_: Exception) {
                if (load != periodAppsLoad) return@launch
                _periodAppsState.value = PeriodAppsUiState(
                    startDate = startDate,
                    endDate = endDate,
                    error = getApplication<Application>().getString(R.string.error_load_app_usage),
                )
            }
        }
    }

    fun loadAppDetails(packageName: String) {
        val load = ++appDetailsLoad
        viewModelScope.launch {
            _appDetailsState.value = AppDetailsUiState(isLoading = true)
            try {
                val history = repository.getAppUsageHistory(packageName)
                if (load != appDetailsLoad) return@launch
                _appDetailsState.value = AppDetailsUiState(history = history)
            } catch (_: Exception) {
                if (load != appDetailsLoad) return@launch
                _appDetailsState.value = AppDetailsUiState(
                    error = getApplication<Application>().getString(R.string.error_load_app_history),
                )
            }
        }
    }

    private suspend fun refreshReelNow() {
        val load = ++reelLoad
        val enabledApps = enabledReelApps
        runCatching {
            val counts = reelRepository.todayByApp(enabledApps)
            val days = reelRepository.historyByDay(enabledApps)
            if (load != reelLoad) return
            _reelCountsToday.value = counts
            _reelDays.value = days
        }
    }

    private suspend fun refreshToday(force: Boolean) {
        val load = ++todayLoad
        val hasAccess = repository.hasUsageAccess()
        if (!hasAccess) {
            if (load == todayLoad) {
                _uiState.value = UsageUiState(
                    hasUsageAccess = false,
                    error = getApplication<Application>().getString(R.string.error_usage_access_required),
                )
            }
            return
        }
        val hasContent = _uiState.value.apps.isNotEmpty() ||
            _uiState.value.installedApps.isNotEmpty()
        _uiState.value = _uiState.value.copy(
            isLoading = !hasContent,
            hasUsageAccess = true,
            error = null,
        )
        try {
            val usage = repository.refreshUsage(force)
            if (load != todayLoad) return
            val installed = repository.getInstalledApps(force = force)
            if (load != todayLoad) return
            val usageDays = repository.getDailyDeviceUsage(days = 2)
            if (load != todayLoad) return
            val metrics = repository.getDailyDeviceMetrics(days = 7)
            if (load != todayLoad) return
            val overrides = categoryRepository.getAppCategoryOverrides()
            val today = LocalDate.now()
            val screenTime = usageDays
                .firstOrNull { it.date == today }
                ?.totalUsageMillis
                ?: 0L
            val yesterdayUsage = usageDays
                .firstOrNull { it.date == today.minusDays(1) }
                ?.totalUsageMillis
            val todayMetrics = metrics.firstOrNull { it.date == today }
            val averageUnlocks = if (metrics.isNotEmpty()) {
                (metrics.sumOf { it.unlockCount }.toDouble() / metrics.size).roundToInt()
            } else {
                null
            }
            val usageByPackage = usage.associateBy { it.packageName }
            val totalUsage = screenTime.coerceAtLeast(1L)
            val usedApps = usage
                .filter { it.totalTimeInForeground > 0L }
                .map { it.toAppUsage(totalUsage, overrides[it.packageName]) { ms ->
                    getApplication<Application>().usageDurationText(ms)
                } }
                .sortedByDescending { it.totalUsageMillis }
            val allApps = installed
                .map { app ->
                    val appUsage = usageByPackage[app.packageName]
                    val override = overrides[app.packageName]
                    appUsage?.copy(appName = app.appName)?.toAppUsage(totalUsage, override) { ms ->
                        getApplication<Application>().usageDurationText(ms)
                    }
                        ?: app.toUnusedApp(override) { ms ->
                        getApplication<Application>().durationText(ms)
                    }
                }
                .sortedWith(
                    compareByDescending<AppUsage> {
                        usageByPackage[it.packageName]?.totalTimeInForeground ?: 0L
                    }.thenBy { it.name.lowercase() },
                )
            if (load != todayLoad) return
            _uiState.value = UsageUiState(
                isLoading = false,
                hasUsageAccess = true,
                apps = usedApps,
                installedApps = allApps,
                totalUsageMillis = screenTime,
                yesterdayUsageMillis = yesterdayUsage,
                todayUnlocks = todayMetrics?.unlockCount,
                firstPickupMinute = todayMetrics?.firstPickupMinute,
                averageUnlocks7d = averageUnlocks,
                unlockAverageDays = metrics.size.takeIf { it > 0 },
            )
        } catch (_: Exception) {
            if (load == todayLoad) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = getApplication<Application>().getString(R.string.error_load_usage),
                )
            }
        }
    }

    private suspend fun refreshWeeklyCheckInNow(enabledApps: Set<String>) {
        val load = ++weeklyCheckInLoad
        _weeklyCheckInState.update { current ->
            current.copy(isLoading = current.summary == null, error = null)
        }
        try {
            val today = LocalDate.now()
            val thisWeekStart = today.with(DayOfWeek.MONDAY)
            val lastWeekStart = thisWeekStart.minusWeeks(1)
            val lastWeekEnd = thisWeekStart.minusDays(1)
            val deviceDays = repository.getDailyDeviceUsage(days = 90)
            val metrics = repository.getDailyDeviceMetrics(days = 15)
            val thisWeekApp = repository.getTopAppsBetween(thisWeekStart, today)
                .maxByOrNull { it.totalTimeInForeground }
                ?.appName
            val lastWeekApp = repository.getTopAppsBetween(lastWeekStart, lastWeekEnd)
                .maxByOrNull { it.totalTimeInForeground }
                ?.appName
            val reelDays = reelRepository.historyByDay(enabledApps)
            val reelSwipesByDate = reelDays.mapValues { (_, counts) ->
                counts.sumOf { it.count }
            }
            val summary = weeklyCheckIn(
                today = today,
                deviceDays = deviceDays,
                metrics = metrics,
                reelSwipesByDate = reelSwipesByDate,
                thisWeekMostUsedApp = thisWeekApp,
                lastWeekMostUsedApp = lastWeekApp,
            )
            if (load != weeklyCheckInLoad) return
            _weeklyCheckInState.value = WeeklyCheckInUiState(summary = summary)
        } catch (_: Exception) {
            if (load == weeklyCheckInLoad) {
                _weeklyCheckInState.update { current ->
                    current.copy(
                        isLoading = false,
                        error = getApplication<Application>().getString(R.string.error_load_weekly_checkin),
                    )
                }
            }
        }
    }

    private suspend fun refreshHistoryNow(force: Boolean, days: Int = 90) {
        val load = ++historyLoad
        _historyState.value = _historyState.value.copy(
            isLoading = _historyState.value.days.isEmpty(),
            error = null,
        )
        try {
            val days = repository.getDailyDeviceUsage(days, force)
            if (load != historyLoad) return
            _historyState.value = HistoryUiState(
                isLoading = false,
                days = days,
            )
        } catch (_: Exception) {
            if (load == historyLoad) {
                _historyState.value = _historyState.value.copy(
                    isLoading = false,
                    error = getApplication<Application>().getString(R.string.error_load_history),
                )
            }
        }
    }

    private suspend fun topApps(
        start: LocalDate,
        end: LocalDate,
        limit: Int,
    ): List<AppUsage> {
        val apps = repository.getTopAppsBetween(start, end)
        val overrides = categoryRepository.getAppCategoryOverrides()
        val total = apps.sumOf(AppUsageInfo::totalTimeInForeground).coerceAtLeast(1L)
        return apps
            .map { it.toAppUsage(total, overrides[it.packageName]) { ms ->
                getApplication<Application>().usageDurationText(ms)
            } }
            .sortedByDescending { it.totalUsageMillis }
            .take(limit)
    }

    fun addCategory(name: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val result = categoryRepository.addCategory(name)
            onResult(result)
        }
    }

    fun deleteCategory(name: String) {
        viewModelScope.launch {
            categoryRepository.deleteCategory(name)
        }
    }

    fun setAppCategory(packageName: String, categoryName: String) {
        viewModelScope.launch {
            categoryRepository.setAppCategory(packageName, categoryName)
        }
    }

    fun resetAppCategory(packageName: String) {
        viewModelScope.launch {
            categoryRepository.resetAppCategory(packageName)
        }
    }
}
