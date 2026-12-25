package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.model.BirthdayEntry
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.CompanyEvent
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.InviteRegistration
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.local.AppStateStore
import com.smartgiftcalendar.app.data.local.PersistenceOperation
import com.smartgiftcalendar.app.data.local.PersistenceState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Single source of truth for the demo build. Every mutation replaces the whole snapshot through
 * [MutableStateFlow.update], so observers always see a consistent list of gifts, orders and codes.
 */
class InMemoryAppRepository(
    private val initialState: AppState = DemoData.initialState(),
    // Restored by "reset demo data". Account repositories pass their own starting state so a
    // reset never copies another account's personal data into the signed-in one.
    private val resetState: AppState? = null,
    // Injected so tests and reminders can reason about a fixed day instead of the wall clock.
    private val currentDate: () -> LocalDate = { LocalDate.now() },
    // Null keeps the repository purely in memory for tests and screenshot fixtures.
    private val store: AppStateStore? = null,
    // Restoration runs here, so a slow database open never blocks the main thread.
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    // Stable account id written into orders placed by this repository.
    private val accountId: String? = null
) : AppRepository {

    private val mutableState = MutableStateFlow(initialState)
    private val restored = MutableStateFlow(store == null)
    private val mutablePersistenceState =
        MutableStateFlow<PersistenceState>(PersistenceState.Idle)
    private val commitLock = Any()
    private var commits = 0
    // No mutation may touch the initial snapshot (or save it) until the first Room load succeeds.
    private var initialLoadCompleted = store == null

    override val state: StateFlow<AppState> = mutableState.asStateFlow()

    override val isRestored: StateFlow<Boolean> = restored.asStateFlow()

    override val persistenceState: StateFlow<PersistenceState> =
        mutablePersistenceState.asStateFlow()

    init {
        store?.let { stateStore ->
            scope.launch {
                stateStore.persistenceState.collect { state ->
                    if (state != PersistenceState.Idle) {
                        synchronized(commitLock) {
                            mutablePersistenceState.value = state
                        }
                    }
                }
            }
            scope.launch { restoreFromStore() }
        }
    }

    /** Loads this account's saved snapshot; failures stay visible and leave [isRestored] true. */
    private suspend fun restoreFromStore() {
        val stateStore = store ?: return
        val saved = try {
            stateStore.load()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            synchronized(commitLock) {
                publishLoadFailureLocked(e)
                restored.value = true
            }
            return
        }
        synchronized(commitLock) {
            // A change made while loading wins; it is newer than the stored state.
            if (saved != null && commits == 0) mutableState.value = saved
            if (commits == 0 && mutablePersistenceState.value !is PersistenceState.Failed) {
                mutablePersistenceState.value = PersistenceState.Loaded
            }
            initialLoadCompleted = true
            restored.value = true
        }
    }

    /**
     * Reloads the saved panels after another account has changed shared data.
     *
     * The cached snapshot is kept when a local edit happened while the reload was running, or
     * when the latest local save is still pending/failed, so a refresh never overwrites unsaved
     * work with older Room rows. Callers that must act on the reloaded data can wait for
     * [isRestored] again.
     */
    fun refresh() {
        val stateStore = store ?: return
        synchronized(commitLock) {
            // Never discard an unsaved snapshot or hide its save failure behind a reload.
            if (hasPendingLocalWrite()) return
        }
        val commitsAtStart = synchronized(commitLock) { commits }
        restored.value = false
        scope.launch {
            val saved = try {
                stateStore.load()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                synchronized(commitLock) {
                    if (commits == commitsAtStart) {
                        publishLoadFailureLocked(e)
                    }
                    restored.value = true
                }
                return@launch
            }
            synchronized(commitLock) {
                if (commits == commitsAtStart && saved != null) mutableState.value = saved
                if (commits == commitsAtStart &&
                    mutablePersistenceState.value !is PersistenceState.Failed
                ) {
                    mutablePersistenceState.value = PersistenceState.Loaded
                }
                restored.value = true
            }
        }
    }

    /**
     * Retries the latest failed persistence step.
     *
     * A failed save (or local edits that would be overwritten by reloading) always saves the
     * current in-memory snapshot; old Room rows are never reloaded over newer local state.
     */
    override fun retryPersistence() {
        val stateStore = store ?: return
        val failure = currentPersistenceState() as? PersistenceState.Failed ?: return
        when (failure.operation) {
            PersistenceOperation.SAVE -> saveLatestSnapshot(stateStore)
            PersistenceOperation.LOAD,
            PersistenceOperation.LEGACY_IMPORT,
            PersistenceOperation.SEED -> {
                val hasLocalEdits = synchronized(commitLock) { commits > 0 }
                if (hasLocalEdits) {
                    saveLatestSnapshot(stateStore)
                } else {
                    mutablePersistenceState.value = PersistenceState.Loading
                    restored.value = false
                    scope.launch { restoreFromStore() }
                }
            }
        }
    }

    private fun saveLatestSnapshot(stateStore: AppStateStore) {
        val snapshot = synchronized(commitLock) { mutableState.value }
        mutablePersistenceState.value = PersistenceState.Saving
        try {
            stateStore.save(snapshot)
            // Simple test fakes have no status flow and report success synchronously.
            if (stateStore.persistenceState.value == PersistenceState.Idle) {
                mutablePersistenceState.value = PersistenceState.Saved
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            mutablePersistenceState.value =
                PersistenceState.Failed(PersistenceOperation.SAVE, e)
        }
    }

    /**
     * Mirrors a failed load immediately while holding [commitLock], so the fallback snapshot is
     * never presented as loaded while the store's status collector is still catching up.
     */
    private fun publishLoadFailureLocked(cause: Throwable) {
        val current = currentPersistenceState()
        if (current !is PersistenceState.Failed) {
            mutablePersistenceState.value =
                PersistenceState.Failed(PersistenceOperation.LOAD, cause)
        } else if (mutablePersistenceState.value !is PersistenceState.Failed) {
            mutablePersistenceState.value = current
        }
    }

    /** Prefers the store's status because it updates on the writer thread before [Saved]. */
    private fun currentPersistenceState(): PersistenceState {
        val localState = mutablePersistenceState.value
        val storeState = store?.persistenceState?.value
        if (storeState == null || storeState == PersistenceState.Idle) return localState
        // A synchronous save failure is recorded locally even if the store kept an older status.
        if (localState is PersistenceState.Failed &&
            localState.operation == PersistenceOperation.SAVE &&
            storeState !is PersistenceState.Failed
        ) {
            return localState
        }
        return storeState
    }

    /** True while the newest local save is queued or failed, so a reload must not replace it. */
    private fun hasPendingLocalWrite(): Boolean {
        val state = currentPersistenceState()
        return state == PersistenceState.Saving ||
            (state is PersistenceState.Failed &&
                state.operation == PersistenceOperation.SAVE)
    }

    override fun addBirthday(
        name: String,
        relation: BirthdayRelation,
        date: LocalDate,
        note: String
    ) {
        val entry = BirthdayEntry(
            name = name.trim(),
            relation = relation,
            date = date,
            note = note.trim()
        )
        commit { it.copy(birthdays = it.birthdays + entry) }
    }

    override fun deleteBirthday(id: String) {
        commit { state -> state.copy(birthdays = state.birthdays.filterNot { it.id == id }) }
    }

    override fun addCompanyEvent(
        employeeName: String,
        type: CompanyEventType,
        date: LocalDate,
        companyName: String
    ) {
        val event = CompanyEvent(
            employeeName = employeeName.trim(),
            type = type,
            date = date,
            companyName = companyName.trim()
        )
        commit { it.copy(companyEvents = it.companyEvents + event) }
    }

    override fun placeOrder(
        customerName: String,
        giftId: String,
        recipientName: String,
        discountCode: String
    ): Order? {
        val current = mutableState.value
        val gift = current.gifts.firstOrNull { it.id == giftId } ?: return null
        val discount = current.discountCodes.firstOrNull { code ->
            code.isUsable(currentDate()) &&
                code.code.equals(discountCode.trim(), ignoreCase = true)
        }
        val order = Order(
            customerName = customerName.trim(),
            gift = gift,
            recipientName = recipientName.trim(),
            discountPercent = discount?.percent ?: 0,
            createdAt = currentDate(),
            ownerId = accountId
        )
        if (!commit { it.copy(orders = listOf(order) + it.orders) }) return null
        return order
    }

    override fun placeCompanyOrder(
        companyName: String,
        giftId: String,
        recipientName: String
    ): Order? {
        val current = mutableState.value
        val gift = current.gifts.firstOrNull { it.id == giftId } ?: return null
        val order = Order(
            customerName = companyName.trim(),
            gift = gift,
            recipientName = recipientName.trim(),
            createdAt = currentDate(),
            ownerId = accountId
        )
        if (!commit { it.copy(orders = listOf(order) + it.orders) }) return null
        return order
    }

    override fun registerThroughInvite(
        name: String,
        inviteCode: String,
        birthday: LocalDate
    ): Boolean {
        val current = mutableState.value
        val normalized = inviteCode.trim().uppercase()
        if (normalized.isEmpty() || normalized != current.profile.inviteCode.uppercase()) {
            return false
        }

        val trimmedName = name.trim()

        // A second tap on the invite form must not create a duplicate friend or birthday. The
        // discount is still granted, so an already-registered friend can keep using their code.
        val alreadyRegistered = current.inviteRegistrations.any { registration ->
            registration.name.equals(trimmedName, ignoreCase = true) &&
                registration.code.equals(normalized, ignoreCase = true)
        }
        val alreadyInCalendar = current.birthdays.any { birthdayEntry ->
            birthdayEntry.name.equals(trimmedName, ignoreCase = true) &&
                birthdayEntry.date == birthday &&
                birthdayEntry.relation == BirthdayRelation.FRIEND
        }

        return commit { state ->
            state.copy(
                birthdays = if (alreadyRegistered || alreadyInCalendar) {
                    state.birthdays
                } else {
                    state.birthdays + BirthdayEntry(
                        name = trimmedName,
                        relation = BirthdayRelation.FRIEND,
                        date = birthday
                    )
                },
                inviteRegistrations = if (alreadyRegistered) {
                    state.inviteRegistrations
                } else {
                    state.inviteRegistrations + InviteRegistration(trimmedName, normalized)
                },
                profile = state.profile.copy(hasInviteDiscount = true)
            )
        }
    }

    override fun addGift(
        actor: GiftActor,
        name: String,
        description: String,
        price: Long,
        category: String,
        imageUrl: String
    ): GiftActionResult {
        if (!actor.sellerService && actor.role != UserRole.ADMIN) {
            return GiftActionResult.Failure(GiftAccessError.NOT_A_SELLER)
        }
        val sellerId = if (actor.sellerService) {
            actor.userId?.takeIf { it.isNotBlank() }
                ?: return GiftActionResult.Failure(GiftAccessError.NOT_A_SELLER)
        } else {
            null
        }
        val gift = Gift(
            name = name.trim(),
            description = description.trim(),
            price = price,
            category = category.trim(),
            sellerName = if (actor.sellerService) actor.name.trim() else DEFAULT_SELLER_NAME,
            imageUrl = imageUrl.trim(),
            sellerId = sellerId
        )
        if (!commit { it.copy(gifts = it.gifts + gift) }) {
            return GiftActionResult.Failure(GiftAccessError.NOT_FOUND)
        }
        return GiftActionResult.Success(gift)
    }

    override fun updateGift(
        actor: GiftActor,
        id: String,
        name: String,
        description: String,
        price: Long,
        category: String,
        imageUrl: String
    ): GiftActionResult {
        val existing = mutableState.value.gifts.firstOrNull { it.id == id }
            ?: return GiftActionResult.Failure(GiftAccessError.NOT_FOUND)
        if (!canManageGift(actor, existing)) {
            return GiftActionResult.Failure(GiftAccessError.NOT_THE_OWNER)
        }
        val updated = existing.copy(
            name = name.trim(),
            description = description.trim(),
            price = price,
            category = category.trim(),
            imageUrl = imageUrl.trim()
        )
        if (!commit { state ->
                state.copy(gifts = state.gifts.map { gift -> if (gift.id == id) updated else gift })
            }
        ) {
            return GiftActionResult.Failure(GiftAccessError.NOT_FOUND)
        }
        return GiftActionResult.Success(updated)
    }

    override fun deactivateGift(actor: GiftActor, id: String): GiftActionResult {
        val existing = mutableState.value.gifts.firstOrNull { it.id == id }
            ?: return GiftActionResult.Failure(GiftAccessError.NOT_FOUND)
        if (!canManageGift(actor, existing)) {
            return GiftActionResult.Failure(GiftAccessError.NOT_THE_OWNER)
        }
        if (!commit { state -> state.copy(gifts = state.gifts.filterNot { it.id == id }) }) {
            return GiftActionResult.Failure(GiftAccessError.NOT_FOUND)
        }
        return GiftActionResult.Success(existing)
    }

    /** Admin catalogue calls may manage any row; seller-service calls manage only their own rows. */
    private fun canManageGift(actor: GiftActor, gift: Gift): Boolean =
        if (actor.sellerService) gift.isOwnedBy(actor) else actor.role == UserRole.ADMIN

    private fun Gift.isOwnedBy(actor: GiftActor): Boolean =
        actor.sellerService && actor.userId != null && sellerId == actor.userId

    override fun addDiscountCode(code: String, percent: Int, expiryDate: LocalDate): Boolean {
        val normalized = code.trim().uppercase()
        if (normalized.isEmpty() || percent !in 1..100) return false
        if (mutableState.value.discountCodes.any { it.code.equals(normalized, ignoreCase = true) }) {
            return false
        }

        val discount = DiscountCode(
            code = normalized,
            percent = percent,
            createdBy = "مدیر",
            expiryDate = expiryDate
        )
        return commit { it.copy(discountCodes = it.discountCodes + discount) }
    }

    override fun resetDemoData() {
        commit { resetState ?: DemoData.initialState(currentDate()) }
    }

    /**
     * Publishes the new snapshot and writes it through, so the next launch restores it.
     *
     * Returns false without touching memory or the store until the first load has succeeded. This
     * is the repository-level guard behind the loading screen: the fallback snapshot can never be
     * saved over the real saved rows even if a caller bypasses the UI.
     */
    private fun commit(transform: (AppState) -> AppState): Boolean {
        synchronized(commitLock) {
            if (!initialLoadCompleted) return false
            commits++
            mutableState.update(transform)
            val stateStore = store ?: return true
            try {
                stateStore.save(mutableState.value)
                // Simple test fakes have no status flow and report success synchronously.
                if (stateStore.persistenceState.value == PersistenceState.Idle) {
                    mutablePersistenceState.value = PersistenceState.Saved
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                mutablePersistenceState.value =
                    PersistenceState.Failed(PersistenceOperation.SAVE, e)
            }
            return true
        }
    }

    override fun updateOrderStatus(actor: GiftActor, orderId: String, status: OrderStatus): Boolean {
        val order = mutableState.value.orders.firstOrNull { it.id == orderId } ?: return false
        if (!canManageGift(actor, order.gift)) return false
        return commit { state ->
            state.copy(
                orders = state.orders.map { row ->
                    if (row.id == orderId) row.copy(status = status) else row
                }
            )
        }
    }
}
