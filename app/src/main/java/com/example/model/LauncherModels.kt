package com.example.model

import androidx.compose.runtime.Immutable

enum class AppCategory(val label: String, val sortOrder: Int) {
    COMMUNICATION("Calls & Chat", 0),
    SOCIAL("Social", 1),
    MEDIA("Media", 2),
    PRODUCTIVITY("Focus & Work", 3),
    TOOLS("Tools", 4),
    GAMES("Games", 5),
    OTHER("More", 6),
}

enum class HomeTab {
    HOME,
    FOCUS,
    TOWER,
}

@Immutable
data class RawAppEntry(
    val packageName: String,
    val activityName: String,
    val originalLabel: String,
    val category: AppCategory,
) {
    val stableKey: String = "$packageName/$activityName"
}

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val originalLabel: String,
    val displayLabel: String,
    val normalizedSearchKey: String,
    val firstLetter: Char,
    val category: AppCategory,
    val isPinned: Boolean,
    val isHidden: Boolean,
    val isInSuitcase: Boolean,
) {
    val stableKey: String = "$packageName/$activityName"
}

@Immutable
data class CategorySection(
    val category: AppCategory,
    val apps: List<AppEntry>,
)

enum class FontScalePreset(val labelRes: Int) {
    COMPACT(com.example.R.string.settings_font_compact),
    STANDARD(com.example.R.string.settings_font_standard),
    SPACIOUS(com.example.R.string.settings_font_spacious),
}

@Immutable
data class LauncherSettings(
    val use24HourFormat: Boolean = true,
    val showBattery: Boolean = true,
    val showDayProgress: Boolean = true,
    val alignCenter: Boolean = false,
    val autoLaunchSingleMatch: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val darkMode: Boolean = false,
    val fontScalePreset: FontScalePreset = FontScalePreset.STANDARD,
)

@Immutable
data class FocusSessionState(
    val isActive: Boolean = false,
    val durationMinutes: Int = 30,
    val endTimeMillis: Long = 0L,
    val remainingSeconds: Int = 0,
    val progress: Float = 0f,
)

@Immutable
data class TowerDayBlock(
    val dayLabel: String,
    val minutes: Int,
    val isToday: Boolean,
)

@Immutable
data class TowerStats(
    val totalFocusMinutes: Int = 0,
    val sessionsCompleted: Int = 0,
    val currentStreakDays: Int = 0,
    val lastSessionDayEpoch: Long = 0L,
    val recentDays: List<TowerDayBlock> = emptyList(),
)

@Immutable
data class LauncherPreferences(
    val pinnedKeys: List<String> = emptyList(),
    val customAliases: Map<String, String> = emptyMap(),
    val hiddenKeys: Set<String> = emptySet(),
    val suitcaseKeys: Set<String> = emptySet(),
    val settings: LauncherSettings = LauncherSettings(),
    val hasCompletedInitialSeed: Boolean = false,
    val focusEndTimeMillis: Long = 0L,
    val focusDurationMinutes: Int = 30,
    val towerTotalMinutes: Int = 0,
    val towerSessionsCompleted: Int = 0,
    val towerStreakDays: Int = 0,
    val towerLastDayEpoch: Long = 0L,
    val towerDailyMinutes: Map<Long, Int> = emptyMap(),
)

@Immutable
data class SystemStatus(
    val epochMillis: Long = System.currentTimeMillis(),
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
)

@Immutable
sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object Settings : ActiveOverlay
    data class AppActions(val app: AppEntry) : ActiveOverlay
    data class RenameDialog(val app: AppEntry) : ActiveOverlay
    data class FocusBlocked(val app: AppEntry) : ActiveOverlay
}

@Immutable
data class LauncherUiState(
    val isLoading: Boolean = true,
    val activeTab: HomeTab = HomeTab.HOME,
    val clockText: String = "00:00",
    val hourText: String = "00",
    val minuteText: String = "00",
    val dateText: String = "",
    val dayProgress: Float = 0f,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val pinnedApps: List<AppEntry> = emptyList(),
    val suitcaseApps: List<AppEntry> = emptyList(),
    val visibleApps: List<AppEntry> = emptyList(),
    val categorySections: List<CategorySection> = emptyList(),
    val availableCategories: List<AppCategory> = emptyList(),
    val selectedCategory: AppCategory? = null,
    val hiddenApps: List<AppEntry> = emptyList(),
    val searchQuery: String = "",
    val isDrawerOpen: Boolean = false,
    val autoFocusSearch: Boolean = false,
    val isReorderMode: Boolean = false,
    val focusSession: FocusSessionState = FocusSessionState(),
    val selectedFocusDuration: Int = 30,
    val towerStats: TowerStats = TowerStats(),
    val settings: LauncherSettings = LauncherSettings(),
    val activeOverlay: ActiveOverlay = ActiveOverlay.None,
    val statusMessage: String? = null,
    val totalInstalledCount: Int = 0,
)
