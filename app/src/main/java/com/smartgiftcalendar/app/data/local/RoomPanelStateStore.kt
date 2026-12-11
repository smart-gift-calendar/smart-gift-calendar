package com.smartgiftcalendar.app.data.local

import androidx.room.withTransaction
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.repository.AppState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * Room-backed [AppStateStore] that writes the panels as normalized rows instead of one JSON blob.
 *
 * Birthdays live in `persons`, gifts in `gifts`, orders in `orders`, discount codes in
 * `discount_codes`, and the organization profile, company events and invite registrations in their
 * own tables. A save rewrites those rows in one transaction so the tables always match the
 * in-memory snapshot; orders keep the gift row they were placed with, and a gift that is removed
 * from the catalogue is archived (`active = 0`) while its orders still reference it.
 *
 * [load] is a suspend function and runs on the IO dispatcher, so opening the database and reading
 * the panels never blocks the main thread. Saves are serialized on one writer thread, which keeps
 * two quick taps from writing an older snapshot last.
 */
class RoomPanelStateStore(
    private val database: AppDatabase,
    private val legacyStore: AppStateStore? = null,
    private val clock: () -> Long = System::currentTimeMillis
) : AppStateStore {

    private val writer = CoroutineScope(
        SupervisorJob() + Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    )

    override suspend fun load(): AppState? = withContext(Dispatchers.IO) {
        val stored = database.withTransaction { readState() }
        if (stored != null) return@withContext stored

        // First launch after the SharedPreferences build: import that snapshot once.
        val legacy = legacyStore?.load() ?: return@withContext null
        writeState(legacy)
        legacy
    }

    override fun save(state: AppState) {
        writer.launch {
            runCatching { writeState(state) }
        }
    }

    /** Reads every panel table; null means this database has not been written by the app yet. */
    private suspend fun readState(): AppState? {
        val profile = database.panelProfileDao().get() ?: return null
        val giftRows = database.giftDao().getAll()
        val giftsById = giftRows.associate { row -> row.id to row.toModel() }
        val orders = database.orderDao().getAll().mapNotNull { row ->
            giftsById[row.giftId]?.let { gift -> row.toModel(gift) }
        }

        return AppState(
            profile = profile.toModel(),
            birthdays = database.personDao().getAll().map { it.toModel() },
            // Archived gifts stay in the table for order history but leave the shop.
            gifts = giftRows.filter { it.active }.mapNotNull { giftsById[it.id] },
            orders = orders,
            discountCodes = database.discountCodeDao().getAll().map { it.toModel() },
            companyEvents = database.companyEventDao().getAll().map { it.toModel() },
            inviteRegistrations = database.inviteRegistrationDao().getAll().map { it.toModel() }
        )
    }

    /** Replaces the panel tables with [state] in a single transaction. */
    private suspend fun writeState(state: AppState) {
        database.withTransaction {
            val orderDao = database.orderDao()
            val personDao = database.personDao()
            val giftDao = database.giftDao()
            val discountDao = database.discountCodeDao()
            val eventDao = database.companyEventDao()
            val inviteDao = database.inviteRegistrationDao()

            // Children first: orders reference gifts, persons and discount codes.
            orderDao.deleteAll()
            personDao.deleteAll()
            giftDao.deleteAll()
            discountDao.deleteAll()
            eventDao.deleteAll()
            inviteDao.deleteAll()

            database.panelProfileDao().upsert(state.profile.toEntity())

            // Orders keep the gift they were placed with, even after it leaves the catalogue.
            // Value equality keeps one row for a gift shared by the catalogue and an order.
            val giftIds = HashMap<Gift, Long>()
            state.gifts.forEach { gift -> giftIds[gift] = giftDao.insert(gift.toEntity()) }
            state.orders.forEach { order ->
                if (!giftIds.containsKey(order.gift)) {
                    giftIds[order.gift] = giftDao.insert(order.gift.toEntity(active = false))
                }
            }

            state.discountCodes.forEach { discountDao.insert(it.toEntity()) }

            // Panel data is app-wide demo data; the owner is the first local account.
            val ownerId = database.userDao().firstId()
            if (ownerId != null) {
                state.birthdays.forEach { personDao.insert(it.toEntity(ownerId)) }
                state.orders.forEach { order ->
                    orderDao.insert(order.toEntity(ownerId, giftIds.getValue(order.gift)))
                }
            }

            state.companyEvents.forEach { eventDao.insert(it.toEntity()) }
            val now = clock()
            state.inviteRegistrations.forEach { inviteDao.insert(it.toEntity(now)) }
        }
    }
}
