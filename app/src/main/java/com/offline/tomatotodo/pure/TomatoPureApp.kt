package com.offline.tomatotodo.pure

import android.app.Application
import androidx.room.Room
import com.offline.tomatotodo.pure.application.focus.CompleteFocusUseCase
import com.offline.tomatotodo.pure.application.todo.CreateTodoUseCase
import com.offline.tomatotodo.pure.application.todo.RolloverMidnightUseCase
import com.offline.tomatotodo.pure.application.todo.UpdateTodoUseCase
import com.offline.tomatotodo.pure.domain.port.ClockProvider
import com.offline.tomatotodo.pure.infrastructure.audio.MultiTrackAudioMixer
import com.offline.tomatotodo.pure.infrastructure.importexport.LocalResourceAndBackupManager
import com.offline.tomatotodo.pure.infrastructure.sync.WebDavSyncManager
import com.offline.tomatotodo.pure.infrastructure.persistence.AppDatabase
import com.offline.tomatotodo.pure.infrastructure.persistence.DataStoreRolloverStore
import com.offline.tomatotodo.pure.infrastructure.persistence.RoomCollectionRepository
import com.offline.tomatotodo.pure.infrastructure.persistence.RoomFocusRecordRepository
import com.offline.tomatotodo.pure.infrastructure.persistence.RoomFutureEventRepository
import com.offline.tomatotodo.pure.infrastructure.persistence.RoomTodoRepository
import com.offline.tomatotodo.pure.infrastructure.persistence.SystemClockProvider
import com.offline.tomatotodo.pure.infrastructure.timer.DataStoreActiveSessionStore
import com.offline.tomatotodo.pure.infrastructure.timer.FocusTimerController
import com.offline.tomatotodo.pure.infrastructure.xueba.XuebaLockController

class AppContainer(app: Application) {
    val database: AppDatabase = Room.databaseBuilder(
        app,
        AppDatabase::class.java,
        "tomato_pure.db"
    ).addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3).build()
    val clockProvider: ClockProvider = SystemClockProvider()

    val todoRepository = RoomTodoRepository(database.todoDao())
    val collectionRepository = RoomCollectionRepository(database.collectionDao())
    val focusRecordRepository = RoomFocusRecordRepository(database.focusRecordDao())
    val futureEventRepository = RoomFutureEventRepository(database.futureEventDao())
    private val rolloverStore = DataStoreRolloverStore(app)

    val createTodoUseCase = CreateTodoUseCase(todoRepository, clockProvider)
    val updateTodoUseCase = UpdateTodoUseCase(todoRepository, clockProvider)
    val rolloverMidnightUseCase = RolloverMidnightUseCase(todoRepository, rolloverStore, clockProvider)
    val completeFocusUseCase = CompleteFocusUseCase(todoRepository, focusRecordRepository, clockProvider)

    val sessionStore = DataStoreActiveSessionStore(app)
    val audioMixer = MultiTrackAudioMixer(app)
    val webDavSyncManager = WebDavSyncManager(
        app = app,
        todoRepository = todoRepository,
        collectionRepository = collectionRepository,
        focusRecordRepository = focusRecordRepository,
        futureEventRepository = futureEventRepository
    )
    val timerController = FocusTimerController(
        app = app,
        clockProvider = clockProvider,
        todoRepository = todoRepository,
        completeFocusUseCase = completeFocusUseCase,
        sessionStore = sessionStore,
        audioMixer = audioMixer,
        onFocusRecordSaved = { webDavSyncManager.triggerAutoSyncIfEnabled() }
    )

    val xuebaController = XuebaLockController(app)
    val resourceManager = LocalResourceAndBackupManager(
        app = app,
        todoRepository = todoRepository,
        collectionRepository = collectionRepository,
        focusRecordRepository = focusRecordRepository,
        futureEventRepository = futureEventRepository
    )
}

class TomatoPureApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
