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

/** Default author of catalogue rows seeded by the app rather than by a real seller. */
const val DEFAULT_SELLER_NAME = "فروشگاه هوشمند"

/** Display name of the seeded seller account and of the demo rows it owns. */
const val DEMO_SELLER_NAME = "فروشنده نمایشی"
const val DEMO_SELLER_EMAIL = "seller@smartgift.app"
const val DEMO_SELLER_PASSWORD = "1234"
const val ROLE_SELLER = "seller"

/**
 * SQL-quoted [DEFAULT_SELLER_NAME], shared by the Room entity annotation and the 3 → 4 migration.
 *
 * Room compares the migrated column default with the entity annotation, so both sides must use the
 * exact same literal (quotes included) or schema validation fails after an upgrade.
 */
const val DEFAULT_SELLER_NAME_SQL = "'$DEFAULT_SELLER_NAME'"

/**
 * Persian-facing gift categories. The stored key stays a plain ASCII string so old Room rows and
 * the legacy JSON snapshot keep working; [fromKey] maps an unknown key to [OTHER].
 */
enum class GiftCategory(val key: String, val labelRes: Int) {
    FLOWERS("flowers", R.string.category_flowers),
    SWEETS("sweets", R.string.category_sweets),
    ELECTRONICS("electronics", R.string.category_electronics),
    BOOKS("books", R.string.category_books),
    BEAUTY("beauty", R.string.category_beauty),
    VOUCHER("voucher", R.string.category_voucher),
    OTHER("other", R.string.category_other);

    companion object {
        fun fromKey(key: String): GiftCategory =
            entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) } ?: OTHER
    }
}

/** Persian label resource for a stored gift category key. */
fun String.giftCategoryLabelRes(): Int = GiftCategory.fromKey(this).labelRes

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
    val category: String = "",
    /** Who listed the gift; used by the seller panel to show only that person's items. */
    val sellerName: String = DEFAULT_SELLER_NAME,
    /** Local path of the product photo in the app's private storage, or blank for the fallback. */
    val imageUrl: String = "",
    /** Account id of the seller who owns the gift; null for the built-in shop catalogue. */
    val sellerId: String? = null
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
    val status: OrderStatus = OrderStatus.PENDING,
    /** Account id that placed the order; null for unsaved demo or test orders. */
    val ownerId: String? = null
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
