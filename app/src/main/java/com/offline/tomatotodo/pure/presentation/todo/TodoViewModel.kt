package com.offline.tomatotodo.pure.presentation.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.offline.tomatotodo.pure.AppContainer
import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.FocusRecord
import com.offline.tomatotodo.pure.domain.model.FutureEvent
import com.offline.tomatotodo.pure.domain.model.FutureRepeatCycle
import com.offline.tomatotodo.pure.domain.model.TimingMode
import com.offline.tomatotodo.pure.domain.model.TodoCollection
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.model.TodoKind
import com.offline.tomatotodo.pure.domain.model.TodoName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodoViewModel(private val container: AppContainer) : ViewModel() {

    val inboxTodos: StateFlow<List<TodoItem>> = container.todoRepository
        .observeInboxTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collections: StateFlow<List<TodoCollection>> = container.collectionRepository
        .observeCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFocusRecords: StateFlow<List<FocusRecord>> = container.focusRecordRepository
        .observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val futureEvents: StateFlow<List<FutureEvent>> = container.futureEventRepository
        .observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        viewModelScope.launch {
            container.rolloverMidnightUseCase()
            seedDefaultTutorialsIfEmpty()
        }
    }

    private suspend fun seedDefaultTutorialsIfEmpty() {
        if (container.todoRepository.getAllTodos().isNotEmpty()) return
        val defaults = listOf(
            Triple("点击右侧「开始」体验专注计时", TimingMode.Countdown(25), 0),
            Triple("点击右上角 + 添加目标或养习惯", TimingMode.Countdown(15), 1),
            Triple("长按卡片可编辑或删除待办", TimingMode.CountUp, 2)
        )
        defaults.forEach { (name, mode, bgIdx) ->
            container.createTodoUseCase(
                rawName = name,
                timingMode = mode,
                kind = TodoKind.Normal,
                cardBgResIndex = bgIdx
            )
        }
    }

    fun createTodo(
        rawName: String,
        timingMode: TimingMode,
        kind: TodoKind,
        hideNextDayAfterComplete: Boolean,
        collectionId: CollectionId? = null,
        estimatedPomodoros: Int = 0,
        priority: Int = 0,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val idx = (inboxTodos.value.size) % 8
            val result = container.createTodoUseCase(
                rawName = rawName,
                timingMode = timingMode,
                kind = kind,
                collectionId = collectionId,
                hideNextDayAfterComplete = hideNextDayAfterComplete,
                cardBgResIndex = idx,
                estimatedPomodoros = estimatedPomodoros,
                priority = priority
            )
            result.onSuccess {
                container.webDavSyncManager.clearTodoDeleted(rawName.trim())
                onSuccess()
            }.onFailure { _errorMessage.value = it.message ?: "创建失败" }
        }
    }

    fun createCollection(rawName: String, colorArgb: Int, serialExecution: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val validName = TodoName.create(rawName).getOrElse {
                _errorMessage.value = it.message
                return@launch
            }
            if (container.collectionRepository.existsByName(validName.value)) {
                _errorMessage.value = "已存在同名待办集「${validName.value}」"
                return@launch
            }
            container.collectionRepository.save(
                TodoCollection(
                    name = validName,
                    colorArgb = colorArgb,
                    serialExecution = serialExecution
                )
            )
            container.webDavSyncManager.clearCollectionDeleted(validName.value)
            onSuccess()
        }
    }

    val timerController = container.timerController

    fun startTodoFocus(item: TodoItem, onOpenTimer: () -> Unit) {
        if (item.timingMode == TimingMode.NoTimer) {
            completeInstantTodo(item)
        } else {
            timerController.startFocus(item)
            onOpenTimer()
        }
    }

    fun startCollectionSerial(collection: TodoCollection, onOpenTimer: () -> Unit) {
        viewModelScope.launch {
            val allTodos = container.todoRepository.getAllTodos()
            val colTodos = allTodos.filter { it.collectionId == collection.id && it.timingMode != TimingMode.NoTimer }
            if (colTodos.isEmpty()) {
                _errorMessage.value = "待办集「${collection.name.value}」暂无可计时的待办"
                return@launch
            }
            timerController.startCollectionQueue(colTodos)
            onOpenTimer()
        }
    }

    fun completeInstantTodo(item: TodoItem) {
        viewModelScope.launch {
            val now = container.clockProvider.nowMillis()
            val durationMs = when (val mode = item.timingMode) {
                is TimingMode.Countdown -> mode.minutes * 60_000L
                TimingMode.CountUp -> 25 * 60_000L
                TimingMode.NoTimer -> 0L
            }
            container.completeFocusUseCase(
                todoId = item.id,
                startedAtMillis = now - durationMs,
                endedAtMillis = now
            )
        }
    }

    fun toggleTodoCompletion(item: TodoItem, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            if (item.isCompletedToday) {
                container.todoRepository.update(item.copy(isCompletedToday = false))
                onDone(false)
            } else {
                val now = container.clockProvider.nowMillis()
                val durationMs = when (val mode = item.timingMode) {
                    is TimingMode.Countdown -> mode.minutes * 60_000L
                    TimingMode.CountUp -> 25 * 60_000L
                    TimingMode.NoTimer -> 0L
                }
                container.completeFocusUseCase(
                    todoId = item.id,
                    startedAtMillis = now - durationMs,
                    endedAtMillis = now
                )
                onDone(true)
            }
        }
    }

    fun observeTodosInCollection(collectionId: CollectionId) =
        container.todoRepository.observeTodosByCollection(collectionId)

    fun updateTodo(
        existing: TodoItem,
        rawName: String,
        timingMode: TimingMode,
        kind: TodoKind,
        hideNextDayAfterComplete: Boolean,
        collectionId: CollectionId?,
        estimatedPomodoros: Int = existing.estimatedPomodoros,
        priority: Int = existing.priority,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = container.updateTodoUseCase(
                existing = existing,
                rawName = rawName,
                timingMode = timingMode,
                kind = kind,
                collectionId = collectionId,
                hideNextDayAfterComplete = hideNextDayAfterComplete,
                estimatedPomodoros = estimatedPomodoros,
                priority = priority
            )
            result.onSuccess {
                val newTrimmed = rawName.trim()
                if (existing.name.value != newTrimmed) {
                    container.webDavSyncManager.recordTodoDeleted(existing.name.value)
                }
                container.webDavSyncManager.clearTodoDeleted(newTrimmed)
                onSuccess()
            }.onFailure { _errorMessage.value = it.message ?: "更新失败" }
        }
    }

    fun deleteTodo(id: TodoId) {
        viewModelScope.launch {
            val existing = container.todoRepository.findById(id)
            if (existing != null) {
                container.webDavSyncManager.recordTodoDeleted(existing.name.value)
            }
            container.todoRepository.delete(id)
        }
    }

    fun deleteCollection(id: CollectionId) {
        viewModelScope.launch {
            val existing = collections.value.firstOrNull { it.id == id }
            if (existing != null) {
                container.webDavSyncManager.recordCollectionDeleted(existing.name.value)
            }
            container.collectionRepository.delete(id)
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun showMessage(msg: String) {
        _errorMessage.value = msg
    }

    fun currentEpochDay(): Long = container.clockProvider.currentEpochDay()

    fun createFutureEvent(
        title: String,
        targetEpochDay: Long,
        colorArgb: Int,
        repeatCycle: FutureRepeatCycle = FutureRepeatCycle.NONE,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            container.futureEventRepository.save(
                FutureEvent(
                    title = title,
                    targetEpochDay = targetEpochDay,
                    colorArgb = colorArgb,
                    repeatCycle = repeatCycle
                )
            )
            container.webDavSyncManager.clearEventDeleted(title, targetEpochDay, repeatCycle.name)
            onSuccess()
        }
    }

    fun deleteFutureEvent(id: Long) {
        viewModelScope.launch {
            val existing = futureEvents.value.firstOrNull { it.id == id }
            if (existing != null) {
                container.webDavSyncManager.recordEventDeleted(existing)
            }
            container.futureEventRepository.delete(id)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TodoViewModel(container) as T
    }
}
