package com.smartgiftcalendar.app.data.repository

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.smartgiftcalendar.app.domain.models.BirthdayEvent
import com.smartgiftcalendar.app.domain.models.BirthdayRelation
import com.smartgiftcalendar.app.domain.models.CompanyEvent
import com.smartgiftcalendar.app.domain.models.CompanyEventType
import com.smartgiftcalendar.app.domain.models.DiscountCode
import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.domain.models.Order
import com.smartgiftcalendar.app.domain.models.OrderStatus
import com.smartgiftcalendar.app.domain.models.UserProfile
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object FakeRepository {
    val currentUser = mutableStateOf(
        UserProfile(name = "Alex", inviteCode = "ALEX2026", joinedWithInviteCode = null)
    )

    val birthdays = mutableStateListOf(
        BirthdayEvent(name = "Alex", relation = BirthdayRelation.SELF, date = LocalDate.now().plusDays(3), note = "My birthday"),
        BirthdayEvent(name = "Mom", relation = BirthdayRelation.FAMILY, date = LocalDate.now().plusDays(10), note = "Loves flowers"),
        BirthdayEvent(name = "Sam", relation = BirthdayRelation.FRIEND, date = LocalDate.now().plusDays(1), note = "Coffee fan"),
        BirthdayEvent(name = "Lina", relation = BirthdayRelation.FRIEND, date = LocalDate.now().plusDays(25), note = "Likes books")
    )

    val gifts = mutableStateListOf(
        Gift(title = "Flower Bouquet", description = "Fresh seasonal flowers", price = 35.0),
        Gift(title = "Chocolate Box", description = "Premium assorted chocolates", price = 24.0),
        Gift(title = "Smart Watch", description = "Fitness and notifications", price = 120.0),
        Gift(title = "Book Gift Set", description = "Bestseller bundle", price = 45.0)
    )

    val orders = mutableStateListOf(
        Order(
            customerName = "Alex",
            giftId = gifts[0].id,
            recipientId = "Mom",
            totalPrice = gifts[0].price
        )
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

    fun addBirthday(name: String, relation: BirthdayRelation, date: LocalDate, note: String) {
        birthdays.add(BirthdayEvent(name = name, relation = relation, date = date, note = note))
    }

    fun upcomingBirthdays(): List<BirthdayEvent> {
        return birthdays.sortedBy { daysUntil(it.date) }
    }

    fun daysUntil(date: LocalDate): Long {
        val today = LocalDate.now()
        val next = date.withYear(today.year).let { if (it.isBefore(today)) it.plusYears(1) else it }
        return ChronoUnit.DAYS.between(today, next)
    }

    fun nextOccurrence(date: LocalDate): LocalDate {
        val today = LocalDate.now()
        val next = date.withYear(today.year)
        return if (next.isBefore(today)) next.plusYears(1) else next
    }

    // Returns birthday entries that need a reminder today (0 or 3 days left).
    fun remindersForToday(): List<Pair<BirthdayEvent, Long>> {
        return birthdays.mapNotNull { entry ->
            when (val days = daysUntil(entry.date)) {
                0L, 3L -> entry to days
                else -> null
            }
        }
    }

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

    fun giftById(id: String): Gift? = gifts.firstOrNull { it.id == id }

    fun placeOrder(customerName: String, gift: Gift, recipientName: String, discountCode: String?): Order {
        val discount = discountCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
            ?.let { code -> discountCodes.firstOrNull { it.code.uppercase() == code && it.active } }
        val totalPrice = gift.price - gift.price * (discount?.percent ?: 0) / 100.0
        val order = Order(
            customerName = customerName,
            giftId = gift.id,
            recipientId = recipientName,
            totalPrice = totalPrice
        )
        orders.add(0, order)
        return order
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

    // Change order status from the admin panel.
    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        val index = orders.indexOfFirst { it.id == orderId }
        if (index >= 0) {
            orders[index] = orders[index].copy(status = status)
        }
    }

    fun addCompanyEvent(employeeName: String, type: CompanyEventType, date: LocalDate, companyName: String) {
        companyEvents.add(CompanyEvent(employeeName = employeeName, type = type, date = date, companyName = companyName))
    }

    fun placeCompanyOrder(companyName: String, gift: Gift, recipientName: String): Order {
        val order = Order(
            customerName = companyName,
            giftId = gift.id,
            recipientId = recipientName,
            totalPrice = gift.price
        )
        orders.add(0, order)
        return order
    }
}
