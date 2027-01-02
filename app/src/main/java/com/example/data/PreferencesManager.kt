package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val Context.velonDataStore: DataStore<Preferences> by preferencesDataStore(name = "velon_prefs")
private const val STARTUP_PREFS_NAME = "velon_startup_prefs"
private const val KEY_CACHED_DARK_MODE = "cached_is_dark_mode"

data class VelonPreferences(
    val isDarkMode: Boolean = false,
    val soundCuesEnabled: Boolean = true,
    val autoRotateEnabled: Boolean = true,
    val keepScreenAwakeEnabled: Boolean = true,
    val quoteMode: String = "shuffle", // "shuffle" | "select"
    val activeQuoteId: Long = 0L,
    val streakDays: Int = 0,
    val weeklySessionsDone: Int = 0,
    val weeklySessionsGoal: Int = 5,
    val weeklyActiveMinutes: Int = 0,
    val focusTimerDurationSec: Int = 7 * 60,
    val focusTimerMusicTracksJson: String = "[]",
    val focusTimerLoopMusic: Boolean = true,
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val SOUND_CUES = booleanPreferencesKey("sound_cues")
        val AUTO_ROTATE = booleanPreferencesKey("auto_rotate")
        val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
        val QUOTE_MODE = stringPreferencesKey("quote_mode")
        val ACTIVE_QUOTE_ID = longPreferencesKey("active_quote_id")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val WEEKLY_DONE = intPreferencesKey("weekly_done")
        val WEEKLY_GOAL = intPreferencesKey("weekly_goal")
        val WEEKLY_MINUTES = intPreferencesKey("weekly_minutes")
        val HAS_INITIALIZED = booleanPreferencesKey("has_initialized")
        val PROGRESS_SEED_CLEANUP_DONE = booleanPreferencesKey("progress_seed_cleanup_v1")
        val DEFAULT_QUOTES_SEEDED = booleanPreferencesKey("default_quotes_seeded_v1")
        val CLEAN_SLATE_DEFAULT_DONE = booleanPreferencesKey("clean_slate_default_v1")
        val DEFAULT_WORKOUTS_SEEDED = booleanPreferencesKey("default_workouts_seeded_v2")
        val FOCUS_TIMER_DURATION_SEC = intPreferencesKey("focus_timer_duration_sec")
        val FOCUS_TIMER_MUSIC_JSON = stringPreferencesKey("focus_timer_music_json")
        val FOCUS_TIMER_LOOP_MUSIC = booleanPreferencesKey("focus_timer_loop_music")
    }

    private val startupPrefs by lazy {
        context.applicationContext.getSharedPreferences(STARTUP_PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Fast synchronous read used during cold start before DataStore emits its first frame,
     * preventing a light-to-dark theme flash on launch.
     */
    fun readCachedDarkMode(): Boolean = startupPrefs.getBoolean(KEY_CACHED_DARK_MODE, false)

    private fun cacheDarkMode(isDark: Boolean) {
        if (startupPrefs.getBoolean(KEY_CACHED_DARK_MODE, false) != isDark) {
            startupPrefs.edit().putBoolean(KEY_CACHED_DARK_MODE, isDark).apply()
        }
    }

    val preferences: Flow<VelonPreferences> = context.velonDataStore.data.map { prefs ->
        VelonPreferences(
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: false,
            soundCuesEnabled = prefs[Keys.SOUND_CUES] ?: true,
            autoRotateEnabled = prefs[Keys.AUTO_ROTATE] ?: true,
            keepScreenAwakeEnabled = prefs[Keys.KEEP_AWAKE] ?: true,
            quoteMode = prefs[Keys.QUOTE_MODE] ?: "shuffle",
            activeQuoteId = prefs[Keys.ACTIVE_QUOTE_ID] ?: 0L,
            streakDays = prefs[Keys.STREAK_DAYS] ?: 0,
            weeklySessionsDone = prefs[Keys.WEEKLY_DONE] ?: 0,
            weeklySessionsGoal = prefs[Keys.WEEKLY_GOAL] ?: 5,
            weeklyActiveMinutes = prefs[Keys.WEEKLY_MINUTES] ?: 0,
            focusTimerDurationSec = prefs[Keys.FOCUS_TIMER_DURATION_SEC] ?: (7 * 60),
            focusTimerMusicTracksJson = prefs[Keys.FOCUS_TIMER_MUSIC_JSON] ?: "[]",
            focusTimerLoopMusic = prefs[Keys.FOCUS_TIMER_LOOP_MUSIC] ?: true,
        )
    }.onEach { prefs ->
        cacheDarkMode(prefs.isDarkMode)
    }

    suspend fun setDarkMode(isDark: Boolean) {
        cacheDarkMode(isDark)
        context.velonDataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
    }

    suspend fun setSoundCues(enabled: Boolean) {
        context.velonDataStore.edit { it[Keys.SOUND_CUES] = enabled }
    }

    suspend fun setAutoRotate(enabled: Boolean) {
        context.velonDataStore.edit { it[Keys.AUTO_ROTATE] = enabled }
    }

    suspend fun setKeepAwake(enabled: Boolean) {
        context.velonDataStore.edit { it[Keys.KEEP_AWAKE] = enabled }
    }

    suspend fun setQuoteState(mode: String, quoteId: Long) {
        context.velonDataStore.edit {
            it[Keys.QUOTE_MODE] = mode
            it[Keys.ACTIVE_QUOTE_ID] = quoteId
        }
    }

    suspend fun setFocusTimerDuration(seconds: Int) {
        context.velonDataStore.edit {
            it[Keys.FOCUS_TIMER_DURATION_SEC] = seconds.coerceIn(1, 86_399)
        }
    }

    suspend fun setFocusTimerMusic(tracksJson: String, loop: Boolean) {
        context.velonDataStore.edit {
            it[Keys.FOCUS_TIMER_MUSIC_JSON] = tracksJson
            it[Keys.FOCUS_TIMER_LOOP_MUSIC] = loop
        }
    }

    suspend fun recordSessionStats(
        addedMinutes: Int,
        incrementGoalCount: Boolean = true,
        streakDays: Int? = null,
    ) {
        context.velonDataStore.edit { prefs ->
            val currentDone = prefs[Keys.WEEKLY_DONE] ?: 0
            val currentMin = prefs[Keys.WEEKLY_MINUTES] ?: 0
            val currentStreak = prefs[Keys.STREAK_DAYS] ?: 0
            if (incrementGoalCount) {
                prefs[Keys.WEEKLY_DONE] = currentDone + 1
            }
            if (addedMinutes > 0) {
                prefs[Keys.WEEKLY_MINUTES] = currentMin + addedMinutes
            }
            prefs[Keys.STREAK_DAYS] = streakDays ?: currentStreak
        }
    }

    suspend fun syncSessionStatsOnRemove(removedMinutes: Int, streakDays: Int) {
        context.velonDataStore.edit { prefs ->
            val currentMin = prefs[Keys.WEEKLY_MINUTES] ?: 0
            if (removedMinutes > 0) {
                prefs[Keys.WEEKLY_MINUTES] = (currentMin - removedMinutes).coerceAtLeast(0)
            }
            prefs[Keys.STREAK_DAYS] = streakDays
        }
    }

    suspend fun adjustWeeklySessionsDone(delta: Int) {
        context.velonDataStore.edit { prefs ->
            val currentDone = prefs[Keys.WEEKLY_DONE] ?: 0
            prefs[Keys.WEEKLY_DONE] = (currentDone + delta).coerceAtLeast(0)
        }
    }

    suspend fun setStreakDays(streakDays: Int) {
        context.velonDataStore.edit { prefs ->
            prefs[Keys.STREAK_DAYS] = streakDays.coerceAtLeast(0)
        }
    }

    suspend fun isInitialized(): Boolean =
        context.velonDataStore.data.first()[Keys.HAS_INITIALIZED] ?: false

    suspend fun setInitialized(initialized: Boolean) {
        context.velonDataStore.edit { it[Keys.HAS_INITIALIZED] = initialized }
    }

    suspend fun isProgressSeedCleanupDone(): Boolean =
        context.velonDataStore.data.first()[Keys.PROGRESS_SEED_CLEANUP_DONE] ?: false

    suspend fun setProgressSeedCleanupDone(done: Boolean) {
        context.velonDataStore.edit { it[Keys.PROGRESS_SEED_CLEANUP_DONE] = done }
    }

    suspend fun isDefaultQuotesSeeded(): Boolean =
        context.velonDataStore.data.first()[Keys.DEFAULT_QUOTES_SEEDED] ?: false

    suspend fun setDefaultQuotesSeeded(done: Boolean) {
        context.velonDataStore.edit { it[Keys.DEFAULT_QUOTES_SEEDED] = done }
    }

    suspend fun isCleanSlateDefaultDone(): Boolean =
        context.velonDataStore.data.first()[Keys.CLEAN_SLATE_DEFAULT_DONE] ?: false

    suspend fun setCleanSlateDefaultDone(done: Boolean) {
        context.velonDataStore.edit { it[Keys.CLEAN_SLATE_DEFAULT_DONE] = done }
    }

    suspend fun isDefaultWorkoutsSeeded(): Boolean =
        context.velonDataStore.data.first()[Keys.DEFAULT_WORKOUTS_SEEDED] ?: false

    suspend fun setDefaultWorkoutsSeeded(done: Boolean) {
        context.velonDataStore.edit { it[Keys.DEFAULT_WORKOUTS_SEEDED] = done }
    }

    suspend fun clearAllStats() {
        context.velonDataStore.edit {
            it[Keys.STREAK_DAYS] = 0
            it[Keys.WEEKLY_DONE] = 0
            it[Keys.WEEKLY_GOAL] = 5
            it[Keys.WEEKLY_MINUTES] = 0
            it[Keys.QUOTE_MODE] = "shuffle"
            it[Keys.ACTIVE_QUOTE_ID] = 0L
            it[Keys.HAS_INITIALIZED] = true
        }
    }

    suspend fun resetProgressStats() {
        context.velonDataStore.edit {
            it[Keys.STREAK_DAYS] = 0
            it[Keys.WEEKLY_DONE] = 0
            it[Keys.WEEKLY_MINUTES] = 0
        }
    }
}
