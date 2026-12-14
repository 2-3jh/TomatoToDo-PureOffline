package com.offline.tomatotodo.pure

import android.app.Application
import androidx.room.Room
import com.offline.tomatotodo.pure.application.focus.CompleteFocusUseCase
import com.offline.tomatotodo.pure.application.todo.CreateTodoUseCase
import com.offline.tomatotodo.pure.application.todo.RolloverMidnightUseCase
import com.offline.tomatotodo.pure.infrastructure.persistence.AppDatabase
import com.offline.tomatotodo.pure.infrastructure.persistence.DataStoreRolloverStore
import com.offline.tomatotodo.pure.infrastructure.persistence.RoomCollectionRepository
import com.offline.tomatotodo.pure.infrastructure.persistence.RoomFocusRecordRepository
import com.offline.tomatotodo.pure.infrastructure.persistence.RoomFutureEventRepository
import com.offline.tomatotodo.pure.infrastructure.persistence.RoomTodoRepository
import com.offline.tomatotodo.pure.infrastructure.persistence.SystemClockProvider

class AppContainer(app: Application) {
    private val db: AppDatabase = Room.databaseBuilder(
        app,
        AppDatabase::class.java,
        "tomato_pure_offline.db"
    ).build()

    val clockProvider = SystemClockProvider()
    val rolloverStore = DataStoreRolloverStore(app)
    val todoRepository = RoomTodoRepository(db.todoDao())
    val collectionRepository = RoomCollectionRepository(db.collectionDao())
    val focusRecordRepository = RoomFocusRecordRepository(db.focusRecordDao())
    val futureEventRepository = RoomFutureEventRepository(db.futureEventDao())

    val createTodoUseCase = CreateTodoUseCase(todoRepository, clockProvider)
    val rolloverMidnightUseCase = RolloverMidnightUseCase(todoRepository, rolloverStore, clockProvider)
    val completeFocusUseCase = CompleteFocusUseCase(todoRepository, focusRecordRepository, clockProvider)
}

class TomatoPureApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
