package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.local.AppDatabase
import com.smartgiftcalendar.app.data.local.AppStateStore
import com.smartgiftcalendar.app.data.local.RoomPanelStateStore
import com.smartgiftcalendar.app.data.model.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.LocalDate

/**
 * Creates one repository per signed-in account.
 *
 * Every repository gets its own owner-scoped [RoomPanelStateStore], so switching accounts swaps
 * the whole snapshot instead of reusing a global one. The instances are cached by account id, which
 * keeps ViewModels and reminders looking at the same state during a session while still creating a
 * separate repository for the next account.
 */
class AppRepositoryFactory(
    private val database: AppDatabase,
    private val legacyStore: AppStateStore? = null,
    private val currentDate: () -> LocalDate = { LocalDate.now() },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {

    private val lock = Any()
    private val repositories = LinkedHashMap<Long, InMemoryAppRepository>()
    private val stores = LinkedHashMap<Long, RoomPanelStateStore>()
    private var activeUserId: Long? = null

    /** The repository for [user], created on first use and reused during that session. */
    fun forUser(user: SessionUser): AppRepository = synchronized(lock) {
        val repository = repositories.getOrPut(user.id) {
            val profile = initialProfile(user)
            val startState = DemoData.accountState(
                name = profile.name,
                inviteCode = profile.inviteCode,
                today = currentDate()
            )
            val store = RoomPanelStateStore(
                database = database,
                ownerId = user.id,
                initialProfile = profile,
                isAdmin = user.role == UserRole.ADMIN,
                sellerId = user.id,
                legacyStore = legacyStore,
                seedState = startState
            )
            stores[user.id] = store
            InMemoryAppRepository(
                initialState = startState,
                resetState = startState,
                currentDate = currentDate,
                store = store,
                scope = scope,
                accountId = user.id.toString()
            )
        }

        // Coming back to an account must show changes made from another account (for example an
        // admin advancing an order). The cached snapshot is refreshed from Room on every switch.
        if (activeUserId != null && activeUserId != user.id) {
            repository.refresh()
        }
        activeUserId = user.id
        repository
    }

    /** Waits for the account's queued writes; useful for tests and orderly shutdown. */
    suspend fun flush(userId: Long) {
        stores[userId]?.flush()
    }

    /** Waits for every account's queued writes. */
    suspend fun flushAll() {
        val snapshots = synchronized(lock) { stores.values.toList() }
        snapshots.forEach { it.flush() }
    }

    private fun initialProfile(user: SessionUser) = UserProfile(
        name = user.name,
        inviteCode = inviteCodeFor(user.id)
    )

    companion object {
        /** Each account gets a distinct personal code derived from its stable numeric id. */
        fun inviteCodeFor(userId: Long): String = "GIFT$userId"
    }
}
