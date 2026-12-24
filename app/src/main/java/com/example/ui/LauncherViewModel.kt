package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppRegistryRepository
import com.example.data.PreferencesRepository
import com.example.data.SystemStatusRepository
import com.example.model.ActiveOverlay
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.CategorySection
import com.example.model.FocusSessionState
import com.example.model.FontScalePreset
import com.example.model.HomeTab
import com.example.model.LauncherPreferences
import com.example.model.LauncherUiState
import com.example.model.RawAppEntry
import com.example.model.SystemStatus
import com.example.model.TowerDayBlock
import com.example.model.TowerStats
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LauncherViewModel(
    private val appRegistry: AppRegistryRepository,
    private val preferencesRepo: PreferencesRepository,
    private val systemStatusRepo: SystemStatusRepository,
) : ViewModel() {

    private val rawAppsFlow = MutableStateFlow<List<RawAppEntry>>(emptyList())
    private val isLoadingAppsFlow = MutableStateFlow(true)
    private val activeTabFlow = MutableStateFlow(HomeTab.HOME)
    private val selectedCategoryFlow = MutableStateFlow<AppCategory?>(null)
    private val searchQueryFlow = MutableStateFlow("")
    private val isDrawerOpenFlow = MutableStateFlow(false)
    private val autoFocusSearchFlow = MutableStateFlow(false)
    private val isReorderModeFlow = MutableStateFlow(false)
    private val selectedFocusDurationFlow = MutableStateFlow(30)
    private val focusTickMillisFlow = MutableStateFlow(System.currentTimeMillis())
    private val activeOverlayFlow = MutableStateFlow<ActiveOverlay>(ActiveOverlay.None)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val defaultLauncherTickFlow = MutableStateFlow(0)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val dateFormatter = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    private val shortDayFormatter = SimpleDateFormat("EEE", Locale.getDefault())
    private val clock24Formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val clock12Formatter = SimpleDateFormat("h:mm", Locale.getDefault())

    private var previousSearchLength = 0
    private var lastAutoLaunchedKey: String? = null
    private var focusTickerJob: Job? = null

    init {
        refreshInstalledApps(allowSeed = true)

        appRegistry.observePackageChanges()
            .onEach { refreshInstalledApps(allowSeed = false) }
            .launchIn(viewModelScope)

        // Start/stop 1-second timer only while an active focus session exists (zero idle CPU!)
        preferencesRepo.preferencesFlow
            .onEach { prefs ->
                if (prefs.focusEndTimeMillis > System.currentTimeMillis()) {
                    ensureFocusTickerRunning(prefs.focusEndTimeMillis, prefs.focusDurationMinutes)
                } else {
                    stopFocusTicker()
                }
            }
            .launchIn(viewModelScope)

        val coreDataFlow = combine(
            rawAppsFlow,
            isLoadingAppsFlow,
            preferencesRepo.preferencesFlow,
            systemStatusRepo.observeSystemStatus(),
            focusTickMillisFlow,
        ) { rawApps, loading, prefs, status, tickMillis ->
            CoreSnapshot(rawApps, loading, prefs, status, tickMillis)
        }

        val uiControlsFlow = combine(
            activeTabFlow,
            selectedCategoryFlow,
            searchQueryFlow,
            isDrawerOpenFlow,
            autoFocusSearchFlow,
        ) { tab, category, query, drawerOpen, autoFocus ->
            NavControls(tab, category, query, drawerOpen, autoFocus)
        }

        val extraControlsFlow = combine(
            isReorderModeFlow,
            selectedFocusDurationFlow,
            activeOverlayFlow,
            statusMessageFlow,
            defaultLauncherTickFlow,
        ) { reorder, focusMins, overlay, msg, _ ->
            ExtraControls(reorder, focusMins, overlay, msg)
        }

        combine(coreDataFlow, uiControlsFlow, extraControlsFlow) { core, nav, extra ->
            buildUiState(core, nav, extra)
        }
            .flowOn(Dispatchers.Default)
            .onEach { state -> _uiState.value = state }
            .launchIn(viewModelScope)
    }

    private fun ensureFocusTickerRunning(endMillis: Long, durationMins: Int) {
        if (focusTickerJob?.isActive == true) return
        focusTickerJob = viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                focusTickMillisFlow.value = now
                if (now >= endMillis) {
                    completeFocusSession(durationMins)
                    break
                }
                delay(1000L)
            }
        }
    }

    private fun stopFocusTicker() {
        focusTickerJob?.cancel()
        focusTickerJob = null
    }

    fun refreshInstalledApps(allowSeed: Boolean = false) {
        viewModelScope.launch {
            if (rawAppsFlow.value.isEmpty()) isLoadingAppsFlow.value = true
            val apps = appRegistry.loadInstalledApps()
            rawAppsFlow.value = apps
            isLoadingAppsFlow.value = false

            if (allowSeed && apps.isNotEmpty()) {
                val prefs = preferencesRepo.preferencesFlow.first()
                if (!prefs.hasCompletedInitialSeed && prefs.pinnedKeys.isEmpty()) {
                    val seeded = appRegistry.pickEssentialSeedKeys(apps)
                    if (seeded.isNotEmpty()) {
                        preferencesRepo.setPinnedKeys(seeded, markSeeded = true)
                    }
                }
            }
            refreshDefaultLauncherStatus()
        }
    }

    fun seedEssentialsNow() {
        viewModelScope.launch {
            val apps = rawAppsFlow.value
            if (apps.isEmpty()) return@launch
            val seeded = appRegistry.pickEssentialSeedKeys(apps)
            if (seeded.isNotEmpty()) {
                preferencesRepo.setPinnedKeys(seeded, markSeeded = true)
            }
        }
    }

    fun refreshDefaultLauncherStatus() {
        defaultLauncherTickFlow.update { it + 1 }
    }

    fun createDefaultLauncherIntent() = appRegistry.createDefaultLauncherIntent()

    fun selectTab(tab: HomeTab) {
        activeTabFlow.value = tab
        if (tab != HomeTab.HOME) isReorderModeFlow.value = false
    }

    fun selectCategory(category: AppCategory?) {
        selectedCategoryFlow.value = category
    }

    fun selectFocusDuration(minutes: Int) {
        selectedFocusDurationFlow.value = minutes.coerceIn(5, 360)
    }

    fun startFocusSession(durationMinutes: Int = selectedFocusDurationFlow.value) {
        val clamped = durationMinutes.coerceIn(5, 360)
        val endMillis = System.currentTimeMillis() + clamped * 60_000L
        selectedFocusDurationFlow.value = clamped
        focusTickMillisFlow.value = System.currentTimeMillis()
        activeTabFlow.value = HomeTab.FOCUS
        viewModelScope.launch {
            preferencesRepo.startFocusSession(clamped, endMillis)
        }
    }

    fun triggerParachuteExit() {
        stopFocusTicker()
        activeOverlayFlow.value = ActiveOverlay.None
        viewModelScope.launch {
            preferencesRepo.clearFocusSession()
            statusMessageFlow.value = "Session ended cleanly"
        }
    }

    private fun completeFocusSession(durationMinutes: Int) {
        stopFocusTicker()
        viewModelScope.launch {
            preferencesRepo.recordCompletedFocusSession(
                durationMinutes = durationMinutes,
                todayEpochDay = currentLocalEpochDay(),
            )
            statusMessageFlow.value = "Session complete — floor added to your Tower"
            activeTabFlow.value = HomeTab.TOWER
        }
    }

    fun openDrawer(focusSearch: Boolean = false) {
        autoFocusSearchFlow.value = focusSearch
        isReorderModeFlow.value = false
        isDrawerOpenFlow.value = true
    }

    fun closeDrawer() {
        autoFocusSearchFlow.value = false
        isDrawerOpenFlow.value = false
        searchQueryFlow.value = ""
        selectedCategoryFlow.value = null
        previousSearchLength = 0
        lastAutoLaunchedKey = null
    }

    fun updateSearchQuery(query: String) {
        val isTypingForward = query.length > previousSearchLength
        previousSearchLength = query.length
        searchQueryFlow.value = query

        if (query.isEmpty()) {
            lastAutoLaunchedKey = null
            return
        }

        val state = _uiState.value
        if (isTypingForward && state.settings.autoLaunchSingleMatch) {
            val normalized = query.trim().lowercase(Locale.ROOT)
            if (normalized.length >= 2) {
                val matches = state.visibleApps.filter { it.normalizedSearchKey.contains(normalized) }
                if (matches.size == 1) {
                    val soleMatch = matches.first()
                    if (soleMatch.stableKey != lastAutoLaunchedKey) {
                        lastAutoLaunchedKey = soleMatch.stableKey
                        launchApp(soleMatch, closeDrawerAfter = true)
                    }
                }
            }
        }
    }

    fun clearSearch() {
        searchQueryFlow.value = ""
        previousSearchLength = 0
        lastAutoLaunchedKey = null
    }

    fun launchApp(app: AppEntry, closeDrawerAfter: Boolean = true, bypassFocusCheck: Boolean = false) {
        val currentState = _uiState.value
        // Free Blockit Suitcase reminder when tapping a non-allowed app during an active Focus Session
        if (!bypassFocusCheck && currentState.focusSession.isActive && !app.isInSuitcase) {
            activeOverlayFlow.value = ActiveOverlay.FocusBlocked(app)
            return
        }

        val launched = appRegistry.launchApp(app)
        if (launched) {
            if (closeDrawerAfter && isDrawerOpenFlow.value) {
                closeDrawer()
            } else {
                searchQueryFlow.value = ""
                previousSearchLength = 0
                lastAutoLaunchedKey = null
            }
        } else {
            statusMessageFlow.value = "Unable to open ${app.displayLabel}"
        }
    }

    fun openDialer() {
        if (!appRegistry.openDialer()) statusMessageFlow.value = "No phone app found"
    }

    fun openCamera() {
        if (!appRegistry.openCamera()) statusMessageFlow.value = "No camera app found"
    }

    fun openClock() {
        appRegistry.openClock()
    }

    fun openCalendar() {
        appRegistry.openCalendar()
    }

    fun openAppInfo(app: AppEntry) {
        dismissOverlay()
        if (!appRegistry.openAppInfo(app.packageName)) statusMessageFlow.value = "Unable to open app info"
    }

    fun openSettings() {
        activeOverlayFlow.value = ActiveOverlay.Settings
    }

    fun openAppActions(app: AppEntry) {
        activeOverlayFlow.value = ActiveOverlay.AppActions(app)
    }

    fun openRenameDialog(app: AppEntry) {
        activeOverlayFlow.value = ActiveOverlay.RenameDialog(app)
    }

    fun dismissOverlay() {
        activeOverlayFlow.value = ActiveOverlay.None
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun togglePin(app: AppEntry) {
        viewModelScope.launch {
            preferencesRepo.togglePin(app.stableKey)
            dismissOverlay()
        }
    }

    fun toggleSuitcase(app: AppEntry) {
        viewModelScope.launch {
            preferencesRepo.toggleSuitcase(app.stableKey, app.isInSuitcase)
            dismissOverlay()
        }
    }

    fun movePinned(app: AppEntry, delta: Int) {
        viewModelScope.launch { preferencesRepo.movePinned(app.stableKey, delta) }
    }

    fun renameApp(app: AppEntry, newName: String?) {
        viewModelScope.launch {
            preferencesRepo.setCustomAlias(app.stableKey, newName)
            dismissOverlay()
        }
    }

    fun setAppHidden(app: AppEntry, hidden: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setHidden(app.stableKey, hidden)
            dismissOverlay()
        }
    }

    fun toggleReorderMode() {
        isReorderModeFlow.update { !it }
        if (isReorderModeFlow.value) {
            dismissOverlay()
            isDrawerOpenFlow.value = false
            activeTabFlow.value = HomeTab.HOME
        }
    }

    fun exitReorderMode() {
        isReorderModeFlow.value = false
    }

    fun setUse24Hour(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.updateUse24Hour(enabled) }
    }

    fun setShowBattery(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.updateShowBattery(enabled) }
    }

    fun setShowDayProgress(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.updateShowDayProgress(enabled) }
    }

    fun setAlignCenter(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.updateAlignCenter(enabled) }
    }

    fun setAutoLaunchSingle(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.updateAutoLaunchSingle(enabled) }
    }

    fun setSoundEffects(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.updateSoundEffects(enabled) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.updateDarkMode(enabled) }
    }

    fun setFontScale(preset: FontScalePreset) {
        viewModelScope.launch { preferencesRepo.updateFontScale(preset) }
    }

    private fun buildUiState(
        core: CoreSnapshot,
        nav: NavControls,
        extra: ExtraControls,
    ): LauncherUiState {
        val prefs = core.prefs
        val settings = prefs.settings
        val pinnedSet = prefs.pinnedKeys.toHashSet()
        val hiddenSet = prefs.hiddenKeys
        val explicitSuitcaseSet = prefs.suitcaseKeys
        val aliases = prefs.customAliases

        val allEntries = core.rawApps.map { raw ->
            val label = aliases[raw.stableKey]?.takeIf { it.isNotBlank() } ?: raw.originalLabel
            val firstChar = label.firstOrNull()?.uppercaseChar()?.let { ch ->
                if (ch in 'A'..'Z') ch else '#'
            } ?: '#'
            val isPinned = raw.stableKey in pinnedSet
            val isSuitcase = isPinned || raw.stableKey in explicitSuitcaseSet
            AppEntry(
                packageName = raw.packageName,
                activityName = raw.activityName,
                originalLabel = raw.originalLabel,
                displayLabel = label,
                normalizedSearchKey = buildString {
                    append(label.lowercase(Locale.ROOT))
                    if (label != raw.originalLabel) {
                        append(' ')
                        append(raw.originalLabel.lowercase(Locale.ROOT))
                    }
                    append(' ')
                    append(raw.category.label.lowercase(Locale.ROOT))
                },
                firstLetter = firstChar,
                category = raw.category,
                isPinned = isPinned,
                isHidden = raw.stableKey in hiddenSet,
                isInSuitcase = isSuitcase,
            )
        }

        val entryByKey = allEntries.associateBy { it.stableKey }
        val pinnedApps = prefs.pinnedKeys
            .mapNotNull { entryByKey[it] }
            .filterNot { it.isHidden }

        val visibleApps = allEntries
            .filterNot { it.isHidden }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayLabel })

        val suitcaseApps = visibleApps.filter { it.isInSuitcase }

        val hiddenApps = allEntries
            .filter { it.isHidden }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayLabel })

        val availableCategories = visibleApps
            .map { it.category }
            .distinct()
            .sortedBy { it.sortOrder }

        val activeCat = nav.selectedCategory?.takeIf { it in availableCategories }
        val trimmedQuery = nav.searchQuery.trim().lowercase(Locale.ROOT)
        val filteredApps = visibleApps.filter { app ->
            val catOk = activeCat == null || app.category == activeCat
            val queryOk = trimmedQuery.isEmpty() || app.normalizedSearchKey.contains(trimmedQuery)
            catOk && queryOk
        }

        val categorySections = filteredApps
            .groupBy { it.category }
            .entries
            .sortedBy { it.key.sortOrder }
            .map { (cat, list) -> CategorySection(cat, list) }

        val nowMillis = maxOf(core.status.epochMillis, core.tickMillis)
        val dateObj = Date(nowMillis)
        val clockText = if (settings.use24HourFormat) {
            clock24Formatter.format(dateObj)
        } else {
            clock12Formatter.format(dateObj)
        }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hourInt = if (settings.use24HourFormat) {
            cal.get(Calendar.HOUR_OF_DAY)
        } else {
            cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        }
        val minuteInt = cal.get(Calendar.MINUTE)
        val hourText = hourInt.toString().padStart(2, '0')
        val minuteText = minuteInt.toString().padStart(2, '0')
        val dateText = dateFormatter.format(dateObj).uppercase(Locale.getDefault())

        val minutesSinceMidnight = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val dayProgress = (minutesSinceMidnight / 1440f).coerceIn(0f, 1f)

        // Focus session live countdown
        val focusEnd = prefs.focusEndTimeMillis
        val isFocusActive = focusEnd > nowMillis
        val focusDuration = prefs.focusDurationMinutes.coerceAtLeast(1)
        val remainingSec = if (isFocusActive) ((focusEnd - nowMillis) / 1000L).toInt().coerceAtLeast(0) else 0
        val totalSec = (focusDuration * 60f).coerceAtLeast(1f)
        val focusProgress = if (isFocusActive) (remainingSec / totalSec).coerceIn(0f, 1f) else 0f

        val focusSession = FocusSessionState(
            isActive = isFocusActive,
            durationMinutes = focusDuration,
            endTimeMillis = focusEnd,
            remainingSeconds = remainingSec,
            progress = focusProgress,
        )

        // Build 7-day Tower streak visualization
        val todayDay = currentLocalEpochDay()
        val recentDays = buildList(7) {
            for (offset in 6 downTo 0) {
                val targetDay = todayDay - offset
                val dayCal = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, -offset)
                }
                val label = shortDayFormatter.format(dayCal.time).take(3).uppercase(Locale.getDefault())
                add(
                    TowerDayBlock(
                        dayLabel = label,
                        minutes = prefs.towerDailyMinutes[targetDay] ?: 0,
                        isToday = offset == 0,
                    )
                )
            }
        }
        val effectiveStreak = if (prefs.towerLastDayEpoch >= todayDay - 1L) prefs.towerStreakDays else 0
        val towerStats = TowerStats(
            totalFocusMinutes = prefs.towerTotalMinutes,
            sessionsCompleted = prefs.towerSessionsCompleted,
            currentStreakDays = effectiveStreak,
            lastSessionDayEpoch = prefs.towerLastDayEpoch,
            recentDays = recentDays,
        )

        return LauncherUiState(
            isLoading = core.isLoading,
            activeTab = nav.activeTab,
            clockText = clockText,
            hourText = hourText,
            minuteText = minuteText,
            dateText = dateText,
            dayProgress = dayProgress,
            batteryPercent = core.status.batteryPercent,
            isCharging = core.status.isCharging,
            isDefaultLauncher = appRegistry.isDefaultLauncher(),
            pinnedApps = pinnedApps,
            suitcaseApps = suitcaseApps,
            visibleApps = visibleApps,
            categorySections = categorySections,
            availableCategories = availableCategories,
            selectedCategory = activeCat,
            hiddenApps = hiddenApps,
            searchQuery = nav.searchQuery,
            isDrawerOpen = nav.isDrawerOpen,
            autoFocusSearch = nav.autoFocusSearch,
            isReorderMode = extra.isReorderMode,
            focusSession = focusSession,
            selectedFocusDuration = extra.selectedFocusDuration,
            towerStats = towerStats,
            settings = settings,
            activeOverlay = extra.activeOverlay,
            statusMessage = extra.statusMessage,
            totalInstalledCount = visibleApps.size,
        )
    }

    private fun currentLocalEpochDay(): Long {
        val cal = Calendar.getInstance()
        val offsetMillis = cal.get(Calendar.ZONE_OFFSET) + cal.get(Calendar.DST_OFFSET)
        return (cal.timeInMillis + offsetMillis) / 86_400_000L
    }

    private data class CoreSnapshot(
        val rawApps: List<RawAppEntry>,
        val isLoading: Boolean,
        val prefs: LauncherPreferences,
        val status: SystemStatus,
        val tickMillis: Long,
    )

    private data class NavControls(
        val activeTab: HomeTab,
        val selectedCategory: AppCategory?,
        val searchQuery: String,
        val isDrawerOpen: Boolean,
        val autoFocusSearch: Boolean,
    )

    private data class ExtraControls(
        val isReorderMode: Boolean,
        val selectedFocusDuration: Int,
        val activeOverlay: ActiveOverlay,
        val statusMessage: String?,
    )

    class Factory(
        private val appRegistry: AppRegistryRepository,
        private val preferencesRepo: PreferencesRepository,
        private val systemStatusRepo: SystemStatusRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(appRegistry, preferencesRepo, systemStatusRepo) as T
        }
    }
}
