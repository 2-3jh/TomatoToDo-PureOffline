package com.offline.tomatotodo.pure.domain.port

import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.FocusRecord
import com.offline.tomatotodo.pure.domain.model.FutureEvent
import com.offline.tomatotodo.pure.domain.model.TodoCollection
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import kotlinx.coroutines.flow.Flow

interface TodoRepository {
    fun observeInboxTodos(): Flow<List<TodoItem>>
    fun observeTodosByCollection(collectionId: CollectionId): Flow<List<TodoItem>>
    suspend fun getAllTodos(): List<TodoItem>
    suspend fun findById(id: TodoId): TodoItem?
    suspend fun existsByName(name: String, excludeId: TodoId? = null): Boolean
    suspend fun save(item: TodoItem): TodoId
    suspend fun update(item: TodoItem)
    suspend fun delete(id: TodoId)
    suspend fun clearAll()
}

interface CollectionRepository {
    fun observeCollections(): Flow<List<TodoCollection>>
    suspend fun existsByName(name: String, excludeId: CollectionId? = null): Boolean
    suspend fun save(collection: TodoCollection): CollectionId
    suspend fun update(collection: TodoCollection)
    suspend fun delete(id: CollectionId)
    suspend fun clearAll()
}

interface FocusRecordRepository {
    fun observeAll(): Flow<List<FocusRecord>>
    fun observeRecordsByEpochDay(epochDay: Long): Flow<List<FocusRecord>>
    suspend fun insertAll(records: List<FocusRecord>)
    suspend fun clearAll()
}

interface FutureEventRepository {
    fun observeAll(): Flow<List<FutureEvent>>
    suspend fun save(event: FutureEvent): Long
    suspend fun delete(id: Long)
    suspend fun clearAll()
}

interface ClockProvider {
    fun nowMillis(): Long
    fun elapsedRealtimeMillis(): Long
    fun currentEpochDay(): Long
    fun epochDayOf(epochMillis: Long): Long
    fun nextMidnightMillisAfter(epochMillis: Long): Long
}

interface RolloverStateStore {
    suspend fun getLastRolloverEpochDay(): Long?
    suspend fun setLastRolloverEpochDay(epochDay: Long)
}
