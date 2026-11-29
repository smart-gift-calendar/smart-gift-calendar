package com.smartgiftcalendar.app.data.repository

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.smartgiftcalendar.app.domain.models.CompanyEvent
import com.smartgiftcalendar.app.domain.models.CompanyEventType
import com.smartgiftcalendar.app.domain.models.DiscountCode
import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.domain.models.Order
import com.smartgiftcalendar.app.domain.models.UserProfile
import java.time.LocalDate

/**
 * In-memory demo fixtures for the parts that have no Room backing yet: the signed-in demo user, the
 * admin gift form, discount codes and company events. Birthdays and orders are stored in Room and
 * served by their repositories instead.
 */
object FakeRepository {
    val currentUser = mutableStateOf(
        UserProfile(name = "Alex", inviteCode = "ALEX2026", joinedWithInviteCode = null)
    )

    val gifts = mutableStateListOf(
        Gift(title = "Flower Bouquet", description = "Fresh seasonal flowers", price = 35.0),
        Gift(title = "Chocolate Box", description = "Premium assorted chocolates", price = 24.0),
        Gift(title = "Smart Watch", description = "Fitness and notifications", price = 120.0),
        Gift(title = "Book Gift Set", description = "Bestseller bundle", price = 45.0)
    )

    val discountCodes = mutableStateListOf(
        DiscountCode(code = "FRIEND10", percent = 10, createdBy = "System"),
        DiscountCode(code = "WELCOME5", percent = 5, createdBy = "Admin")
    )

    val companyEvents = mutableStateListOf(
        CompanyEvent(employeeName = "Nora Smith", type = CompanyEventType.BIRTHDAY, date = LocalDate.now().plusDays(7), companyName = "Acme Inc"),
        CompanyEvent(employeeName = "James Lee", type = CompanyEventType.ANNIVERSARY, date = LocalDate.now().plusDays(14), companyName = "Acme Inc")
    )

    val inviteRegistrations = mutableStateListOf<Pair<String, String>>() // name, invite code

    /** True when [inviteCode] belongs to the demo user and can register a friend. */
    fun isValidInviteCode(inviteCode: String): Boolean {
        val normalized = normalizeInviteCode(inviteCode)
        return normalized.isNotBlank() && normalized == currentUser.value.inviteCode.uppercase()
    }

    /**
     * Records a registration made with a valid code and activates the referrer's discount. The
     * friend's birthday is stored by the caller through the real repository, since it belongs in
     * the Room calendar cache.
     */
    fun recordInviteRegistration(friendName: String, inviteCode: String) {
        inviteRegistrations.add(friendName to normalizeInviteCode(inviteCode))
        currentUser.value = currentUser.value.copy(hasInviteDiscount = true)
        if (discountCodes.none { it.code == "FRIEND10" }) {
            discountCodes.add(DiscountCode(code = "FRIEND10", percent = 10, createdBy = "Invite"))
        }
    }

    private fun normalizeInviteCode(inviteCode: String): String = inviteCode.trim().uppercase()

    fun availableDiscountForUser(): DiscountCode? {
        return if (currentUser.value.hasInviteDiscount) discountCodes.firstOrNull { it.code == "FRIEND10" && it.active } else null
    }

    fun addGift(title: String, description: String, price: Double) {
        gifts.add(Gift(title = title, description = description, price = price))
    }

    // Update an existing gift by id.
    fun updateGift(id: String, title: String, description: String, price: Double) {
        val index = gifts.indexOfFirst { it.id == id }
        if (index >= 0) {
            gifts[index] = gifts[index].copy(title = title, description = description, price = price)
        }
    }

    // Delete a gift from the fake list.
    fun deleteGift(id: String) {
        gifts.removeAll { it.id == id }
    }

    fun addDiscountCode(code: String, percent: Int, expiryDate: LocalDate) {
        val normalized = code.trim().uppercase()
        if (normalized.isNotEmpty() && discountCodes.none { it.code == normalized }) {
            discountCodes.add(
                DiscountCode(code = normalized, percent = percent, createdBy = "Admin", expiryDate = expiryDate)
            )
        }
    }

    fun addCompanyEvent(employeeName: String, type: CompanyEventType, date: LocalDate, companyName: String) {
        companyEvents.add(CompanyEvent(employeeName = employeeName, type = type, date = date, companyName = companyName))
    }

    /** Builds the demo company order; the order history itself is served from Room. */
    fun placeCompanyOrder(companyName: String, gift: Gift, recipientName: String): Order = Order(
        customerName = companyName,
        giftId = gift.id,
        recipientId = recipientName,
        totalPrice = gift.price
    )
}
