package com.offline.tomatotodo.pure.application.focus

import com.offline.tomatotodo.pure.domain.model.ActiveSession
import com.offline.tomatotodo.pure.domain.model.FocusSessionState
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TimerUiSnapshot
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.port.ClockProvider
import kotlin.math.max

/**
 * Drift-free timer state machine anchored to [ClockProvider.elapsedRealtimeMillis].
 * Pure Kotlin: testable on JVM without Android Handler/Looper/Service.
 */
class FocusTimerStateMachine(
    private val clockProvider: ClockProvider,
    private val defaultRestMinutes: Int = 5
) {
    private var session: ActiveSession? = null

    fun restore(saved: ActiveSession?) {
        session = saved
    }

    fun currentSession(): ActiveSession? = session

    fun start(item: TodoItem, queueIds: List<TodoId> = emptyList()): ActiveSession {
        val nowWall = clockProvider.nowMillis()
        val nowElapsed = clockProvider.elapsedRealtimeMillis()
        val totalMs = when (val m = item.timingMode) {
            is TimingMode.Countdown -> m.minutes * 60_000L
            TimingMode.CountUp -> 0L
            TimingMode.NoTimer -> 0L
        }
        val created = ActiveSession(
            todoId = item.id,
            todoName = item.name.value,
            timingMode = item.timingMode,
            state = FocusSessionState.RUNNING,
            startedAtMillis = nowWall,
            baseElapsedMillis = nowElapsed,
            targetEndElapsedMillis = if (item.timingMode is TimingMode.Countdown) nowElapsed + totalMs else 0L,
            pausedRemainingOrElapsedMillis = if (item.timingMode is TimingMode.Countdown) totalMs else 0L,
            totalDurationMillis = totalMs,
            remainingQueueIds = queueIds.map { it.value }
        )
        session = created
        return created
    }

    fun pause(): ActiveSession? {
        val cur = session ?: return null
        if (cur.state != FocusSessionState.RUNNING) return cur
        val nowElapsed = clockProvider.elapsedRealtimeMillis()
        val capturedMs = when (cur.timingMode) {
            is TimingMode.Countdown -> max(0L, cur.targetEndElapsedMillis - nowElapsed)
            TimingMode.CountUp -> max(0L, nowElapsed - cur.baseElapsedMillis)
            TimingMode.NoTimer -> 0L
        }
        val updated = cur.copy(
            state = FocusSessionState.PAUSED,
            pausedRemainingOrElapsedMillis = capturedMs
        )
        session = updated
        return updated
    }

    fun resume(): ActiveSession? {
        val cur = session ?: return null
        if (cur.state != FocusSessionState.PAUSED) return cur
        val nowElapsed = clockProvider.elapsedRealtimeMillis()
        val updated = when (cur.timingMode) {
            is TimingMode.Countdown -> cur.copy(
                state = FocusSessionState.RUNNING,
                targetEndElapsedMillis = nowElapsed + cur.pausedRemainingOrElapsedMillis
            )
            TimingMode.CountUp -> cur.copy(
                state = FocusSessionState.RUNNING,
                baseElapsedMillis = nowElapsed - cur.pausedRemainingOrElapsedMillis
            )
            TimingMode.NoTimer -> cur.copy(state = FocusSessionState.RUNNING)
        }
        session = updated
        return updated
    }

    fun startRest(restMinutes: Int = defaultRestMinutes): ActiveSession? {
        val cur = session ?: return null
        val nowElapsed = clockProvider.elapsedRealtimeMillis()
        val restMs = restMinutes.coerceIn(1, 60) * 60_000L
        val updated = cur.copy(
            state = FocusSessionState.RESTING,
            timingMode = TimingMode.Countdown(restMinutes.coerceIn(1, 60)),
            baseElapsedMillis = nowElapsed,
            targetEndElapsedMillis = nowElapsed + restMs,
            pausedRemainingOrElapsedMillis = restMs,
            totalDurationMillis = restMs
        )
        session = updated
        return updated
    }

    fun stop(): ActiveSession? {
        val prev = session
        session = null
        return prev
    }

    /** Returns Pair(snapshot, didCountdownJustFinish) */
    fun tick(): Pair<TimerUiSnapshot, Boolean> {
        val cur = session ?: return TimerUiSnapshot() to false
        val nowElapsed = clockProvider.elapsedRealtimeMillis()

        return when (cur.state) {
            FocusSessionState.IDLE -> TimerUiSnapshot() to false
            FocusSessionState.PAUSED -> {
                val prog = if (cur.timingMode is TimingMode.Countdown && cur.totalDurationMillis > 0) {
                    (cur.pausedRemainingOrElapsedMillis.toFloat() / cur.totalDurationMillis).coerceIn(0f, 1f)
                } else 1f
                TimerUiSnapshot(
                    state = cur.state,
                    todoId = cur.todoId,
                    todoName = cur.todoName,
                    timingMode = cur.timingMode,
                    displayMillis = cur.pausedRemainingOrElapsedMillis,
                    totalMillis = max(1L, cur.totalDurationMillis),
                    progress = prog,
                    remainingQueueCount = cur.remainingQueueIds.size
                ) to false
            }
            FocusSessionState.RUNNING, FocusSessionState.RESTING -> {
                when (cur.timingMode) {
                    is TimingMode.Countdown -> {
                        val remain = max(0L, cur.targetEndElapsedMillis - nowElapsed)
                        val prog = if (cur.totalDurationMillis > 0) {
                            (remain.toFloat() / cur.totalDurationMillis).coerceIn(0f, 1f)
                        } else 0f
                        TimerUiSnapshot(
                            state = cur.state,
                            todoId = cur.todoId,
                            todoName = cur.todoName,
                            timingMode = cur.timingMode,
                            displayMillis = remain,
                            totalMillis = max(1L, cur.totalDurationMillis),
                            progress = prog,
                            remainingQueueCount = cur.remainingQueueIds.size
                        ) to (remain == 0L)
                    }
                    TimingMode.CountUp -> {
                        val elapsed = max(0L, nowElapsed - cur.baseElapsedMillis)
                        TimerUiSnapshot(
                            state = cur.state,
                            todoId = cur.todoId,
                            todoName = cur.todoName,
                            timingMode = cur.timingMode,
                            displayMillis = elapsed,
                            totalMillis = 1L,
                            progress = ((elapsed % 60_000L) / 60_000f),
                            remainingQueueCount = cur.remainingQueueIds.size
                        ) to false
                    }
                    TimingMode.NoTimer -> TimerUiSnapshot() to false
                }
            }
        }
    }
}
