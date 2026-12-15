package com.offline.tomatotodo.pure.infrastructure.persistence

import android.content.Context
import android.os.SystemClock
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.offline.tomatotodo.pure.domain.model.CollectionId
import com.offline.tomatotodo.pure.domain.model.FocusRecord
import com.offline.tomatotodo.pure.domain.model.FutureEvent
import com.offline.tomatotodo.pure.domain.model.TodoCollection
import com.offline.tomatotodo.pure.domain.model.TodoId
import com.offline.tomatotodo.pure.domain.model.TodoItem
import com.offline.tomatotodo.pure.domain.port.ClockProvider
import com.offline.tomatotodo.pure.domain.port.CollectionRepository
import com.offline.tomatotodo.pure.domain.port.FocusRecordRepository
import com.offline.tomatotodo.pure.domain.port.FutureEventRepository
import com.offline.tomatotodo.pure.domain.port.RolloverStateStore
import com.offline.tomatotodo.pure.domain.port.TodoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.TimeZone

private val Context.appDataStore by preferencesDataStore(name = "tomato_pure_prefs")

class RoomTodoRepository(private val dao: TodoDao) : TodoRepository {
    override fun observeInboxTodos(): Flow<List<TodoItem>> =
        dao.observeInbox().map { list -> list.map { it.toDomain() } }

    override fun observeTodosByCollection(collectionId: CollectionId): Flow<List<TodoItem>> =
        dao.observeByCollection(collectionId.value).map { list -> list.map { it.toDomain() } }

    override suspend fun getAllTodos(): List<TodoItem> = dao.getAll().map { it.toDomain() }

    override suspend fun findById(id: TodoId): TodoItem? = dao.findById(id.value)?.toDomain()

    override suspend fun existsByName(name: String, excludeId: TodoId?): Boolean =
        dao.countByName(name, excludeId?.value ?: -1L) > 0

    override suspend fun save(item: TodoItem): TodoId = TodoId(dao.insert(item.toEntity()))

    override suspend fun update(item: TodoItem) = dao.update(item.toEntity())

    override suspend fun delete(id: TodoId) = dao.deleteById(id.value)

    override suspend fun clearAll() = dao.deleteAll()
}

class RoomCollectionRepository(private val dao: CollectionDao) : CollectionRepository {
    override fun observeCollections(): Flow<List<TodoCollection>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun existsByName(name: String, excludeId: CollectionId?): Boolean =
        dao.countByName(name, excludeId?.value ?: -1L) > 0

    override suspend fun save(collection: TodoCollection): CollectionId =
        CollectionId(dao.insert(collection.toEntity()))

    override suspend fun update(collection: TodoCollection) = dao.update(collection.toEntity())

    override suspend fun delete(id: CollectionId) = dao.deleteById(id.value)

    override suspend fun clearAll() = dao.deleteAll()
}

class RoomFocusRecordRepository(private val dao: FocusRecordDao) : FocusRecordRepository {
    override fun observeAll(): Flow<List<FocusRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeRecordsByEpochDay(epochDay: Long): Flow<List<FocusRecord>> =
        dao.observeByEpochDay(epochDay).map { list -> list.map { it.toDomain() } }

    override suspend fun insertAll(records: List<FocusRecord>) =
        dao.insertAll(records.map { it.toEntity() })

    override suspend fun clearAll() = dao.deleteAll()
}

class RoomFutureEventRepository(private val dao: FutureEventDao) : FutureEventRepository {
    override fun observeAll(): Flow<List<FutureEvent>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun save(event: FutureEvent): Long = dao.insert(event.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun clearAll() = dao.deleteAll()
}

class SystemClockProvider : ClockProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()

    override fun currentEpochDay(): Long = epochDayOf(nowMillis())

    override fun epochDayOf(epochMillis: Long): Long {
        val offset = TimeZone.getDefault().getOffset(epochMillis)
        return (epochMillis + offset) / 86_400_000L
    }

    override fun nextMidnightMillisAfter(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}

class DataStoreRolloverStore(private val context: Context) : RolloverStateStore {
    private val keyLastDay = longPreferencesKey("last_rollover_epoch_day")

    override suspend fun getLastRolloverEpochDay(): Long? =
        context.appDataStore.data.first()[keyLastDay]

    override suspend fun setLastRolloverEpochDay(epochDay: Long) {
        context.appDataStore.edit { it[keyLastDay] = epochDay }
    }
}
