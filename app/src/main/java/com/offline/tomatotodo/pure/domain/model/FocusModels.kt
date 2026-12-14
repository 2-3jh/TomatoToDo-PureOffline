package com.offline.tomatotodo.pure.domain.model

data class FocusRecord(
    val id: Long = 0L,
    val todoId: Long,
    val todoNameSnapshot: String,
    val durationMinutes: Int,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val epochDay: Long,
    val abandoned: Boolean = false,
    val abandonReason: String = "",
    val note: String = ""
)

enum class FocusSessionState { IDLE, RUNNING, PAUSED, RESTING }

data class ActiveSession(
    val todoId: TodoId,
    val todoName: String,
    val timingMode: TimingMode,
    val state: FocusSessionState,
    val startedAtMillis: Long,
    val targetEndElapsedMillis: Long,
    val pausedRemainingMillis: Long
)
