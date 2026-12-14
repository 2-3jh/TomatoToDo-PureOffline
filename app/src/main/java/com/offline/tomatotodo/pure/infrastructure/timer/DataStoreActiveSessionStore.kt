package com.offline.tomatotodo.pure.infrastructure.timer

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import org.json.JSONArray
import org.json.JSONObject
import com.offline.tomatotodo.pure.domain.model.ActiveSession
import com.offline.tomatotodo.pure.domain.model.AmbientWallpaper
import com.offline.tomatotodo.pure.domain.model.ClockFontPreset
import com.offline.tomatotodo.pure.domain.model.ClockStyle
import com.offline.tomatotodo.pure.domain.model.FocusSessionState
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.focusSessionDataStore by preferencesDataStore(name = "focus_session_store")

data class AudioPresetChannel(
    val trackId: String,
    val volume: Float
)

data class AudioScenePreset(
    val name: String,
    val channels: List<AudioPresetChannel>,
    val builtIn: Boolean = false
)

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
        val CLOCK_SCALE = floatPreferencesKey("pref_clock_scale")
        val CLOCK_FONT = stringPreferencesKey("pref_clock_font")
        val CLOCK_COLOR = intPreferencesKey("pref_clock_color_argb")
        val VIBRATION_ENABLED = booleanPreferencesKey("pref_vibration_enabled")
        val AUDIO_PRESETS = stringPreferencesKey("pref_audio_presets")
    }

    private val defaultPresets = listOf(
        AudioScenePreset(
            name = "围炉自习",
            channels = listOf(AudioPresetChannel("bonfire", 0.7f), AudioPresetChannel("wind_leaf", 0.4f)),
            builtIn = true
        ),
        AudioScenePreset(
            name = "静心书房",
            channels = listOf(AudioPresetChannel("piano", 0.6f), AudioPresetChannel("ticking3", 0.35f)),
            builtIn = true
        )
    )

    val clockStyleFlow: Flow<ClockStyle> = context.focusSessionDataStore.data.map { prefs ->
        val raw = prefs[Keys.CLOCK_STYLE] ?: ClockStyle.STANDARD_RING.name
        runCatching { ClockStyle.valueOf(raw) }.getOrDefault(ClockStyle.STANDARD_RING)
    }

    val wallpaperFlow: Flow<AmbientWallpaper> = context.focusSessionDataStore.data.map { prefs ->
        val raw = prefs[Keys.WALLPAPER] ?: AmbientWallpaper.AI_TWILIGHT_OCEAN.name
        runCatching { AmbientWallpaper.valueOf(raw) }.getOrDefault(AmbientWallpaper.AI_TWILIGHT_OCEAN)
    }

    val clockScaleFlow: Flow<Float> = context.focusSessionDataStore.data.map { prefs ->
        (prefs[Keys.CLOCK_SCALE] ?: 1.0f).coerceIn(0.6f, 1.6f)
    }

    val clockFontFlow: Flow<ClockFontPreset> = context.focusSessionDataStore.data.map { prefs ->
        val raw = prefs[Keys.CLOCK_FONT] ?: ClockFontPreset.DEFAULT.name
        runCatching { ClockFontPreset.valueOf(raw) }.getOrDefault(ClockFontPreset.DEFAULT)
    }

    val clockColorArgbFlow: Flow<Int> = context.focusSessionDataStore.data.map { prefs ->
        prefs[Keys.CLOCK_COLOR] ?: 0xFFFFFFFF.toInt()
    }

    val vibrationEnabledFlow: Flow<Boolean> = context.focusSessionDataStore.data.map { prefs ->
        prefs[Keys.VIBRATION_ENABLED] ?: true
    }

    val audioPresetsFlow: Flow<List<AudioScenePreset>> = context.focusSessionDataStore.data.map { prefs ->
        val raw = prefs[Keys.AUDIO_PRESETS] ?: return@map defaultPresets
        val custom = runCatching { decodePresets(raw) }.getOrDefault(emptyList())
        defaultPresets + custom
    }

    suspend fun saveClockStyle(style: ClockStyle) {
        context.focusSessionDataStore.edit { it[Keys.CLOCK_STYLE] = style.name }
    }

    suspend fun saveWallpaper(wallpaper: AmbientWallpaper) {
        context.focusSessionDataStore.edit { it[Keys.WALLPAPER] = wallpaper.name }
    }

    suspend fun saveClockScale(scale: Float) {
        context.focusSessionDataStore.edit { it[Keys.CLOCK_SCALE] = scale.coerceIn(0.6f, 1.6f) }
    }

    suspend fun saveClockFont(font: ClockFontPreset) {
        context.focusSessionDataStore.edit { it[Keys.CLOCK_FONT] = font.name }
    }

    suspend fun saveClockColorArgb(colorArgb: Int) {
        context.focusSessionDataStore.edit { it[Keys.CLOCK_COLOR] = colorArgb }
    }

    suspend fun saveVibrationEnabled(enabled: Boolean) {
        context.focusSessionDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun saveAudioPreset(preset: AudioScenePreset) {
        context.focusSessionDataStore.edit { prefs ->
            val current = prefs[Keys.AUDIO_PRESETS]?.let {
                runCatching { decodePresets(it) }.getOrDefault(emptyList())
            } ?: emptyList()
            val updated = current.filterNot { it.name == preset.name } + preset.copy(builtIn = false)
            prefs[Keys.AUDIO_PRESETS] = encodePresets(updated)
        }
    }

    suspend fun deleteAudioPreset(name: String) {
        context.focusSessionDataStore.edit { prefs ->
            val current = prefs[Keys.AUDIO_PRESETS]?.let {
                runCatching { decodePresets(it) }.getOrDefault(emptyList())
            } ?: emptyList()
            prefs[Keys.AUDIO_PRESETS] = encodePresets(current.filterNot { it.name == name })
        }
    }

    private fun encodePresets(list: List<AudioScenePreset>): String {
        val arr = JSONArray()
        list.forEach { p ->
            val chArr = JSONArray()
            p.channels.forEach { c ->
                chArr.put(JSONObject().apply {
                    put("trackId", c.trackId)
                    put("volume", c.volume.toDouble())
                })
            }
            arr.put(JSONObject().apply {
                put("name", p.name)
                put("channels", chArr)
            })
        }
        return arr.toString()
    }

    private fun decodePresets(json: String): List<AudioScenePreset> {
        val arr = JSONArray(json)
        val res = mutableListOf<AudioScenePreset>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val chArr = obj.getJSONArray("channels")
            val chs = mutableListOf<AudioPresetChannel>()
            for (j in 0 until chArr.length()) {
                val c = chArr.getJSONObject(j)
                chs.add(AudioPresetChannel(c.getString("trackId"), c.getDouble("volume").toFloat()))
            }
            res.add(AudioScenePreset(obj.getString("name"), chs, builtIn = false))
        }
        return res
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
