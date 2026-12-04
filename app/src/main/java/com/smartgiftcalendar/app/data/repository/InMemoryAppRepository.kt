package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.model.BirthdayEntry
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.CompanyEvent
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.InviteRegistration
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.local.AppStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : AppRepository {

    private val mutableState = MutableStateFlow(initialState)
    private val restored = MutableStateFlow(store == null)
    private val commitLock = Any()
    private var commits = 0

    override val state: StateFlow<AppState> = mutableState.asStateFlow()

    override val isRestored: StateFlow<Boolean> = restored.asStateFlow()

    init {
        store?.let { store ->
            scope.launch {
                val saved = runCatching { store.load() }.getOrNull()
                synchronized(commitLock) {
                    // A change made while loading wins; it is newer than the stored state.
                    if (saved != null && commits == 0) mutableState.value = saved
                }
                restored.value = true
            }
        }
    }

    /**
     * Reloads the saved panels after another account has changed shared data.
     *
     * The cached snapshot is kept when a local edit happened while the reload was running, so a
     * refresh never overwrites a change the user just made. Callers that must act on the reloaded
     * data can wait for [isRestored] again.
     */
    fun refresh() {
        val stateStore = store ?: return
        val commitsAtStart = synchronized(commitLock) { commits }
        restored.value = false
        scope.launch {
            val saved = runCatching { stateStore.load() }.getOrNull()
            synchronized(commitLock) {
                if (saved != null && commits == commitsAtStart) mutableState.value = saved
            }
            restored.value = true
        }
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
            createdAt = currentDate()
        )
        commit { it.copy(orders = listOf(order) + it.orders) }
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
            createdAt = currentDate()
        )
        commit { it.copy(orders = listOf(order) + it.orders) }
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

        commit { state ->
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
        return true
    }

    override fun addGift(
        name: String,
        description: String,
        price: Long,
        category: String,
        sellerName: String
    ) {
        val gift = Gift(
            name = name.trim(),
            description = description.trim(),
            price = price,
            category = category.trim(),
            sellerName = sellerName.trim().ifBlank { DEFAULT_SELLER_NAME }
        )
        commit { it.copy(gifts = it.gifts + gift) }
    }

    override fun updateGift(
        id: String,
        name: String,
        description: String,
        price: Long,
        category: String,
        sellerName: String
    ) {
        commit { state ->
            state.copy(
                gifts = state.gifts.map { gift ->
                    if (gift.id == id) {
                        gift.copy(
                            name = name.trim(),
                            description = description.trim(),
                            price = price,
                            category = category.trim(),
                            sellerName = sellerName.trim().ifBlank { DEFAULT_SELLER_NAME }
                        )
                    } else {
                        gift
                    }
                }
            )
        }
    }

    override fun deleteGift(id: String) {
        commit { state ->
            state.copy(gifts = state.gifts.filterNot { it.id == id })
        }
    }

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
        commit { it.copy(discountCodes = it.discountCodes + discount) }
        return true
    }

    override fun resetDemoData() {
        commit { resetState ?: DemoData.initialState(currentDate()) }
    }

    /** Publishes the new snapshot and writes it through, so the next launch restores it. */
    private fun commit(transform: (AppState) -> AppState) {
        synchronized(commitLock) {
            commits++
            mutableState.update(transform)
            store?.save(mutableState.value)
        }
    }

    override fun updateOrderStatus(orderId: String, status: OrderStatus) {
        commit { state ->
            state.copy(
                orders = state.orders.map { order ->
                    if (order.id == orderId) order.copy(status = status) else order
                }
            )
        }
    }
}
