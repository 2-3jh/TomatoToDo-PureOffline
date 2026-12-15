package com.offline.tomatotodo.pure.infrastructure.persistence

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todo_items WHERE collectionId IS NULL ORDER BY isCompletedToday ASC, priority DESC, sortOrder ASC, id DESC")
    fun observeInbox(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todo_items WHERE collectionId = :collectionId ORDER BY isCompletedToday ASC, sortOrder ASC, id DESC")
    fun observeByCollection(collectionId: Long): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todo_items")
    suspend fun getAll(): List<TodoEntity>

    @Query("SELECT * FROM todo_items WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): TodoEntity?

    @Query("SELECT COUNT(*) FROM todo_items WHERE name = :name AND id != :excludeId")
    suspend fun countByName(name: String, excludeId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: TodoEntity): Long

    @Update
    suspend fun update(entity: TodoEntity)

    @Query("DELETE FROM todo_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM todo_items")
    suspend fun deleteAll()
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM todo_collections ORDER BY isPinned DESC, sortOrder ASC, id DESC")
    fun observeAll(): Flow<List<CollectionEntity>>

    @Query("SELECT COUNT(*) FROM todo_collections WHERE name = :name AND id != :excludeId")
    suspend fun countByName(name: String, excludeId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CollectionEntity): Long

    @Update
    suspend fun update(entity: CollectionEntity)

    @Query("DELETE FROM todo_collections WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM todo_collections")
    suspend fun deleteAll()
}

@Dao
interface FocusRecordDao {
    @Query("SELECT * FROM focus_records ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<FocusRecordEntity>>

    @Query("SELECT * FROM focus_records WHERE epochDay = :epochDay ORDER BY startedAtMillis DESC")
    fun observeByEpochDay(epochDay: Long): Flow<List<FocusRecordEntity>>

    @Insert
    suspend fun insertAll(records: List<FocusRecordEntity>)

    @Query("DELETE FROM focus_records")
    suspend fun deleteAll()
}

@Dao
interface FutureEventDao {
    @Query("SELECT * FROM future_events ORDER BY isPinned DESC, targetEpochDay ASC")
    fun observeAll(): Flow<List<FutureEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FutureEventEntity): Long

    @Query("DELETE FROM future_events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM future_events")
    suspend fun deleteAll()
}

@Database(
    entities = [TodoEntity::class, CollectionEntity::class, FocusRecordEntity::class, FutureEventEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
    abstract fun collectionDao(): CollectionDao
    abstract fun focusRecordDao(): FocusRecordDao
    abstract fun futureEventDao(): FutureEventDao

    companion object {
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE todo_items ADD COLUMN estimatedPomodoros INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE todo_items ADD COLUMN completedPomodoros INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE todo_items ADD COLUMN priority INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE future_events ADD COLUMN repeatCycle TEXT NOT NULL DEFAULT 'NONE'")
            }
        }
    }
}
