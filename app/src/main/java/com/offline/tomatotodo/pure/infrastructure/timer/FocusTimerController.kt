package com.offline.tomatotodo.pure.infrastructure.timer

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import com.offline.tomatotodo.pure.application.focus.CompleteFocusUseCase
import com.offline.tomatotodo.pure.application.focus.FocusTimerStateMachine
import com.offline.tomatotodo.pure.domain.model.ActiveSession
import com.offline.tomatotodo.pure.domain.model.AmbientWallpaper
import com.offline.tomatotodo.pure.domain.model.ClockFontPreset
import com.offline.tomatotodo.pure.domain.model.ClockStyle
import com.offline.tomatotodo.pure.domain.model.FocusSessionState
import com.offline.tomatotodo.pure.domain.model.TimerUiSnapshot
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.port.ClockProvider
import com.offline.tomatotodo.pure.domain.port.TodoRepository
import com.offline.tomatotodo.pure.infrastructure.audio.MultiTrackAudioMixer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Coordinates the drift-free [FocusTimerStateMachine], [DataStoreActiveSessionStore],
 * [MultiTrackAudioMixer], [CompleteFocusUseCase], and [TimerForegroundService].
 */
class FocusTimerController(
    private val app: Application,
    private val clockProvider: ClockProvider,
    private val todoRepository: TodoRepository,
    private val completeFocusUseCase: CompleteFocusUseCase,
    private val sessionStore: DataStoreActiveSessionStore,
    val audioMixer: MultiTrackAudioMixer,
    private val onFocusRecordSaved: () -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val stateMachine = FocusTimerStateMachine(clockProvider)

    private val _snapshot = MutableStateFlow(TimerUiSnapshot())
    val snapshot: StateFlow<TimerUiSnapshot> = _snapshot.asStateFlow()

    val clockStyle: StateFlow<ClockStyle> = sessionStore.clockStyleFlow
        .stateIn(scope, SharingStarted.Eagerly, ClockStyle.STANDARD_RING)

    val wallpaper: StateFlow<AmbientWallpaper> = sessionStore.wallpaperFlow
        .stateIn(scope, SharingStarted.Eagerly, AmbientWallpaper.AI_TWILIGHT_OCEAN)

    val clockScale: StateFlow<Float> = sessionStore.clockScaleFlow
        .stateIn(scope, SharingStarted.Eagerly, 1.0f)

    val clockFontPreset: StateFlow<ClockFontPreset> = sessionStore.clockFontFlow
        .stateIn(scope, SharingStarted.Eagerly, ClockFontPreset.DEFAULT)

    val clockColorArgb: StateFlow<Int> = sessionStore.clockColorArgbFlow
        .stateIn(scope, SharingStarted.Eagerly, 0xFFFFFFFF.toInt())

    val vibrationEnabled: StateFlow<Boolean> = sessionStore.vibrationEnabledFlow
        .stateIn(scope, SharingStarted.Eagerly, true)

    val audioPresets: StateFlow<List<AudioScenePreset>> = sessionStore.audioPresetsFlow
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private var currentActiveTodo: TodoItem? = null

    init {
        scope.launch {
            val saved = sessionStore.loadSession() ?: return@launch
            stateMachine.restore(saved)
            currentActiveTodo = todoRepository.findById(saved.todoId)
            val (snap, didFinish) = stateMachine.tick()
            _snapshot.value = snap
            if (saved.state == FocusSessionState.RUNNING || saved.state == FocusSessionState.RESTING) {
                if (didFinish) {
                    handleCompletionTransition()
                } else {
                    startService()
                }
            }
        }
    }

    fun selectClockStyle(style: ClockStyle) {
        scope.launch { sessionStore.saveClockStyle(style) }
    }

    fun selectWallpaper(wallpaper: AmbientWallpaper) {
        scope.launch { sessionStore.saveWallpaper(wallpaper) }
    }

    fun selectClockScale(scale: Float) {
        scope.launch { sessionStore.saveClockScale(scale) }
    }

    fun selectClockFontPreset(font: ClockFontPreset) {
        scope.launch { sessionStore.saveClockFont(font) }
    }

    fun selectClockColorArgb(colorArgb: Int) {
        scope.launch { sessionStore.saveClockColorArgb(colorArgb) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        scope.launch { sessionStore.saveVibrationEnabled(enabled) }
    }

    fun saveCurrentAudioPreset(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val channels = audioMixer.activeChannels.value.map {
            AudioPresetChannel(it.track.id, it.volume)
        }
        if (channels.isEmpty()) return
        scope.launch {
            sessionStore.saveAudioPreset(AudioScenePreset(clean, channels))
        }
    }

    fun applyAudioPreset(preset: AudioScenePreset) {
        val catalog = com.offline.tomatotodo.pure.infrastructure.audio.BuiltInAudioCatalog.tracks
        val pairs = preset.channels.mapNotNull { ch ->
            catalog.firstOrNull { it.id == ch.trackId }?.let { it to ch.volume }
        }
        if (pairs.isNotEmpty()) {
            audioMixer.applyPreset(pairs)
        }
    }

    fun deleteAudioPreset(name: String) {
        scope.launch { sessionStore.deleteAudioPreset(name) }
    }

    fun startFocus(item: TodoItem, queueIds: List<TodoId> = emptyList()) {
        if (item.timingMode == TimingMode.NoTimer) {
            scope.launch {
                val now = clockProvider.nowMillis()
                completeFocusUseCase(
                    todoId = item.id,
                    startedAtMillis = now,
                    endedAtMillis = now,
                    abandoned = false
                )
                onFocusRecordSaved()
            }
            return
        }
        currentActiveTodo = item
        val session = stateMachine.start(item, queueIds)
        _snapshot.value = stateMachine.tick().first
        scope.launch { sessionStore.saveSession(session) }
        startService()
    }

    fun startCollectionQueue(items: List<TodoItem>) {
        val timedItems = items.filter { it.timingMode != TimingMode.NoTimer }
        if (timedItems.isEmpty()) return
        val first = timedItems.first()
        val remaining = timedItems.drop(1).map { it.id }
        startFocus(first, remaining)
    }

    fun pause() {
        val session = stateMachine.pause() ?: return
        _snapshot.value = stateMachine.tick().first
        audioMixer.pauseAll()
        scope.launch { sessionStore.saveSession(session) }
        stopService()
    }

    fun resume() {
        val session = stateMachine.resume() ?: return
        _snapshot.value = stateMachine.tick().first
        audioMixer.resumeAll()
        scope.launch { sessionStore.saveSession(session) }
        startService()
    }

    fun restart() {
        val item = currentActiveTodo ?: return
        val curQueue = stateMachine.currentSession()?.remainingQueueIds?.map { TodoId(it) } ?: emptyList()
        startFocus(item, curQueue)
    }

    fun stop(abandonReason: String = "", note: String = "") {
        val finished = stateMachine.stop()
        _snapshot.value = TimerUiSnapshot()
        audioMixer.stopAll()
        stopService()
        scope.launch {
            sessionStore.clearSession()
            if (finished != null && finished.state != FocusSessionState.RESTING) {
                val now = clockProvider.nowMillis()
                val isCountUpCompletion = finished.timingMode == TimingMode.CountUp && abandonReason.isBlank()
                completeFocusUseCase(
                    todoId = finished.todoId,
                    startedAtMillis = finished.startedAtMillis,
                    endedAtMillis = now,
                    abandoned = !isCountUpCompletion,
                    abandonReason = abandonReason,
                    note = note
                )
                onFocusRecordSaved()
            }
        }
    }

    fun skipRest() {
        val cur = stateMachine.currentSession() ?: return
        if (cur.state != FocusSessionState.RESTING) return
        advanceAfterRest(cur)
    }

    internal fun onServiceTick(): Pair<TimerUiSnapshot, Boolean> {
        val (snap, didFinish) = stateMachine.tick()
        _snapshot.value = snap
        return snap to didFinish
    }

    internal fun handleCompletionTransition() {
        val cur = stateMachine.currentSession() ?: return
        audioMixer.playCompletionChime()

        if (cur.state == FocusSessionState.RUNNING) {
            val now = clockProvider.nowMillis()
            val finishedTodoId = cur.todoId
            val startedAt = cur.startedAtMillis
            scope.launch {
                completeFocusUseCase(
                    todoId = finishedTodoId,
                    startedAtMillis = startedAt,
                    endedAtMillis = now,
                    abandoned = false
                )
                onFocusRecordSaved()
            }
            val restSession = stateMachine.startRest(restMinutes = 5)
            if (restSession != null) {
                _snapshot.value = stateMachine.tick().first
                scope.launch { sessionStore.saveSession(restSession) }
            }
        } else if (cur.state == FocusSessionState.RESTING) {
            advanceAfterRest(cur)
        }
    }

    private fun advanceAfterRest(cur: ActiveSession) {
        val nextId = cur.remainingQueueIds.firstOrNull()
        if (nextId != null) {
            val remaining = cur.remainingQueueIds.drop(1).map { TodoId(it) }
            scope.launch {
                val nextItem = todoRepository.findById(TodoId(nextId))
                if (nextItem != null) {
                    startFocus(nextItem, remaining)
                } else {
                    stop()
                }
            }
        } else {
            stateMachine.stop()
            _snapshot.value = TimerUiSnapshot()
            audioMixer.stopAll()
            stopService()
            scope.launch { sessionStore.clearSession() }
        }
    }

    private fun startService() {
        val intent = Intent(app, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_START
        }
        ContextCompat.startForegroundService(app, intent)
    }

    private fun stopService() {
        val intent = Intent(app, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_STOP
        }
        app.startService(intent)
    }
}
