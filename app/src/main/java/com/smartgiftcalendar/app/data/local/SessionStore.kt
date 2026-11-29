package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The signed-in account as saved on disk: only the id and the role are kept. */
data class StoredSession(val userId: Long, val role: String)

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_session")

/** Stores the signed-in account so the session survives closing the app. */
class SessionStore(context: Context) {

    private val dataStore = context.applicationContext.sessionDataStore

    val session: Flow<StoredSession?> = dataStore.data.map { preferences ->
        val userId = preferences[KEY_USER_ID]
        val role = preferences[KEY_ROLE]
        if (userId != null && role != null) StoredSession(userId = userId, role = role) else null
    }

    suspend fun save(userId: Long, role: String) {
        dataStore.edit { preferences ->
            preferences[KEY_USER_ID] = userId
            preferences[KEY_ROLE] = role
        }
    }

    suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(KEY_USER_ID)
            preferences.remove(KEY_ROLE)
        }
    }

    private companion object {
        val KEY_USER_ID = longPreferencesKey("current_user_id")
        val KEY_ROLE = stringPreferencesKey("current_user_role")
    }
}
