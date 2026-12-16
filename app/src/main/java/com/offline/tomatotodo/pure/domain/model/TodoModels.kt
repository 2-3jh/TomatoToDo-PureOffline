package com.offline.tomatotodo.pure.domain.model

@JvmInline
value class TodoId(val value: Long)

@JvmInline
value class CollectionId(val value: Long)

@JvmInline
value class TodoName private constructor(val value: String) {
    companion object {
        private val FORBIDDEN_CHARS = charArrayOf('\'', '\\', '@')

        fun create(raw: String): Result<TodoName> {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                return Result.failure(IllegalArgumentException("待办名称不能为空"))
            }
            if (trimmed.length > 30) {
                return Result.failure(IllegalArgumentException("待办名称不能超过 30 个字符"))
            }
            if (FORBIDDEN_CHARS.any { trimmed.contains(it) }) {
                return Result.failure(IllegalArgumentException("待办名称不能包含 ' \\ @ 等特殊字符"))
            }
            return Result.success(TodoName(trimmed))
        }
    }
}

sealed interface TimingMode {
    data class Countdown(val minutes: Int) : TimingMode {
        init {
            require(minutes in 1..300) { "倒计时时长必须在 1~300 分钟之间" }
        }
    }

    data object CountUp : TimingMode
    data object NoTimer : TimingMode
}

enum class HabitCycle { DAILY, WEEKLY, MONTHLY }

enum class ProgressUnit { MINUTES, TIMES, CUSTOM }

sealed interface TodoKind {
    data object Normal : TodoKind

    data class Goal(
        val targetValue: Int,
        val completedValue: Int = 0,
        val unit: ProgressUnit = ProgressUnit.MINUTES,
        val customUnitName: String = "",
        val deadlineEpochDay: Long? = null
    ) : TodoKind {
        init {
            require(targetValue > 0) { "目标总量必须大于 0" }
        }
    }

    data class Habit(
        val cycle: HabitCycle = HabitCycle.DAILY,
        val targetCount: Int = 1,
        val completedCount: Int = 0,
        val nextResetEpochDay: Long = 0L
    ) : TodoKind {
        init {
            require(targetCount > 0) { "习惯目标次数必须大于 0" }
        }
    }
}

data class TodoItem(
    val id: TodoId = TodoId(0L),
    val name: TodoName,
    val timingMode: TimingMode = TimingMode.Countdown(25),
    val kind: TodoKind = TodoKind.Normal,
    val collectionId: CollectionId? = null,
    val hideNextDayAfterComplete: Boolean = false,
    val isCompletedToday: Boolean = false,
    val sortOrder: Int = 0,
    val cardBgResIndex: Int = 0,
    val cardBgUri: String? = null,
    val createdAtMillis: Long = 0L,
    val estimatedPomodoros: Int = 0,
    val completedPomodoros: Int = 0,
    val priority: Int = 0 // 0=普通, 1=重要, 2=紧急重要
)

data class TodoCollection(
    val id: CollectionId = CollectionId(0L),
    val name: TodoName,
    val colorArgb: Int,
    val serialExecution: Boolean = false,
    val isPinned: Boolean = false,
    val sortOrder: Int = 0
)

enum class FutureRepeatCycle(val displayName: String) {
    NONE("单次"),
    WEEKLY("每周"),
    MONTHLY("每月"),
    YEARLY("每年/纪念日")
}

data class FutureEvent(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val targetEpochDay: Long,
    val colorArgb: Int,
    val isPinned: Boolean = false,
    val repeatCycle: FutureRepeatCycle = FutureRepeatCycle.NONE
)
