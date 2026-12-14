package com.smartgiftcalendar.app.data

import android.content.Context
import com.smartgiftcalendar.app.data.local.AppDatabase
import com.smartgiftcalendar.app.data.local.SharedPreferencesAppStateStore
import com.smartgiftcalendar.app.data.repository.AppRepositoryFactory

/** Manual dependency container: one database, auth and a repository per signed-in account. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: AppDatabase = AppDatabase.getInstance(appContext)

    /**
     * Calendar, shop, admin and organization data, scoped by the signed-in account.
     *
     * The legacy store is passed along so the first account can import a pre-Room snapshot once;
     * every other account starts from its own empty personal state and the shared catalogue.
     */
    val repositoryFactory: AppRepositoryFactory = AppRepositoryFactory(
        database = database,
        legacyStore = SharedPreferencesAppStateStore(appContext)
    )

    val authRepository: AuthRepository = AuthRepository(
        userDao = database.userDao(),
        sessionStore = SessionStore(appContext)
    )
}
