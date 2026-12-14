package com.offline.tomatotodo.pure.infrastructure.timer

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.offline.tomatotodo.pure.domain.model.ActiveSession
import com.offline.tomatotodo.pure.domain.model.AmbientWallpaper
import com.offline.tomatotodo.pure.domain.model.ClockStyle
import com.offline.tomatotodo.pure.domain.model.FocusSessionState
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.focusSessionDataStore by preferencesDataStore(name = "focus_session_store")

/**
 * Local DataStore persistence for active focus sessions and focus UI preferences
 * (ClockStyle, AmbientWallpaper, Motto), enabling process-death recovery.
 */
class DataStoreActiveSessionStore(private val context: Context) {

    private object Keys {
        val TODO_ID = longPreferencesKey("active_todo_id")
        val TODO_NAME = stringPreferencesKey("active_todo_name")
        val TIMING_TYPE = stringPreferencesKey("active_timing_type")
        val TIMING_MINUTES = intPreferencesKey("active_timing_minutes")
        val STATE = stringPreferencesKey("active_state")
        val STARTED_AT_MILLIS = longPreferencesKey("started_at_millis")
        val BASE_ELAPSED_MILLIS = longPreferencesKey("base_elapsed_millis")
        val TARGET_END_ELAPSED_MILLIS = longPreferencesKey("target_end_elapsed_millis")
        val PAUSED_MILLIS = longPreferencesKey("paused_millis")
        val TOTAL_DURATION_MILLIS = longPreferencesKey("total_duration_millis")
        val QUEUE_IDS = stringPreferencesKey("remaining_queue_ids")

        val CLOCK_STYLE = stringPreferencesKey("pref_clock_style")
        val WALLPAPER = stringPreferencesKey("pref_wallpaper")
    }

    val clockStyleFlow: Flow<ClockStyle> = context.focusSessionDataStore.data.map { prefs ->
        val raw = prefs[Keys.CLOCK_STYLE] ?: ClockStyle.STANDARD_RING.name
        runCatching { ClockStyle.valueOf(raw) }.getOrDefault(ClockStyle.STANDARD_RING)
    }

    val wallpaperFlow: Flow<AmbientWallpaper> = context.focusSessionDataStore.data.map { prefs ->
        val raw = prefs[Keys.WALLPAPER] ?: AmbientWallpaper.FLOW_AURORA.name
        runCatching { AmbientWallpaper.valueOf(raw) }.getOrDefault(AmbientWallpaper.FLOW_AURORA)
    }

    suspend fun saveClockStyle(style: ClockStyle) {
        context.focusSessionDataStore.edit { it[Keys.CLOCK_STYLE] = style.name }
    }

    suspend fun saveWallpaper(wallpaper: AmbientWallpaper) {
        context.focusSessionDataStore.edit { it[Keys.WALLPAPER] = wallpaper.name }
    }

    suspend fun saveSession(session: ActiveSession) {
        context.focusSessionDataStore.edit { prefs ->
            prefs[Keys.TODO_ID] = session.todoId.value
            prefs[Keys.TODO_NAME] = session.todoName
            prefs[Keys.TIMING_TYPE] = when (session.timingMode) {
                is TimingMode.Countdown -> "COUNTDOWN"
                TimingMode.CountUp -> "COUNTUP"
                TimingMode.NoTimer -> "NOTIMER"
            }
            prefs[Keys.TIMING_MINUTES] = (session.timingMode as? TimingMode.Countdown)?.minutes ?: 0
            prefs[Keys.STATE] = session.state.name
            prefs[Keys.STARTED_AT_MILLIS] = session.startedAtMillis
            prefs[Keys.BASE_ELAPSED_MILLIS] = session.baseElapsedMillis
            prefs[Keys.TARGET_END_ELAPSED_MILLIS] = session.targetEndElapsedMillis
            prefs[Keys.PAUSED_MILLIS] = session.pausedRemainingOrElapsedMillis
            prefs[Keys.TOTAL_DURATION_MILLIS] = session.totalDurationMillis
            prefs[Keys.QUEUE_IDS] = session.remainingQueueIds.joinToString(",")
        }
    }

    suspend fun loadSession(): ActiveSession? {
        val prefs = context.focusSessionDataStore.data.first()
        val todoId = prefs[Keys.TODO_ID] ?: return null
        val stateRaw = prefs[Keys.STATE] ?: return null
        val state = runCatching { FocusSessionState.valueOf(stateRaw) }.getOrNull() ?: return null
        if (state == FocusSessionState.IDLE) return null

        val timingMode = when (prefs[Keys.TIMING_TYPE]) {
            "COUNTUP" -> TimingMode.CountUp
            "NOTIMER" -> TimingMode.NoTimer
            else -> TimingMode.Countdown(prefs[Keys.TIMING_MINUTES] ?: 25)
        }
        val queue = (prefs[Keys.QUEUE_IDS] ?: "")
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }

        return ActiveSession(
            todoId = TodoId(todoId),
            todoName = prefs[Keys.TODO_NAME] ?: "专注任务",
            timingMode = timingMode,
            state = state,
            startedAtMillis = prefs[Keys.STARTED_AT_MILLIS] ?: 0L,
            baseElapsedMillis = prefs[Keys.BASE_ELAPSED_MILLIS] ?: 0L,
            targetEndElapsedMillis = prefs[Keys.TARGET_END_ELAPSED_MILLIS] ?: 0L,
            pausedRemainingOrElapsedMillis = prefs[Keys.PAUSED_MILLIS] ?: 0L,
            totalDurationMillis = prefs[Keys.TOTAL_DURATION_MILLIS] ?: 1L,
            remainingQueueIds = queue
        )
    }

    suspend fun clearSession() {
        context.focusSessionDataStore.edit { prefs ->
            prefs.remove(Keys.TODO_ID)
            prefs.remove(Keys.TODO_NAME)
            prefs.remove(Keys.TIMING_TYPE)
            prefs.remove(Keys.TIMING_MINUTES)
            prefs.remove(Keys.STATE)
            prefs.remove(Keys.STARTED_AT_MILLIS)
            prefs.remove(Keys.BASE_ELAPSED_MILLIS)
            prefs.remove(Keys.TARGET_END_ELAPSED_MILLIS)
            prefs.remove(Keys.PAUSED_MILLIS)
            prefs.remove(Keys.TOTAL_DURATION_MILLIS)
            prefs.remove(Keys.QUEUE_IDS)
        }
    }
}
