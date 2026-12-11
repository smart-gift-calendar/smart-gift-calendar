package com.smartgiftcalendar.app.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartgiftcalendar.app.data.local.entity.PanelProfileEntity
import com.smartgiftcalendar.app.data.model.Gift
import java.time.ZoneId

/**
 * One-time import of the version 2 JSON snapshot into the normalized panel tables.
 *
 * The snapshot table is dropped right after this runs, so upgraded installs keep their birthdays,
 * orders and discounts without keeping the blob around. Corrupt or missing snapshots are ignored;
 * the app then starts from its demo state.
 */
internal object LegacySnapshotImport {

    private const val DEFAULT_MAX_USES = 100

    fun import(database: SupportSQLiteDatabase) {
        val json = readString(
            database,
            "SELECT json FROM app_snapshots WHERE id = 1"
        ) ?: return
        val state = runCatching { AppStateJson.decode(json) }.getOrNull() ?: return
        val ownerId = readLong(
            database,
            "SELECT id FROM users ORDER BY id ASC LIMIT 1"
        ) ?: return

        // The snapshot is the source of truth; drop the catalogue and codes the old seeder added.
        database.execSQL("DELETE FROM orders")
        database.execSQL("DELETE FROM persons")
        database.execSQL("DELETE FROM gifts")
        database.execSQL("DELETE FROM discount_codes")
        database.execSQL("DELETE FROM company_events")
        database.execSQL("DELETE FROM invite_registrations")

        database.insert(
            "panel_profile",
            SQLiteDatabase.CONFLICT_REPLACE,
            ContentValues().apply {
                put("id", PanelProfileEntity.SINGLETON_ID)
                put("name", state.profile.name)
                put("invite_code", state.profile.inviteCode)
                put("has_invite_discount", if (state.profile.hasInviteDiscount) 1 else 0)
            }
        )

        // The JSON stores a copy of the gift inside each order, so compare by value to keep one row.
        val giftIds = HashMap<Gift, Long>()
        state.gifts.forEach { giftIds[it] = insertGift(database, it, active = true) }
        state.orders.forEach { order ->
            if (!giftIds.containsKey(order.gift)) {
                giftIds[order.gift] = insertGift(database, order.gift, active = false)
            }
        }

        state.discountCodes.forEach { discount ->
            database.insert(
                "discount_codes",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("code", discount.code)
                    put("percent", discount.percent)
                    put("expires_at", discount.expiryDate.toString())
                    put("max_uses", DEFAULT_MAX_USES)
                    put("used_count", 0)
                    putNull("owner_id")
                    put("created_by", discount.createdBy)
                    put("active", if (discount.active) 1 else 0)
                }
            )
        }

        state.birthdays.forEach { birthday ->
            database.insert(
                "persons",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("owner_id", ownerId)
                    put("name", birthday.name)
                    put("relation", birthday.relation.name)
                    put("event_type", "BIRTHDAY")
                    put("event_date", birthday.date.toString())
                    put("note", birthday.note)
                }
            )
        }

        state.orders.forEach { order ->
            database.insert(
                "orders",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("user_id", ownerId)
                    putNull("person_id")
                    put("gift_id", giftIds.getValue(order.gift))
                    putNull("discount_code_id")
                    put("final_price", order.total)
                    put("status", order.status.name)
                    put(
                        "created_at",
                        order.createdAt
                            .atStartOfDay(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
                    )
                    put("customer_name", order.customerName)
                    put("recipient_name", order.recipientName)
                    put("discount_percent", order.discountPercent)
                }
            )
        }

        state.companyEvents.forEach { event ->
            database.insert(
                "company_events",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("company_name", event.companyName)
                    put("employee_name", event.employeeName)
                    put("type", event.type.name)
                    put("event_date", event.date.toString())
                }
            )
        }

        val now = System.currentTimeMillis()
        state.inviteRegistrations.forEach { registration ->
            database.insert(
                "invite_registrations",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("name", registration.name)
                    put("code", registration.code)
                    put("created_at", now)
                }
            )
        }
    }

    private fun insertGift(
        database: SupportSQLiteDatabase,
        gift: Gift,
        active: Boolean
    ): Long = database.insert(
        "gifts",
        SQLiteDatabase.CONFLICT_ABORT,
        ContentValues().apply {
            put("name", gift.name)
            put("description", gift.description)
            put("price", gift.price)
            put("image_url", "")
            put("category", gift.category)
            put("active", if (active) 1 else 0)
        }
    )

    private fun readString(database: SupportSQLiteDatabase, sql: String): String? =
        database.query(sql).use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getString(0) else null
        }

    private fun readLong(database: SupportSQLiteDatabase, sql: String): Long? =
        database.query(sql).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else null
        }
}
