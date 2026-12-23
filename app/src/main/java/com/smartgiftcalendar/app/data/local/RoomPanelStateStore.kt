package com.smartgiftcalendar.app.data.local

import androidx.room.withTransaction
import com.smartgiftcalendar.app.data.local.entity.Gift as GiftEntity
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.UserProfile
import com.smartgiftcalendar.app.data.repository.AppState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Room-backed [AppStateStore] scoped to one signed-in account.
 *
 * Birthdays, the profile, orders, company events and invite registrations are read and written
 * only for [ownerId], so two accounts can never replace each other's rows. The gift catalogue and
 * discount codes are shared by every account: they are reconciled by content/code instead of being
 * deleted and recreated, which keeps order history pointing at the same gift rows.
 *
 * An admin reads every order (to advance their statuses) but a save only updates the status of
 * orders that already exist; it never deletes or reassigns another owner's order.
 *
 * [load] is a suspend function and runs on the IO dispatcher. Saves are serialized on one writer
 * thread, and [flush] waits for them, which keeps tests deterministic.
 */
class RoomPanelStateStore(
    private val database: AppDatabase,
    private val ownerId: Long,
    private val initialProfile: UserProfile,
    private val isAdmin: Boolean = false,
    /**
     * When set, the store also exposes orders from every account that contain a gift owned by this
     * seller. Only those orders are visible; other accounts' personal rows stay owner-scoped.
     */
    private val sellerId: Long? = null,
    private val legacyStore: AppStateStore? = null,
    private val clock: () -> Long = System::currentTimeMillis
) : AppStateStore {

    private val writerDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val writer = CoroutineScope(SupervisorJob() + writerDispatcher)

    override suspend fun load(): AppState? = withContext(Dispatchers.IO) {
        // A reload must observe every write queued before it, so drain the writer first.
        withContext(writerDispatcher) { }
        val stored = database.withTransaction { readState() }
        if (stored != null) return@withContext stored

        // Only the oldest account inherits the pre-Room SharedPreferences snapshot. Newer
        // accounts must never start with somebody else's personal data.
        val legacy = loadLegacySnapshot() ?: return@withContext null
        writeState(legacy)
        legacy
    }

    override fun save(state: AppState) {
        writer.launch {
            runCatching { writeState(state) }
        }
    }

    /** Waits until every queued [save] has finished; intended for tests and shutdown. */
    suspend fun flush() {
        withContext(writerDispatcher) { }
    }

    /** Reads this account's rows plus the shared catalogue; null means there is nothing yet. */
    private suspend fun readState(): AppState? {
        val profile = database.panelProfileDao().getByOwner(ownerId)
        val giftRows = database.giftDao().getAll()
        val giftsById = giftRows.associate { row -> row.id to row.toModel() }
        val currentSellerId = sellerId
        val orderRows = when {
            isAdmin -> database.orderDao().getAll()
            currentSellerId != null -> {
                val mine = database.orderDao().getByOwner(ownerId)
                val forMyProducts = database.orderDao().getBySellerProductOwner(currentSellerId)
                (mine + forMyProducts).distinctBy { it.id }
            }
            else -> database.orderDao().getByOwner(ownerId)
        }
        val persons = database.personDao().getAllByOwner(ownerId)
        val companyEvents = database.companyEventDao().getByOwner(ownerId)
        val invites = database.inviteRegistrationDao().getByOwner(ownerId)
        val discountCodes = database.discountCodeDao().getAll()

        if (profile == null && giftRows.isEmpty() && orderRows.isEmpty() && persons.isEmpty() &&
            companyEvents.isEmpty() && invites.isEmpty() && discountCodes.isEmpty()
        ) {
            return null
        }

        return AppState(
            profile = profile?.toModel() ?: initialProfile,
            birthdays = persons.map { it.toModel() },
            // Archived gifts stay in the table for order history but leave the shop.
            gifts = giftRows.filter { it.active }.mapNotNull { giftsById[it.id] },
            orders = orderRows.mapNotNull { row -> giftsById[row.giftId]?.let { row.toModel(it) } },
            discountCodes = discountCodes.map { it.toModel() },
            companyEvents = companyEvents.map { it.toModel() },
            inviteRegistrations = invites.map { it.toModel() }
        )
    }

    /** Replaces this account's rows and reconciles the shared catalogue in one transaction. */
    private suspend fun writeState(state: AppState) {
        database.withTransaction {
            val orderDao = database.orderDao()
            val personDao = database.personDao()
            val giftDao = database.giftDao()
            val discountDao = database.discountCodeDao()
            val eventDao = database.companyEventDao()
            val inviteDao = database.inviteRegistrationDao()

            database.panelProfileDao().upsert(state.profile.toEntity(ownerId))

            val catalogueKeys = state.gifts.mapTo(HashSet()) { it.contentKey() }
            val orderGiftKeys = state.orders.mapTo(HashSet()) { it.gift.contentKey() }

            val existingGifts = giftDao.getAll()
            val knownGiftRows = HashMap<GiftKey, GiftEntity>()
            existingGifts.forEach { row ->
                val key = row.contentKey()
                if (!knownGiftRows.containsKey(key)) knownGiftRows[key] = row
            }
            val giftRowIds = HashMap<GiftKey, Long>()

            fun canManageGift(rowSellerId: Long?): Boolean = when {
                isAdmin -> true
                sellerId != null -> rowSellerId == sellerId
                else -> false
            }

            suspend fun storeGift(gift: Gift, active: Boolean): Long {
                val key = gift.contentKey()
                giftRowIds[key]?.let { return it }

                val existing = knownGiftRows[key]
                val rowId = if (existing != null) {
                    val sellerIdValue = gift.sellerId?.toLongOrNull()
                    // A stale snapshot must not flip active state for a gift this writer cannot manage.
                    val targetActive =
                        if (canManageGift(existing.sellerId)) active else existing.active
                    if (existing.active != targetActive ||
                        existing.name != gift.name ||
                        existing.description != gift.description ||
                        existing.price != gift.price ||
                        existing.category != gift.category ||
                        existing.sellerName != gift.sellerName ||
                        existing.imageUrl != gift.imageUrl ||
                        existing.sellerId != sellerIdValue
                    ) {
                        giftDao.update(
                            existing.copy(
                                name = gift.name,
                                description = gift.description,
                                price = gift.price,
                                category = gift.category,
                                sellerName = gift.sellerName,
                                imageUrl = gift.imageUrl,
                                sellerId = sellerIdValue,
                                active = targetActive
                            )
                        )
                    }
                    existing.id
                } else {
                    val inserted = gift.toEntity(active = active)
                    val id = giftDao.insert(inserted)
                    knownGiftRows[key] = inserted.copy(id = id)
                    id
                }
                giftRowIds[key] = rowId
                return rowId
            }

            // Catalogue gifts first, then gifts that only exist in an order's history.
            state.gifts.forEach { gift -> storeGift(gift, active = true) }
            state.orders.forEach { order ->
                storeGift(order.gift, active = order.gift.contentKey() in catalogueKeys)
            }

            // A gift removed from the catalogue is archived instead of deleted, so old orders keep
            // a valid foreign key. No order history means the row can safely disappear from the UI.
            // Only deactivate rows this account is allowed to manage; another account's stale
            // snapshot must never archive someone else's (or a shared) product.
            existingGifts.forEach { row ->
                val key = row.contentKey()
                if (row.active && canManageGift(row.sellerId) && key !in catalogueKeys && key !in orderGiftKeys) {
                    giftDao.update(row.copy(active = false))
                }
            }

            val existingCodes = discountDao.getAll()
                .associateBy { it.code.uppercase(Locale.ROOT) }
            state.discountCodes.forEach { code ->
                val key = code.code.uppercase(Locale.ROOT)
                val existing = existingCodes[key]
                if (existing == null) {
                    discountDao.insert(code.toEntity())
                } else {
                    // Keep the row id so orders that reference this code stay valid.
                    discountDao.update(
                        existing.copy(
                            percent = code.percent,
                            expiresAt = code.expiryDate.toString(),
                            createdBy = code.createdBy,
                            active = code.active
                        )
                    )
                }
            }
            val stateCodeKeys = state.discountCodes
                .mapTo(HashSet()) { it.code.uppercase(Locale.ROOT) }
            existingCodes.forEach { (key, row) ->
                if (row.active && key !in stateCodeKeys) {
                    discountDao.update(row.copy(active = false))
                }
            }

            // Personal panel data is owned by exactly one account.
            personDao.deleteByOwner(ownerId)
            state.birthdays.forEach { personDao.insert(it.toEntity(ownerId)) }

            eventDao.deleteByOwner(ownerId)
            state.companyEvents.forEach { eventDao.insert(it.toEntity(ownerId)) }

            val now = clock()
            inviteDao.deleteByOwner(ownerId)
            state.inviteRegistrations.forEach { inviteDao.insert(it.toEntity(ownerId, now)) }

            if (isAdmin) {
                // The admin reads every order to change its status, but a save must never remove
                // or reassign another account's order.
                val existingOrders = orderDao.getAll().associateBy { it.id }
                state.orders.forEach { order ->
                    val rowId = order.id.toLongOrNull() ?: return@forEach
                    val existing = existingOrders[rowId] ?: return@forEach
                    if (existing.status != order.status.name) {
                        orderDao.updateStatus(rowId, order.status.name)
                    }
                }
            } else {
                val existingOrders = if (sellerId != null) {
                    orderDao.getAll().associateBy { it.id }
                } else {
                    emptyMap()
                }
                orderDao.deleteByOwner(ownerId)
                state.orders.forEach { order ->
                    val rowId = order.id.toLongOrNull()
                    val existing = rowId?.let { existingOrders[it] }
                    if (existing != null && existing.ownerId != ownerId) {
                        // Cross-account order visible to a seller: only its status may change.
                        if (existing.status != order.status.name) {
                            orderDao.updateStatus(existing.id, order.status.name)
                        }
                        return@forEach
                    }
                    val giftRowId = giftRowIds[order.gift.contentKey()] ?: return@forEach
                    orderDao.insert(order.toEntity(ownerId, giftRowId))
                }
            }
        }
    }

    /** Imports the SharedPreferences snapshot once, only for the oldest account. */
    private suspend fun loadLegacySnapshot(): AppState? {
        val store = legacyStore ?: return null
        val oldestUserId = database.userDao().firstId() ?: return null
        if (oldestUserId != ownerId) return null
        return store.load()
    }
}

/** Identity used to reuse a shared catalogue row across accounts and order history. */
private data class GiftKey(
    val name: String,
    val description: String,
    val price: Long,
    val category: String,
    val sellerName: String,
    val sellerId: String?
)

private fun Gift.contentKey() = GiftKey(
    name = name.trim(),
    description = description.trim(),
    price = price,
    category = category.trim(),
    sellerName = sellerName.trim(),
    sellerId = sellerId
)

private fun GiftEntity.contentKey() = GiftKey(
    name = name.trim(),
    description = description.trim(),
    price = price,
    category = category.trim(),
    sellerName = sellerName.trim(),
    sellerId = sellerId?.toString()
)
