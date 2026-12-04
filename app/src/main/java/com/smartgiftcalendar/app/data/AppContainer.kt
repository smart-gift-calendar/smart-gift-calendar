package com.smartgiftcalendar.app.data

import android.content.Context
import com.smartgiftcalendar.app.data.local.AppDatabase
import com.smartgiftcalendar.app.data.local.RoomAppStateStore
import com.smartgiftcalendar.app.data.local.SharedPreferencesAppStateStore
import com.smartgiftcalendar.app.data.repository.AppRepository
import com.smartgiftcalendar.app.data.repository.InMemoryAppRepository

/** Manual dependency container: one database, the demo store and the repositories built on them. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: AppDatabase = AppDatabase.getInstance(appContext)

    /** Calendar, shop, admin and organization data, persisted in Room across launches. */
    val appRepository: AppRepository = InMemoryAppRepository(
        store = RoomAppStateStore(
            dao = database.appSnapshotDao(),
            // Imports the snapshot written by the previous SharedPreferences build once.
            legacyStore = SharedPreferencesAppStateStore(appContext)
        )
    )

    val authRepository: AuthRepository = AuthRepository(
        userDao = database.userDao(),
        sessionStore = SessionStore(appContext)
    )
}
