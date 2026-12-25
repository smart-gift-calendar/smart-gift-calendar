package com.smartgiftcalendar.app.data.local

import com.smartgiftcalendar.app.data.local.entity.CompanyEventEntity
import com.smartgiftcalendar.app.data.local.entity.DiscountCode as DiscountCodeEntity
import com.smartgiftcalendar.app.data.local.entity.Gift as GiftEntity
import com.smartgiftcalendar.app.data.local.entity.InviteRegistrationEntity
import com.smartgiftcalendar.app.data.local.entity.Order as OrderEntity
import com.smartgiftcalendar.app.data.local.entity.PanelProfileEntity
import com.smartgiftcalendar.app.data.local.entity.Person as PersonEntity
import com.smartgiftcalendar.app.data.model.BirthdayEntry
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.CompanyEvent
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.InviteRegistration
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.model.UserProfile
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Maps between the domain models the UI reads and the normalized Room rows that persist them.
 *
 * The domain keeps string ids because they are only session handles: the database owns the numeric
 * keys and every row is mapped back to a [String] id when the state is loaded.
 */

private const val BIRTHDAY_EVENT_TYPE = "BIRTHDAY"
private const val DEFAULT_MAX_USES = 100

internal fun BirthdayEntry.toEntity(ownerId: Long) = PersonEntity(
    ownerId = ownerId,
    name = name,
    relation = relation.name,
    eventType = BIRTHDAY_EVENT_TYPE,
    eventDate = date.toString(),
    note = note
)

internal fun PersonEntity.toModel() = BirthdayEntry(
    id = id.toString(),
    name = name,
    relation = BirthdayRelation.entries.firstOrNull { it.name == relation }
        ?: BirthdayRelation.FRIEND,
    date = LocalDate.parse(eventDate),
    note = note
)

internal fun Gift.toEntity(active: Boolean = true) = GiftEntity(
    name = name,
    description = description,
    price = price,
    imageUrl = imageUrl,
    category = category,
    sellerName = sellerName,
    sellerId = sellerId?.toLongOrNull(),
    active = active
)

internal fun GiftEntity.toModel() = Gift(
    id = id.toString(),
    name = name,
    description = description,
    price = price,
    category = category,
    sellerName = sellerName,
    imageUrl = imageUrl,
    sellerId = sellerId?.toString()
)

internal fun Order.toEntity(ownerId: Long, giftRowId: Long) = OrderEntity(
    ownerId = ownerId,
    giftId = giftRowId,
    finalPrice = total,
    status = status.name,
    createdAt = createdAt.toEpochMillis(),
    customerName = customerName,
    recipientName = recipientName,
    discountPercent = discountPercent
)

internal fun OrderEntity.toModel(gift: Gift) = Order(
    id = id.toString(),
    customerName = customerName,
    gift = gift,
    recipientName = recipientName,
    discountPercent = discountPercent,
    createdAt = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate(),
    status = OrderStatus.entries.firstOrNull { it.name == status } ?: OrderStatus.PENDING,
    ownerId = ownerId.toString()
)

internal fun DiscountCode.toEntity() = DiscountCodeEntity(
    code = code,
    percent = percent,
    expiresAt = expiryDate.toString(),
    maxUses = DEFAULT_MAX_USES,
    createdBy = createdBy,
    active = active
)

internal fun DiscountCodeEntity.toModel() = DiscountCode(
    code = code,
    percent = percent,
    createdBy = createdBy,
    active = active,
    expiryDate = LocalDate.parse(expiresAt)
)

internal fun CompanyEvent.toEntity(ownerId: Long) = CompanyEventEntity(
    ownerId = ownerId,
    companyName = companyName,
    employeeName = employeeName,
    type = type.name,
    eventDate = date.toString()
)

internal fun CompanyEventEntity.toModel() = CompanyEvent(
    id = id.toString(),
    employeeName = employeeName,
    type = CompanyEventType.entries.firstOrNull { it.name == type }
        ?: CompanyEventType.OTHER,
    date = LocalDate.parse(eventDate),
    companyName = companyName
)

internal fun InviteRegistration.toEntity(
    ownerId: Long,
    createdAtMillis: Long
) = InviteRegistrationEntity(
    ownerId = ownerId,
    name = name,
    code = code,
    createdAt = createdAtMillis
)

internal fun InviteRegistrationEntity.toModel() = InviteRegistration(name = name, code = code)

internal fun UserProfile.toEntity(ownerId: Long) = PanelProfileEntity(
    ownerId = ownerId,
    name = name,
    inviteCode = inviteCode,
    hasInviteDiscount = hasInviteDiscount
)

internal fun PanelProfileEntity.toModel() = UserProfile(
    name = name,
    inviteCode = inviteCode,
    hasInviteDiscount = hasInviteDiscount
)

internal fun LocalDate.toEpochMillis(): Long =
    atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
