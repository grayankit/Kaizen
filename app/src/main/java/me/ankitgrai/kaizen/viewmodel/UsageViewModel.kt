package me.ankitgrai.kaizen.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.ankitgrai.kaizen.AppGraph
import me.ankitgrai.kaizen.data.local.CustomCategoryEntity
import me.ankitgrai.kaizen.data.reel.AppReelCount
import me.ankitgrai.kaizen.data.reel.ReelHourHistory
import me.ankitgrai.kaizen.data.reel.ReelRepository
import me.ankitgrai.kaizen.data.usage.AppUsageInfo
import me.ankitgrai.kaizen.domain.AppCategory
import me.ankitgrai.kaizen.domain.categorizeApp
import me.ankitgrai.kaizen.ui.components.AppUsage
import me.ankitgrai.kaizen.ui.mapping.toAppUsage
import me.ankitgrai.kaizen.ui.mapping.toUnusedApp

class UsageViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val repository = AppGraph.usageRepository(application)
    private val reelRepository = ReelRepository(application)
    private val categoryRepository = AppGraph.categoryRepository(application)
    private var enabledReelApps: Set<String> = emptySet()

    val categories: StateFlow<List<String>> = categoryRepository.observeAllCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppCategory.defaultCategories
        )

    val customCategories: StateFlow<List<CustomCategoryEntity>> = categoryRepository.observeCustomCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val categoryOverrides: StateFlow<Map<String, String>> = categoryRepository.observeAppCategoryOverrides()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap()
        )

    private val _uiState = MutableStateFlow(UsageUiState())
    val uiState: StateFlow<UsageUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            categoryRepository.observeAppCategoryOverrides().collect { overrides ->
                _uiState.update { current ->
                    current.copy(
                        apps = current.apps.map { app ->
                            app.copy(category = overrides[app.packageName] ?: categorizeApp(app.packageName, app.name))
                        },
                        installedApps = current.installedApps.map { app ->
                            app.copy(category = overrides[app.packageName] ?: categorizeApp(app.packageName, app.name))
                        }
                    )
                }
            }
        }
    }

    private val _appDetailsState = MutableStateFlow(AppDetailsUiState())
    val appDetailsState: StateFlow<AppDetailsUiState> = _appDetailsState.asStateFlow()
    private var appDetailsLoad = 0

    private val _appHoursState = MutableStateFlow(AppHoursUiState())
    val appHoursState: StateFlow<AppHoursUiState> = _appHoursState.asStateFlow()
    private var appHoursLoad = 0

    private val _dayAppsState = MutableStateFlow(DayAppsUiState())
    val dayAppsState: StateFlow<DayAppsUiState> = _dayAppsState.asStateFlow()

    private val _periodAppsState = MutableStateFlow(PeriodAppsUiState())
    val periodAppsState: StateFlow<PeriodAppsUiState> = _periodAppsState.asStateFlow()

    private val _historyState = MutableStateFlow(HistoryUiState())
    val historyState: StateFlow<HistoryUiState> = _historyState.asStateFlow()

    private val _dayHoursState = MutableStateFlow(DayHoursUiState())
    val dayHoursState: StateFlow<DayHoursUiState> = _dayHoursState.asStateFlow()

    private val _reelCountsToday = MutableStateFlow<List<AppReelCount>>(emptyList())
    val reelCountsToday: StateFlow<List<AppReelCount>> = _reelCountsToday.asStateFlow()

    private val _reelDays = MutableStateFlow<Map<LocalDate, List<AppReelCount>>>(emptyMap())
    val reelDays: StateFlow<Map<LocalDate, List<AppReelCount>>> = _reelDays.asStateFlow()

    private val _reelHours = MutableStateFlow(ReelHourHistory())
    val reelHours: StateFlow<ReelHourHistory> = _reelHours.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            refreshToday(force)
        }
    }

    fun refreshReel(enabledApps: Set<String>) {
        enabledReelApps = enabledApps
        viewModelScope.launch { refreshReelNow() }
    }

    fun refreshHistory(force: Boolean = false, days: Int = 90) {
        viewModelScope.launch {
            refreshHistoryNow(force, days)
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
                )
            }
        }
    }

    fun loadDayHours(date: LocalDate) {
        viewModelScope.launch {
            _dayHoursState.value = DayHoursUiState(date = date, isLoading = true)
            try {
                val hours = repository.getHourlyDeviceUsage(date)
                if (_dayHoursState.value.date != date) return@launch
                _dayHoursState.value = DayHoursUiState(
                    date = date,
                    isLoading = false,
                    hours = hours,
                    available = hours.isNotEmpty(),
                )
            } catch (_: Exception) {
                if (_dayHoursState.value.date != date) return@launch
                _dayHoursState.value = DayHoursUiState(date = date, isLoading = false)
            }
        }
    }

    fun loadMostUsed(date: LocalDate, limit: Int = 5) {
        viewModelScope.launch {
            _dayAppsState.value = _dayAppsState.value.copy(date = date, isLoading = true)
            try {
                val apps = topApps(date, date, limit)
                if (_dayAppsState.value.date != date) return@launch
                _dayAppsState.value = DayAppsUiState(date = date, apps = apps)
            } catch (_: Exception) {
                if (_dayAppsState.value.date == date) {
                    _dayAppsState.value = DayAppsUiState(date = date)
                }
            }
        }
    }

    fun loadMostUsedForPeriod(
        startDate: LocalDate,
        endDate: LocalDate,
        limit: Int = 5,
    ) {
        viewModelScope.launch {
            _periodAppsState.value = PeriodAppsUiState(
                startDate = startDate,
                endDate = endDate,
                isLoading = true,
            )
            try {
                val apps = topApps(startDate, endDate, limit)
                if (!isCurrentPeriod(startDate, endDate)) return@launch
                _periodAppsState.value = PeriodAppsUiState(
                    startDate = startDate,
                    endDate = endDate,
                    apps = apps,
                )
            } catch (_: Exception) {
                if (isCurrentPeriod(startDate, endDate)) {
                    _periodAppsState.value = PeriodAppsUiState(
                        startDate = startDate,
                        endDate = endDate,
                    )
                }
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
            } catch (exception: Exception) {
                if (load != appDetailsLoad) return@launch
                _appDetailsState.value = AppDetailsUiState(
                    error = exception.message ?: "Unable to load app usage history.",
                )
            }
        }
    }

    private suspend fun refreshReelNow() {
        val enabledApps = enabledReelApps
        runCatching {
            _reelCountsToday.value = reelRepository.todayByApp(enabledApps)
            _reelDays.value = reelRepository.historyByDay(enabledApps)
            _reelHours.value = reelRepository.historyByHour(enabledApps)
        }
    }

    private suspend fun refreshToday(force: Boolean) {
        val hasAccess = repository.hasUsageAccess()
        if (!hasAccess) {
            _uiState.value = UsageUiState(
                hasUsageAccess = false,
                error = "Usage access is required.",
            )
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
            val installed = repository.getInstalledApps(force = true)
            val usageDays = repository.getDailyDeviceUsage(days = 2)
            val overrides = categoryRepository.getAppCategoryOverrides()
            val today = LocalDate.now()
            val screenTime = usageDays
                .firstOrNull { it.date == today }
                ?.totalUsageMillis
                ?: 0L
            val yesterdayUsage = usageDays
                .firstOrNull { it.date == today.minusDays(1) }
                ?.totalUsageMillis
            val usageByPackage = usage.associateBy { it.packageName }
            val totalUsage = screenTime.coerceAtLeast(1L)
            val usedApps = usage
                .filter { it.totalTimeInForeground > 0L }
                .map { it.toAppUsage(totalUsage, overrides[it.packageName]) }
                .sortedByDescending { it.totalUsageMillis }
            val allApps = installed
                .map { app ->
                    val appUsage = usageByPackage[app.packageName]
                    val override = overrides[app.packageName]
                    appUsage?.copy(appName = app.appName)?.toAppUsage(totalUsage, override)
                        ?: app.toUnusedApp(override)
                }
                .sortedWith(
                    compareByDescending<AppUsage> {
                        usageByPackage[it.packageName]?.totalTimeInForeground ?: 0L
                    }.thenBy { it.name.lowercase() },
                )
            _uiState.value = UsageUiState(
                isLoading = false,
                hasUsageAccess = true,
                apps = usedApps,
                installedApps = allApps,
                totalUsageMillis = screenTime,
                yesterdayUsageMillis = yesterdayUsage,
            )
        } catch (exception: Exception) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = exception.message ?: "Unable to load usage data.",
            )
        }
    }

    private suspend fun refreshHistoryNow(force: Boolean, days: Int = 90) {
        _historyState.value = _historyState.value.copy(
            isLoading = _historyState.value.days.isEmpty(),
            error = null,
        )
        try {
            _historyState.value = HistoryUiState(
                isLoading = false,
                days = repository.getDailyDeviceUsage(days, force),
            )
        } catch (exception: Exception) {
            _historyState.value = _historyState.value.copy(
                isLoading = false,
                error = exception.message ?: "Unable to load usage history.",
            )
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
            .map { it.toAppUsage(total, overrides[it.packageName]) }
            .sortedByDescending { it.totalUsageMillis }
            .take(limit)
    }

    private fun isCurrentPeriod(startDate: LocalDate, endDate: LocalDate): Boolean {
        return _periodAppsState.value.startDate == startDate &&
            _periodAppsState.value.endDate == endDate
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
