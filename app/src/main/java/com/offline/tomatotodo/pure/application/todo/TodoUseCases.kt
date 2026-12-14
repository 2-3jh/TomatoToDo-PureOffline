package com.offline.tomatotodo.pure.application.todo

import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.HabitCycle
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.model.TodoKind
import com.offline.tomatotodo.pure.domain.model.TodoName
import com.offline.tomatotodo.pure.domain.port.ClockProvider
import com.offline.tomatotodo.pure.domain.port.RolloverStateStore
import com.offline.tomatotodo.pure.domain.port.TodoRepository

class CreateTodoUseCase(
    private val todoRepository: TodoRepository,
    private val clockProvider: ClockProvider
) {
    suspend operator fun invoke(
        rawName: String,
        timingMode: TimingMode,
        kind: TodoKind,
        collectionId: CollectionId? = null,
        hideNextDayAfterComplete: Boolean = false,
        cardBgResIndex: Int = 0,
        estimatedPomodoros: Int = 1,
        priority: Int = 0
    ): Result<TodoId> {
        val validName = TodoName.create(rawName).getOrElse { return Result.failure(it) }
        if (todoRepository.existsByName(validName.value)) {
            return Result.failure(IllegalArgumentException("已存在同名待办「${validName.value}」"))
        }
        val today = clockProvider.currentEpochDay()
        val normalizedKind = if (kind is TodoKind.Habit && kind.nextResetEpochDay == 0L) {
            kind.copy(nextResetEpochDay = computeNextResetEpochDay(today, kind.cycle))
        } else {
            kind
        }
        val item = TodoItem(
            name = validName,
            timingMode = timingMode,
            kind = normalizedKind,
            collectionId = collectionId,
            hideNextDayAfterComplete = hideNextDayAfterComplete,
            cardBgResIndex = cardBgResIndex.coerceIn(0, 7),
            createdAtMillis = clockProvider.nowMillis(),
            estimatedPomodoros = estimatedPomodoros.coerceAtLeast(1),
            priority = priority.coerceIn(0, 2)
        )
        return Result.success(todoRepository.save(item))
    }

    companion object {
        fun computeNextResetEpochDay(fromEpochDay: Long, cycle: HabitCycle): Long = when (cycle) {
            HabitCycle.DAILY -> fromEpochDay + 1L
            HabitCycle.WEEKLY -> fromEpochDay + 7L
            HabitCycle.MONTHLY -> fromEpochDay + 30L
        }
    }
}

/**
 * Idempotent midnight rollover:
 * - Resets daily completion flags
 * - Removes completed one-shot normal todos (`hideNextDayAfterComplete == true`)
 * - Resets Habit cycle counts when `today >= habit.nextResetEpochDay`
 */
class RolloverMidnightUseCase(
    private val todoRepository: TodoRepository,
    private val rolloverStateStore: RolloverStateStore,
    private val clockProvider: ClockProvider
) {
    suspend operator fun invoke(): Boolean {
        val today = clockProvider.currentEpochDay()
        val lastDay = rolloverStateStore.getLastRolloverEpochDay()
        if (lastDay != null && today <= lastDay) {
            return false
        }
        val items = todoRepository.getAllTodos()
        for (item in items) {
            when (val kind = item.kind) {
                is TodoKind.Habit -> {
                    if (today >= kind.nextResetEpochDay) {
                        val nextReset = CreateTodoUseCase.computeNextResetEpochDay(today, kind.cycle)
                        todoRepository.update(
                            item.copy(
                                isCompletedToday = false,
                                kind = kind.copy(completedCount = 0, nextResetEpochDay = nextReset)
                            )
                        )
                    }
                }
                is TodoKind.Normal -> {
                    if (item.hideNextDayAfterComplete && item.isCompletedToday) {
                        todoRepository.delete(item.id)
                    } else if (item.isCompletedToday) {
                        todoRepository.update(item.copy(isCompletedToday = false))
                    }
                }
                is TodoKind.Goal -> {
                    if (item.isCompletedToday) {
                        todoRepository.update(item.copy(isCompletedToday = false))
                    }
                }
            }
        }
        rolloverStateStore.setLastRolloverEpochDay(today)
        return true
    }
}

class UpdateTodoUseCase(
    private val todoRepository: TodoRepository,
    private val clockProvider: ClockProvider
) {
    suspend operator fun invoke(
        existing: TodoItem,
        rawName: String,
        timingMode: TimingMode,
        kind: TodoKind,
        collectionId: CollectionId? = null,
        hideNextDayAfterComplete: Boolean = false,
        estimatedPomodoros: Int = existing.estimatedPomodoros,
        priority: Int = existing.priority
    ): Result<Unit> {
        val validName = TodoName.create(rawName).getOrElse { return Result.failure(it) }
        if (todoRepository.existsByName(validName.value, excludeId = existing.id)) {
            return Result.failure(IllegalArgumentException("已存在同名待办「${validName.value}」"))
        }
        val today = clockProvider.currentEpochDay()
        val normalizedKind = if (kind is TodoKind.Habit && kind.nextResetEpochDay == 0L) {
            kind.copy(nextResetEpochDay = CreateTodoUseCase.computeNextResetEpochDay(today, kind.cycle))
        } else {
            kind
        }
        todoRepository.update(
            existing.copy(
                name = validName,
                timingMode = timingMode,
                kind = normalizedKind,
                collectionId = collectionId,
                hideNextDayAfterComplete = hideNextDayAfterComplete,
                estimatedPomodoros = estimatedPomodoros.coerceAtLeast(1),
                priority = priority.coerceIn(0, 2)
            )
        )
        return Result.success(Unit)
    }
}
