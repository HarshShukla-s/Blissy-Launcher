package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.FontScalePreset
import com.example.model.LauncherPreferences
import com.example.model.LauncherSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.stillDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "still_launcher_prefs"
)

class PreferencesRepository(context: Context) {
    private val dataStore = context.stillDataStore

    private object Keys {
        val PINNED_KEYS = stringPreferencesKey("pinned_keys_json")
        val CUSTOM_ALIASES = stringPreferencesKey("custom_aliases_json")
        val HIDDEN_KEYS = stringSetPreferencesKey("hidden_keys")
        val SUITCASE_KEYS = stringSetPreferencesKey("suitcase_keys")
        val USE_24H = booleanPreferencesKey("use_24h")
        val SHOW_BATTERY = booleanPreferencesKey("show_battery")
        val SHOW_DAY_PROGRESS = booleanPreferencesKey("show_day_progress")
        val ALIGN_CENTER = booleanPreferencesKey("align_center")
        val AUTO_LAUNCH_SINGLE = booleanPreferencesKey("auto_launch_single")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects_enabled")
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val FONT_SCALE = stringPreferencesKey("font_scale_preset")
        val INITIAL_SEED_DONE = booleanPreferencesKey("initial_seed_done")
        val FOCUS_END_MILLIS = androidx.datastore.preferences.core.longPreferencesKey("focus_end_millis")
        val FOCUS_DURATION_MINS = androidx.datastore.preferences.core.intPreferencesKey("focus_duration_mins")
        val TOWER_TOTAL_MINS = androidx.datastore.preferences.core.intPreferencesKey("tower_total_mins")
        val TOWER_SESSIONS = androidx.datastore.preferences.core.intPreferencesKey("tower_sessions")
        val TOWER_STREAK = androidx.datastore.preferences.core.intPreferencesKey("tower_streak")
        val TOWER_LAST_DAY = androidx.datastore.preferences.core.longPreferencesKey("tower_last_day")
        val TOWER_DAILY_JSON = stringPreferencesKey("tower_daily_json")
    }

    val preferencesFlow: Flow<LauncherPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val pinned = decodeStringList(prefs[Keys.PINNED_KEYS])
            val aliases = decodeStringMap(prefs[Keys.CUSTOM_ALIASES])
            val hidden = prefs[Keys.HIDDEN_KEYS].orEmpty()
            val suitcase = prefs[Keys.SUITCASE_KEYS].orEmpty()
            val fontPreset = prefs[Keys.FONT_SCALE]
                ?.let { name -> FontScalePreset.entries.firstOrNull { it.name == name } }
                ?: FontScalePreset.STANDARD

            LauncherPreferences(
                pinnedKeys = pinned,
                customAliases = aliases,
                hiddenKeys = hidden,
                suitcaseKeys = suitcase,
                settings = LauncherSettings(
                    use24HourFormat = prefs[Keys.USE_24H] ?: true,
                    showBattery = prefs[Keys.SHOW_BATTERY] ?: true,
                    showDayProgress = prefs[Keys.SHOW_DAY_PROGRESS] ?: true,
                    alignCenter = prefs[Keys.ALIGN_CENTER] ?: false,
                    autoLaunchSingleMatch = prefs[Keys.AUTO_LAUNCH_SINGLE] ?: false,
                    soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
                    darkMode = prefs[Keys.DARK_MODE] ?: false,
                    fontScalePreset = fontPreset,
                ),
                hasCompletedInitialSeed = prefs[Keys.INITIAL_SEED_DONE] ?: false,
                focusEndTimeMillis = prefs[Keys.FOCUS_END_MILLIS] ?: 0L,
                focusDurationMinutes = prefs[Keys.FOCUS_DURATION_MINS] ?: 30,
                towerTotalMinutes = prefs[Keys.TOWER_TOTAL_MINS] ?: 0,
                towerSessionsCompleted = prefs[Keys.TOWER_SESSIONS] ?: 0,
                towerStreakDays = prefs[Keys.TOWER_STREAK] ?: 0,
                towerLastDayEpoch = prefs[Keys.TOWER_LAST_DAY] ?: 0L,
                towerDailyMinutes = decodeLongIntMap(prefs[Keys.TOWER_DAILY_JSON]),
            )
        }

    suspend fun setPinnedKeys(keys: List<String>, markSeeded: Boolean = true) {
        dataStore.edit { prefs ->
            prefs[Keys.PINNED_KEYS] = encodeStringList(keys.distinct())
            if (markSeeded) {
                prefs[Keys.INITIAL_SEED_DONE] = true
            }
        }
    }

    suspend fun togglePin(stableKey: String) {
        dataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.PINNED_KEYS]).toMutableList()
            if (current.contains(stableKey)) {
                current.remove(stableKey)
            } else {
                current.add(stableKey)
            }
            prefs[Keys.PINNED_KEYS] = encodeStringList(current)
            prefs[Keys.INITIAL_SEED_DONE] = true
        }
    }

    suspend fun toggleSuitcase(stableKey: String, isCurrentlyInSuitcase: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.SUITCASE_KEYS].orEmpty().toMutableSet()
            if (isCurrentlyInSuitcase) {
                current.remove(stableKey)
            } else {
                current.add(stableKey)
            }
            prefs[Keys.SUITCASE_KEYS] = current
        }
    }

    suspend fun startFocusSession(durationMinutes: Int, endTimeMillis: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.FOCUS_DURATION_MINS] = durationMinutes
            prefs[Keys.FOCUS_END_MILLIS] = endTimeMillis
        }
    }

    suspend fun clearFocusSession() {
        dataStore.edit { prefs ->
            prefs[Keys.FOCUS_END_MILLIS] = 0L
        }
    }

    suspend fun recordCompletedFocusSession(durationMinutes: Int, todayEpochDay: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.FOCUS_END_MILLIS] = 0L
            val newTotal = (prefs[Keys.TOWER_TOTAL_MINS] ?: 0) + durationMinutes
            val newSessions = (prefs[Keys.TOWER_SESSIONS] ?: 0) + 1
            val lastDay = prefs[Keys.TOWER_LAST_DAY] ?: 0L
            val prevStreak = prefs[Keys.TOWER_STREAK] ?: 0
            val newStreak = when {
                lastDay == todayEpochDay -> prevStreak.coerceAtLeast(1)
                lastDay == todayEpochDay - 1L -> prevStreak + 1
                else -> 1
            }

            val history = decodeLongIntMap(prefs[Keys.TOWER_DAILY_JSON]).toMutableMap()
            history[todayEpochDay] = (history[todayEpochDay] ?: 0) + durationMinutes
            // Retain last 30 days only to keep storage tiny
            val cutoff = todayEpochDay - 30L
            val pruned = history.filterKeys { it >= cutoff }

            prefs[Keys.TOWER_TOTAL_MINS] = newTotal
            prefs[Keys.TOWER_SESSIONS] = newSessions
            prefs[Keys.TOWER_STREAK] = newStreak
            prefs[Keys.TOWER_LAST_DAY] = todayEpochDay
            prefs[Keys.TOWER_DAILY_JSON] = encodeLongIntMap(pruned)
        }
    }

    suspend fun movePinned(stableKey: String, delta: Int) {
        dataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.PINNED_KEYS]).toMutableList()
            val index = current.indexOf(stableKey)
            if (index == -1) return@edit
            val target = (index + delta).coerceIn(0, current.lastIndex)
            if (target == index) return@edit
            val item = current.removeAt(index)
            current.add(target, item)
            prefs[Keys.PINNED_KEYS] = encodeStringList(current)
        }
    }

    suspend fun setCustomAlias(stableKey: String, alias: String?) {
        dataStore.edit { prefs ->
            val current = decodeStringMap(prefs[Keys.CUSTOM_ALIASES]).toMutableMap()
            val trimmed = alias?.trim().orEmpty()
            if (trimmed.isEmpty()) {
                current.remove(stableKey)
            } else {
                current[stableKey] = trimmed
            }
            prefs[Keys.CUSTOM_ALIASES] = encodeStringMap(current)
        }
    }

    suspend fun setHidden(stableKey: String, hidden: Boolean) {
        dataStore.edit { prefs ->
            val currentHidden = prefs[Keys.HIDDEN_KEYS].orEmpty().toMutableSet()
            if (hidden) {
                currentHidden.add(stableKey)
                val pinned = decodeStringList(prefs[Keys.PINNED_KEYS]).filterNot { it == stableKey }
                prefs[Keys.PINNED_KEYS] = encodeStringList(pinned)
            } else {
                currentHidden.remove(stableKey)
            }
            prefs[Keys.HIDDEN_KEYS] = currentHidden
        }
    }

    suspend fun updateUse24Hour(enabled: Boolean) {
        dataStore.edit { it[Keys.USE_24H] = enabled }
    }

    suspend fun updateShowBattery(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_BATTERY] = enabled }
    }

    suspend fun updateShowDayProgress(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_DAY_PROGRESS] = enabled }
    }

    suspend fun updateAlignCenter(enabled: Boolean) {
        dataStore.edit { it[Keys.ALIGN_CENTER] = enabled }
    }

    suspend fun updateAutoLaunchSingle(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_LAUNCH_SINGLE] = enabled }
    }

    suspend fun updateSoundEffects(enabled: Boolean) {
        dataStore.edit { it[Keys.SOUND_EFFECTS] = enabled }
    }

    suspend fun updateDarkMode(enabled: Boolean) {
        dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun updateFontScale(preset: FontScalePreset) {
        dataStore.edit { it[Keys.FONT_SCALE] = preset.name }
    }

    private fun encodeStringList(list: List<String>): String {
        val array = JSONArray()
        for (item in list) array.put(item)
        return array.toString()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val value = array.optString(i)
                    if (value.isNotBlank()) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val json = JSONObject()
        for ((k, v) in map) json.put(k, v)
        return json.toString()
    }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = json.optString(key)
                    if (value.isNotBlank()) put(key, value)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeLongIntMap(map: Map<Long, Int>): String {
        val json = JSONObject()
        for ((k, v) in map) json.put(k.toString(), v)
        return json.toString()
    }

    private fun decodeLongIntMap(raw: String?): Map<Long, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val day = key.toLongOrNull() ?: continue
                    put(day, json.optInt(key, 0))
                }
            }
        }.getOrDefault(emptyMap())
    }
}
