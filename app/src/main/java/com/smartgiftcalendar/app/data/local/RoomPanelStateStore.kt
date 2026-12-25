package com.smartgiftcalendar.app.data.local

import androidx.room.withTransaction
import com.smartgiftcalendar.app.data.local.entity.Gift as GiftEntity
import com.smartgiftcalendar.app.data.local.entity.Order as OrderEntity
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.UserProfile
import com.smartgiftcalendar.app.data.repository.AppState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
     * Account id used by the shared seller service. When set, the store also exposes orders from
     * other accounts that contain a gift owned by this account; only those orders are visible.
     */
    private val sellerId: Long? = null,
    private val legacyStore: AppStateStore? = null,
    /** Written once when no rows exist yet, so the shared catalogue and codes live in Room. */
    private val seedState: AppState? = null,
    private val clock: () -> Long = System::currentTimeMillis
) : AppStateStore {

    private val writerDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val writer = CoroutineScope(SupervisorJob() + writerDispatcher)
    private val _persistenceState = MutableStateFlow<PersistenceState>(PersistenceState.Idle)
    override val persistenceState: StateFlow<PersistenceState> = _persistenceState.asStateFlow()
    private val saveStateLock = Any()
    private var saveGeneration = 0L

    override suspend fun load(): AppState? = withContext(writerDispatcher) {
        val generationAtStart = synchronized(saveStateLock) {
            _persistenceState.value = PersistenceState.Loading
            saveGeneration
        }
        try {
            val stored = database.withTransaction { readState() }
            if (stored != null) {
                updateLoadState(generationAtStart, PersistenceState.Loaded)
                return@withContext stored
            }

            // Only the oldest account inherits the pre-Room SharedPreferences snapshot. Newer
            // accounts must never start with somebody else's personal data.
            val legacy = loadLegacySnapshot()
            if (legacy != null) {
                try {
                    writeState(legacy, importingLegacy = true)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    updateLoadState(
                        generationAtStart,
                        PersistenceState.Failed(PersistenceOperation.LEGACY_IMPORT, e)
                    )
                    throw e
                }
                // Return the rows as Room now stores them: the numeric row ids make later saves
                // (for example an admin advancing an imported legacy order) update the same rows,
                // and the owner is the oldest account exactly as persisted in orders.owner_id.
                val imported = database.withTransaction { readState() }
                    ?: legacy.copy(
                        orders = legacy.orders.map { order ->
                            order.copy(ownerId = ownerId.toString())
                        }
                    )
                updateLoadState(generationAtStart, PersistenceState.Loaded)
                return@withContext imported
            }

            // Seed the shared catalogue and discount codes once. The reconciler deduplicates rows
            // by content/code, so another account opening the same database never inserts them
            // again.
            val seed = seedState
            if (seed == null) {
                updateLoadState(generationAtStart, PersistenceState.Loaded)
                return@withContext null
            }
            try {
                writeState(seed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                updateLoadState(
                    generationAtStart,
                    PersistenceState.Failed(PersistenceOperation.SEED, e)
                )
                throw e
            }
            updateLoadState(generationAtStart, PersistenceState.Loaded)
            seed
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            synchronized(saveStateLock) {
                if (saveGeneration == generationAtStart &&
                    _persistenceState.value !is PersistenceState.Failed
                ) {
                    _persistenceState.value =
                        PersistenceState.Failed(PersistenceOperation.LOAD, e)
                }
            }
            throw e
        }
    }

    override fun save(state: AppState) {
        val generation = synchronized(saveStateLock) {
            saveGeneration++
            _persistenceState.value = PersistenceState.Saving
            saveGeneration
        }
        writer.launch {
            try {
                writeState(state)
                updateSaveState(generation, PersistenceState.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                updateSaveState(
                    generation,
                    PersistenceState.Failed(PersistenceOperation.SAVE, e)
                )
            }
        }
    }

    /** A load outcome only wins while no newer save has changed the persistence state. */
    private fun updateLoadState(generation: Long, state: PersistenceState) {
        synchronized(saveStateLock) {
            if (saveGeneration == generation) {
                _persistenceState.value = state
            }
        }
    }

    /** A finished save may only report its outcome if it is still the newest save. */
    private fun updateSaveState(generation: Long, state: PersistenceState) {
        synchronized(saveStateLock) {
            if (saveGeneration == generation) {
                _persistenceState.value = state
            }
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

    /**
     * Replaces this account's rows and reconciles the shared catalogue in one transaction.
     *
     * [importingLegacy] is true only for the one-time SharedPreferences import. In that case the
     * admin account may also insert missing legacy orders (owned by the oldest account); normal
     * admin saves still only advance statuses of existing rows and never insert stale snapshot rows.
     */
    private suspend fun writeState(state: AppState, importingLegacy: Boolean = false) {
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
            val catalogueWasEmpty = existingGifts.isEmpty()

            fun canManageGift(rowSellerId: Long?): Boolean = when {
                isAdmin -> true
                sellerId != null -> rowSellerId == sellerId
                else -> false
            }

            suspend fun storeGift(gift: Gift, active: Boolean): Long? {
                val key = gift.contentKey()
                giftRowIds[key]?.let { return it }

                val existing = knownGiftRows[key]
                val rowId = if (existing != null) {
                    if (canManageGift(existing.sellerId)) {
                        val sellerIdValue = gift.sellerId?.toLongOrNull()
                        if (existing.active != active ||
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
                                    active = active
                                )
                            )
                        }
                    }
                    existing.id
                } else {
                    val ownerIdValue = gift.sellerId?.toLongOrNull()
                    val mayCreate = isAdmin ||
                        (sellerId != null && ownerIdValue == sellerId) ||
                        (ownerIdValue == null && catalogueWasEmpty)
                    if (!mayCreate) return null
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
                .toMutableMap()
            val seenCodeKeys = HashSet<String>()
            state.discountCodes.forEach { code ->
                val key = code.code.uppercase(Locale.ROOT)
                if (!seenCodeKeys.add(key)) return@forEach
                val existing = existingCodes[key]
                if (existing == null) {
                    discountDao.insert(code.toEntity())
                } else if (isAdmin) {
                    // The admin maintains shared codes; another account's stale snapshot must not
                    // undo a code change or reactivate an archived code.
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
            if (isAdmin) {
                val stateCodeKeys = state.discountCodes
                    .mapTo(HashSet()) { it.code.uppercase(Locale.ROOT) }
                existingCodes.forEach { (key, row) ->
                    if (row.active && key !in stateCodeKeys) {
                        discountDao.update(row.copy(active = false))
                    }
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
                if (importingLegacy) {
                    // The oldest account in the real app is the seeded admin. Its normal write
                    // branch only updates existing rows, so the one-time legacy import must insert
                    // the legacy orders itself. Match existing rows by business content (the old
                    // snapshot had string ids, while Room owns auto-generated numeric keys) so
                    // re-running the import is idempotent and leaves existing rows untouched.
                    val remainingExisting = orderDao.getByOwner(ownerId)
                        .groupingBy { it.importKey() }
                        .eachCount()
                        .toMutableMap()
                    state.orders.forEach { order ->
                        val rowId = order.id.toLongOrNull()
                        val existing = rowId?.let { existingOrders[it] }
                        if (existing != null && existing.ownerId == ownerId) {
                            val key = existing.importKey()
                            remainingExisting[key] =
                                ((remainingExisting[key] ?: 0) - 1).coerceAtLeast(0)
                            return@forEach
                        }
                        val giftRowId = giftRowIds[order.gift.contentKey()] ?: return@forEach
                        val candidate = order.toEntity(ownerId, giftRowId)
                        val key = candidate.importKey()
                        val remaining = remainingExisting[key] ?: 0
                        if (remaining > 0) {
                            remainingExisting[key] = remaining - 1
                        } else {
                            orderDao.insert(candidate)
                        }
                    }
                } else {
                    state.orders.forEach { order ->
                        val rowId = order.id.toLongOrNull() ?: return@forEach
                        val existing = existingOrders[rowId] ?: return@forEach
                        if (existing.status != order.status.name) {
                            orderDao.updateStatus(rowId, order.status.name)
                        }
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

/** Business identity of an imported order; Room's numeric id is not stable across the old JSON. */
private data class OrderImportKey(
    val ownerId: Long,
    val giftId: Long,
    val finalPrice: Long,
    val createdAt: Long,
    val customerName: String,
    val recipientName: String,
    val discountPercent: Int
)

private fun OrderEntity.importKey() = OrderImportKey(
    ownerId = ownerId,
    giftId = giftId,
    finalPrice = finalPrice,
    createdAt = createdAt,
    customerName = customerName,
    recipientName = recipientName,
    discountPercent = discountPercent
)
