package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.model.BirthdayEntry
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.CompanyEvent
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.InviteRegistration
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.model.UserProfile
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/**
 * The whole in-memory demo state in one immutable snapshot.
 *
 * Screens never read mutable global lists: they receive a slice of this snapshot from a
 * ViewModel, and every change goes back through [AppRepository], so updates stay predictable.
 */
data class AppState(
    val profile: UserProfile,
    val birthdays: List<BirthdayEntry> = emptyList(),
    val gifts: List<Gift> = emptyList(),
    val orders: List<Order> = emptyList(),
    val discountCodes: List<DiscountCode> = emptyList(),
    val companyEvents: List<CompanyEvent> = emptyList(),
    val inviteRegistrations: List<InviteRegistration> = emptyList()
)

/** Who asks the repository to change the catalogue. */
data class GiftActor(
    val userId: String?,
    val role: UserRole,
    val name: String
)

/** Why a catalogue change was refused. The message is stable, so tests and UI can match it. */
enum class GiftAccessError {
    /** The caller's role may not add gifts. */
    NOT_A_SELLER,
    /** A seller tried to change a gift owned by another seller. */
    NOT_THE_OWNER,
    /** The gift no longer exists. */
    NOT_FOUND,
    /** The submitted product form is incomplete. */
    INVALID
}

/** Result of a catalogue change, with the updated row on success. */
sealed interface GiftActionResult {
    data class Success(val gift: Gift) : GiftActionResult
    data class Failure(val error: GiftAccessError) : GiftActionResult
}

/**
 * The calendar, shop, admin and organization use cases in one contract.
 *
 * The interface keeps ViewModels independent of how the data is stored. The current build is a
 * local demo store; a server or Room-backed implementation can replace it without touching UI.
 */
interface AppRepository {

    val state: StateFlow<AppState>

    /**
     * False until the saved panels have been loaded, then true.
     *
     * The UI can render the demo state immediately; callers that must act on stored data (such as
     * reminders on start-up) wait for this instead of blocking the main thread.
     */
    val isRestored: StateFlow<Boolean>

    fun addBirthday(name: String, relation: BirthdayRelation, date: LocalDate, note: String)

    fun deleteBirthday(id: String)

    fun addCompanyEvent(employeeName: String, type: com.smartgiftcalendar.app.data.model.CompanyEventType, date: LocalDate, companyName: String)

    /** Returns the placed order, or null when the gift no longer exists. */
    fun placeOrder(customerName: String, giftId: String, recipientName: String, discountCode: String): Order?

    fun placeCompanyOrder(companyName: String, giftId: String, recipientName: String): Order?

    /** Registers a guest through the owner's invite code; false when the code is wrong. */
    fun registerThroughInvite(name: String, inviteCode: String, birthday: LocalDate): Boolean

    /**
     * Adds a catalogue item. Only a seller or an admin may add one; a seller owns the new row and
     * an admin adds it to the built-in shop catalogue.
     */
    fun addGift(
        actor: GiftActor,
        name: String,
        description: String,
        price: Long,
        category: String = "",
        imageUrl: String = ""
    ): GiftActionResult

    /** Edits a gift; a seller may edit only their own row, an admin may edit any row. */
    fun updateGift(
        actor: GiftActor,
        id: String,
        name: String,
        description: String,
        price: Long,
        category: String = "",
        imageUrl: String = ""
    ): GiftActionResult

    /** Hides a gift from the shop; a seller may deactivate only their own row. */
    fun deactivateGift(actor: GiftActor, id: String): GiftActionResult

    /** Returns false for an invalid or duplicate code. */
    fun addDiscountCode(code: String, percent: Int, expiryDate: LocalDate): Boolean

    /** Moves an order along; a seller may touch only orders that contain their own gift. */
    fun updateOrderStatus(actor: GiftActor, orderId: String, status: OrderStatus): Boolean

    /** Restores the seeded demo snapshot and overwrites the saved one. */
    fun resetDemoData()
}
