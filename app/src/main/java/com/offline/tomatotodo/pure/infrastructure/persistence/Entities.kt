package com.offline.tomatotodo.pure.infrastructure.persistence

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.FocusRecord
import com.offline.tomatotodo.pure.domain.model.FutureEvent
import com.offline.tomatotodo.pure.domain.model.FutureRepeatCycle
import com.offline.tomatotodo.pure.domain.model.HabitCycle
import com.offline.tomatotodo.pure.domain.model.ProgressUnit
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoCollection
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.model.TodoKind
import com.offline.tomatotodo.pure.domain.model.TodoName

@Entity(tableName = "todo_items")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val timingKind: String,          // COUNTDOWN | COUNT_UP | NO_TIMER
    val countdownMinutes: Int,
    val todoKind: String,            // NORMAL | GOAL | HABIT
    val targetValue: Int,
    val completedValue: Int,
    val progressUnit: String,        // MINUTES | TIMES | CUSTOM
    val customUnitName: String,
    val deadlineEpochDay: Long?,
    val habitCycle: String,          // DAILY | WEEKLY | MONTHLY
    val nextResetEpochDay: Long,
    val collectionId: Long?,
    val hideNextDayAfterComplete: Boolean,
    val isCompletedToday: Boolean,
    val sortOrder: Int,
    val cardBgResIndex: Int,
    val cardBgUri: String?,
    val createdAtMillis: Long,
    val estimatedPomodoros: Int = 0,
    val completedPomodoros: Int = 0,
    val priority: Int = 0
)

@Entity(tableName = "todo_collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorArgb: Int,
    val serialExecution: Boolean,
    val isPinned: Boolean,
    val sortOrder: Int
)

@Entity(tableName = "focus_records")
data class FocusRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val todoId: Long,
    val todoNameSnapshot: String,
    val durationMinutes: Int,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val epochDay: Long,
    val abandoned: Boolean,
    val abandonReason: String,
    val note: String
)

@Entity(tableName = "future_events")
data class FutureEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val targetEpochDay: Long,
    val colorArgb: Int,
    val isPinned: Boolean,
    val repeatCycle: String = FutureRepeatCycle.NONE.name
)

fun TodoEntity.toDomain(): TodoItem {
    val validName = TodoName.create(name).getOrElse { TodoName.create("未命名待办").getOrThrow() }
    val timing = when (timingKind) {
        "COUNT_UP" -> TimingMode.CountUp
        "NO_TIMER" -> TimingMode.NoTimer
        else -> TimingMode.Countdown(countdownMinutes.coerceIn(1, 300))
    }
    val kind = when (todoKind) {
        "GOAL" -> TodoKind.Goal(
            targetValue = targetValue.coerceAtLeast(1),
            completedValue = completedValue.coerceAtLeast(0),
            unit = runCatching { ProgressUnit.valueOf(progressUnit) }.getOrDefault(ProgressUnit.MINUTES),
            customUnitName = customUnitName,
            deadlineEpochDay = deadlineEpochDay
        )
        "HABIT" -> TodoKind.Habit(
            cycle = runCatching { HabitCycle.valueOf(habitCycle) }.getOrDefault(HabitCycle.DAILY),
            targetCount = targetValue.coerceAtLeast(1),
            completedCount = completedValue.coerceAtLeast(0),
            nextResetEpochDay = nextResetEpochDay
        )
        else -> TodoKind.Normal
    }
    return TodoItem(
        id = TodoId(id),
        name = validName,
        timingMode = timing,
        kind = kind,
        collectionId = collectionId?.let { CollectionId(it) },
        hideNextDayAfterComplete = hideNextDayAfterComplete,
        isCompletedToday = isCompletedToday,
        sortOrder = sortOrder,
        cardBgResIndex = cardBgResIndex,
        cardBgUri = cardBgUri,
        createdAtMillis = createdAtMillis,
        estimatedPomodoros = estimatedPomodoros.coerceAtLeast(0),
        completedPomodoros = completedPomodoros.coerceAtLeast(0),
        priority = priority.coerceIn(0, 2)
    )
}

fun TodoItem.toEntity(): TodoEntity {
    val (timingKindStr, minutes) = when (timingMode) {
        is TimingMode.Countdown -> "COUNTDOWN" to timingMode.minutes
        TimingMode.CountUp -> "COUNT_UP" to 25
        TimingMode.NoTimer -> "NO_TIMER" to 0
    }
    return when (kind) {
        is TodoKind.Normal -> TodoEntity(
            id = id.value,
            name = name.value,
            timingKind = timingKindStr,
            countdownMinutes = minutes,
            todoKind = "NORMAL",
            targetValue = 0,
            completedValue = 0,
            progressUnit = ProgressUnit.MINUTES.name,
            customUnitName = "",
            deadlineEpochDay = null,
            habitCycle = HabitCycle.DAILY.name,
            nextResetEpochDay = 0L,
            collectionId = collectionId?.value,
            hideNextDayAfterComplete = hideNextDayAfterComplete,
            isCompletedToday = isCompletedToday,
            sortOrder = sortOrder,
            cardBgResIndex = cardBgResIndex,
            cardBgUri = cardBgUri,
            createdAtMillis = createdAtMillis,
            estimatedPomodoros = estimatedPomodoros,
            completedPomodoros = completedPomodoros,
            priority = priority
        )
        is TodoKind.Goal -> TodoEntity(
            id = id.value,
            name = name.value,
            timingKind = timingKindStr,
            countdownMinutes = minutes,
            todoKind = "GOAL",
            targetValue = kind.targetValue,
            completedValue = kind.completedValue,
            progressUnit = kind.unit.name,
            customUnitName = kind.customUnitName,
            deadlineEpochDay = kind.deadlineEpochDay,
            habitCycle = HabitCycle.DAILY.name,
            nextResetEpochDay = 0L,
            collectionId = collectionId?.value,
            hideNextDayAfterComplete = hideNextDayAfterComplete,
            isCompletedToday = isCompletedToday,
            sortOrder = sortOrder,
            cardBgResIndex = cardBgResIndex,
            cardBgUri = cardBgUri,
            createdAtMillis = createdAtMillis,
            estimatedPomodoros = estimatedPomodoros,
            completedPomodoros = completedPomodoros,
            priority = priority
        )
        is TodoKind.Habit -> TodoEntity(
            id = id.value,
            name = name.value,
            timingKind = timingKindStr,
            countdownMinutes = minutes,
            todoKind = "HABIT",
            targetValue = kind.targetCount,
            completedValue = kind.completedCount,
            progressUnit = ProgressUnit.TIMES.name,
            customUnitName = "",
            deadlineEpochDay = null,
            habitCycle = kind.cycle.name,
            nextResetEpochDay = kind.nextResetEpochDay,
            collectionId = collectionId?.value,
            hideNextDayAfterComplete = hideNextDayAfterComplete,
            isCompletedToday = isCompletedToday,
            sortOrder = sortOrder,
            cardBgResIndex = cardBgResIndex,
            cardBgUri = cardBgUri,
            createdAtMillis = createdAtMillis,
            estimatedPomodoros = estimatedPomodoros,
            completedPomodoros = completedPomodoros,
            priority = priority
        )
    }
}

fun CollectionEntity.toDomain(): TodoCollection = TodoCollection(
    id = CollectionId(id),
    name = TodoName.create(name).getOrElse { TodoName.create("默认待办集").getOrThrow() },
    colorArgb = colorArgb,
    serialExecution = serialExecution,
    isPinned = isPinned,
    sortOrder = sortOrder
)

fun TodoCollection.toEntity(): CollectionEntity = CollectionEntity(
    id = id.value,
    name = name.value,
    colorArgb = colorArgb,
    serialExecution = serialExecution,
    isPinned = isPinned,
    sortOrder = sortOrder
)

fun FocusRecord.toEntity(): FocusRecordEntity = FocusRecordEntity(
    id = id,
    todoId = todoId,
    todoNameSnapshot = todoNameSnapshot,
    durationMinutes = durationMinutes,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    epochDay = epochDay,
    abandoned = abandoned,
    abandonReason = abandonReason,
    note = note
)

fun FocusRecordEntity.toDomain(): FocusRecord = FocusRecord(
    id = id,
    todoId = todoId,
    todoNameSnapshot = todoNameSnapshot,
    durationMinutes = durationMinutes,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    epochDay = epochDay,
    abandoned = abandoned,
    abandonReason = abandonReason,
    note = note
)

fun FutureEventEntity.toDomain(): FutureEvent = FutureEvent(
    id = id,
    title = title,
    description = description,
    targetEpochDay = targetEpochDay,
    colorArgb = colorArgb,
    isPinned = isPinned,
    repeatCycle = runCatching { FutureRepeatCycle.valueOf(repeatCycle) }.getOrDefault(FutureRepeatCycle.NONE)
)

fun FutureEvent.toEntity(): FutureEventEntity = FutureEventEntity(
    id = id,
    title = title,
    description = description,
    targetEpochDay = targetEpochDay,
    colorArgb = colorArgb,
    isPinned = isPinned,
    repeatCycle = repeatCycle.name
)
