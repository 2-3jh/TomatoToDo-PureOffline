package com.offline.tomatotodo.pure.application.focus

import com.offline.tomatotodo.pure.domain.model.FocusRecord
import com.offline.tomatotodo.pure.domain.model.ProgressUnit
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoKind
import com.offline.tomatotodo.pure.domain.port.ClockProvider
import com.offline.tomatotodo.pure.domain.port.FocusRecordRepository
import com.offline.tomatotodo.pure.domain.port.TodoRepository
import kotlin.math.max

class CompleteFocusUseCase(
    private val todoRepository: TodoRepository,
    private val focusRecordRepository: FocusRecordRepository,
    private val clockProvider: ClockProvider
) {
    suspend operator fun invoke(
        todoId: TodoId,
        startedAtMillis: Long,
        endedAtMillis: Long,
        abandoned: Boolean = false,
        abandonReason: String = "",
        note: String = ""
    ) {
        val item = todoRepository.findById(todoId) ?: return
        val totalMinutes = max(0, ((endedAtMillis - startedAtMillis) / 60_000L).toInt())

        val records = splitAcrossMidnight(
            todoId = todoId.value,
            todoName = item.name.value,
            startedAtMillis = startedAtMillis,
            endedAtMillis = endedAtMillis,
            totalMinutes = totalMinutes,
            abandoned = abandoned,
            abandonReason = abandonReason,
            note = note
        )
        focusRecordRepository.insertAll(records)

        if (abandoned) return

        val updatedKind = when (val kind = item.kind) {
            is TodoKind.Normal -> kind
            is TodoKind.Goal -> {
                val delta = if (kind.unit == ProgressUnit.MINUTES) max(1, totalMinutes) else 1
                kind.copy(completedValue = kind.completedValue + delta)
            }
            is TodoKind.Habit -> kind.copy(completedCount = kind.completedCount + 1)
        }
        todoRepository.update(
            item.copy(
                isCompletedToday = true,
                completedPomodoros = item.completedPomodoros + 1,
                kind = updatedKind
            )
        )
    }

    private fun splitAcrossMidnight(
        todoId: Long,
        todoName: String,
        startedAtMillis: Long,
        endedAtMillis: Long,
        totalMinutes: Int,
        abandoned: Boolean,
        abandonReason: String,
        note: String
    ): List<FocusRecord> {
        val startDay = clockProvider.epochDayOf(startedAtMillis)
        val endDay = clockProvider.epochDayOf(endedAtMillis)
        if (startDay == endDay || totalMinutes <= 0) {
            return listOf(
                FocusRecord(
                    todoId = todoId,
                    todoNameSnapshot = todoName,
                    durationMinutes = totalMinutes,
                    startedAtMillis = startedAtMillis,
                    endedAtMillis = endedAtMillis,
                    epochDay = startDay,
                    abandoned = abandoned,
                    abandonReason = abandonReason,
                    note = note
                )
            )
        }

        val midnight = clockProvider.nextMidnightMillisAfter(startedAtMillis)
        val firstMinutes = max(0, ((midnight - startedAtMillis) / 60_000L).toInt()).coerceAtMost(totalMinutes)
        val secondMinutes = max(0, totalMinutes - firstMinutes)
        return listOf(
            FocusRecord(
                todoId = todoId,
                todoNameSnapshot = todoName,
                durationMinutes = firstMinutes,
                startedAtMillis = startedAtMillis,
                endedAtMillis = midnight,
                epochDay = startDay,
                abandoned = abandoned,
                abandonReason = abandonReason,
                note = note
            ),
            FocusRecord(
                todoId = todoId,
                todoNameSnapshot = todoName,
                durationMinutes = secondMinutes,
                startedAtMillis = midnight,
                endedAtMillis = endedAtMillis,
                epochDay = endDay,
                abandoned = abandoned,
                abandonReason = abandonReason,
                note = note
            )
        )
    }
}
