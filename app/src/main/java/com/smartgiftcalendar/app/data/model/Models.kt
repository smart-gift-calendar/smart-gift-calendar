package com.smartgiftcalendar.app.data.model

import com.smartgiftcalendar.app.R
import java.time.LocalDate
import java.util.UUID

/** How a person is connected to the calendar owner. */
enum class BirthdayRelation(val labelRes: Int) {
    SELF(R.string.relation_self),
    FAMILY(R.string.relation_family),
    FRIEND(R.string.relation_friend)
}

/** The kinds of employee occasions an organization can record. */
enum class CompanyEventType(val labelRes: Int) {
    BIRTHDAY(R.string.event_birthday),
    ANNIVERSARY(R.string.event_anniversary),
    OTHER(R.string.event_other)
}

data class BirthdayEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val relation: BirthdayRelation,
    val date: LocalDate,
    val note: String = ""
)

data class Gift(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val price: Long,
    val category: String = ""
)

/** Order lifecycle from placement to delivery. */
enum class OrderStatus(val labelRes: Int) {
    PENDING(R.string.status_pending),
    PROCESSING(R.string.status_processing),
    SHIPPED(R.string.status_shipped),
    DELIVERED(R.string.status_delivered)
}

data class Order(
    val id: String = UUID.randomUUID().toString(),
    val customerName: String,
    val gift: Gift,
    val recipientName: String,
    val discountPercent: Int = 0,
    val createdAt: LocalDate = LocalDate.now(),
    val status: OrderStatus = OrderStatus.PENDING
) {
    val subtotal: Long get() = gift.price
    val discountAmount: Long get() = subtotal * discountPercent / 100
    val total: Long get() = subtotal - discountAmount
}

data class DiscountCode(
    val code: String,
    val percent: Int,
    val createdBy: String = "مدیر",
    val active: Boolean = true,
    val expiryDate: LocalDate = LocalDate.now().plusMonths(3)
) {
    /** A code only applies while it is active and has not expired. */
    fun isUsable(today: LocalDate = LocalDate.now()): Boolean =
        active && !expiryDate.isBefore(today)
}

data class CompanyEvent(
    val id: String = UUID.randomUUID().toString(),
    val employeeName: String,
    val type: CompanyEventType,
    val date: LocalDate,
    val companyName: String
)

/** A friend who registered through the owner's personal invite code. */
data class InviteRegistration(val name: String, val code: String)

data class UserProfile(
    val name: String,
    val inviteCode: String,
    val hasInviteDiscount: Boolean = false
)
