package com.offline.tomatotodo.pure

import com.offline.tomatotodo.pure.application.focus.CompleteFocusUseCase
import com.offline.tomatotodo.pure.application.todo.CreateTodoUseCase
import com.offline.tomatotodo.pure.application.todo.RolloverMidnightUseCase
import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.FocusRecord
import com.offline.tomatotodo.pure.domain.model.HabitCycle
import com.offline.tomatotodo.pure.domain.model.ProgressUnit
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.model.TodoKind
import com.offline.tomatotodo.pure.domain.port.ClockProvider
import com.offline.tomatotodo.pure.domain.port.FocusRecordRepository
import com.offline.tomatotodo.pure.domain.port.RolloverStateStore
import com.offline.tomatotodo.pure.domain.port.TodoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodoAndFocusUseCaseTest {

    private class FakeClockProvider(
        var now: Long = 0L
    ) : ClockProvider {
        override fun nowMillis(): Long = now
        override fun elapsedRealtimeMillis(): Long = now
        override fun currentEpochDay(): Long = now / 86_400_000L
        override fun epochDayOf(epochMillis: Long): Long = epochMillis / 86_400_000L
        override fun nextMidnightMillisAfter(epochMillis: Long): Long =
            ((epochMillis / 86_400_000L) + 1L) * 86_400_000L
    }

    private class InMemoryTodoRepository : TodoRepository {
        private var nextId = 1L
        private val items = MutableStateFlow<List<TodoItem>>(emptyList())

        override fun observeInboxTodos(): Flow<List<TodoItem>> =
            items.map { list -> list.filter { it.collectionId == null } }

        override fun observeTodosByCollection(collectionId: CollectionId): Flow<List<TodoItem>> =
            items.map { list -> list.filter { it.collectionId == collectionId } }

        override suspend fun getAllTodos(): List<TodoItem> = items.value
        override suspend fun findById(id: TodoId): TodoItem? = items.value.find { it.id == id }
        override suspend fun existsByName(name: String, excludeId: TodoId?): Boolean =
            items.value.any { it.name.value == name && it.id != excludeId }

        override suspend fun save(item: TodoItem): TodoId {
            val assigned = TodoId(nextId++)
            items.value = items.value + item.copy(id = assigned)
            return assigned
        }

        override suspend fun update(item: TodoItem) {
            items.value = items.value.map { if (it.id == item.id) item else it }
        }

        override suspend fun delete(id: TodoId) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun clearAll() {
            items.value = emptyList()
        }
    }

    private class InMemoryFocusRecordRepository : FocusRecordRepository {
        val records = MutableStateFlow<List<FocusRecord>>(emptyList())
        override fun observeAll(): Flow<List<FocusRecord>> = records
        override fun observeRecordsByEpochDay(epochDay: Long): Flow<List<FocusRecord>> =
            records.map { list -> list.filter { it.epochDay == epochDay } }

        override suspend fun insertAll(records: List<FocusRecord>) {
            this.records.value = this.records.value + records
        }

        override suspend fun clearAll() {
            this.records.value = emptyList()
        }
    }

    private class InMemoryRolloverStore : RolloverStateStore {
        var lastDay: Long? = null
        override suspend fun getLastRolloverEpochDay(): Long? = lastDay
        override suspend fun setLastRolloverEpochDay(epochDay: Long) {
            lastDay = epochDay
        }
    }

    @Test
    fun createTodo_rejectsBlankAndDuplicateNames() = runTest {
        val repo = InMemoryTodoRepository()
        val useCase = CreateTodoUseCase(repo, FakeClockProvider(1_000L))

        assertTrue(useCase("   ", TimingMode.Countdown(25), TodoKind.Normal).isFailure)
        val first = useCase("高数刷题", TimingMode.Countdown(25), TodoKind.Normal)
        assertTrue(first.isSuccess)
        val duplicate = useCase("高数刷题", TimingMode.CountUp, TodoKind.Normal)
        assertTrue(duplicate.isFailure)
    }

    @Test
    fun completeFocus_splitsAcrossMidnightAndUpdatesGoalProgress() = runTest {
        val repo = InMemoryTodoRepository()
        val recordRepo = InMemoryFocusRecordRepository()
        val clock = FakeClockProvider(0L)
        val createTodo = CreateTodoUseCase(repo, clock)
        val completeFocus = CompleteFocusUseCase(repo, recordRepo, clock)

        val goalId = createTodo(
            rawName = "英语阅读",
            timingMode = TimingMode.Countdown(25),
            kind = TodoKind.Goal(targetValue = 100, unit = ProgressUnit.MINUTES)
        ).getOrThrow()

        // 23:50 on Day 0 -> 00:15 on Day 1 (25 minutes total: 10m + 15m)
        val start = 86_400_000L - 10 * 60_000L
        val end = 86_400_000L + 15 * 60_000L
        completeFocus(goalId, start, end)

        val savedRecords = recordRepo.records.value
        assertEquals(2, savedRecords.size)
        assertEquals(0L, savedRecords[0].epochDay)
        assertEquals(10, savedRecords[0].durationMinutes)
        assertEquals(1L, savedRecords[1].epochDay)
        assertEquals(15, savedRecords[1].durationMinutes)

        val updatedGoal = repo.findById(goalId)!!
        assertTrue(updatedGoal.isCompletedToday)
        assertEquals(25, (updatedGoal.kind as TodoKind.Goal).completedValue)
    }

    @Test
    fun rolloverMidnight_isIdempotentAndResetsHabitsAndDeletesOneShotTodos() = runTest {
        val repo = InMemoryTodoRepository()
        val store = InMemoryRolloverStore()
        val clock = FakeClockProvider(0L)
        val createTodo = CreateTodoUseCase(repo, clock)
        val completeFocus = CompleteFocusUseCase(repo, InMemoryFocusRecordRepository(), clock)
        val rollover = RolloverMidnightUseCase(repo, store, clock)

        val oneShotId = createTodo("取快递", TimingMode.NoTimer, TodoKind.Normal, hideNextDayAfterComplete = true).getOrThrow()
        val habitId = createTodo("背单词", TimingMode.Countdown(25), TodoKind.Habit(HabitCycle.DAILY, targetCount = 1)).getOrThrow()
        completeFocus(oneShotId, 10_000L, 10_000L)
        completeFocus(habitId, 10_000L, 25 * 60_000L + 10_000L)

        // Advance to Day 1
        clock.now = 86_400_000L
        assertTrue(rollover())
        assertFalse(rollover()) // idempotent on same day

        assertEquals(null, repo.findById(oneShotId))
        val resetHabit = repo.findById(habitId)!!
        assertFalse(resetHabit.isCompletedToday)
        assertEquals(0, (resetHabit.kind as TodoKind.Habit).completedCount)
    }
}
