package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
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
import com.smartgiftcalendar.app.data.repository.AppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Runs the real version 2 → 3 migration against a version 2 database and checks that the JSON
 * snapshot ends up in the normalized panel tables instead of being lost or kept as a blob.
 *
 * Robolectric supplies Android's SQLite implementation on the JVM, so CI runs this with the normal
 * unit tests (no emulator needed).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Migration2To3Test {

    private val today = LocalDate.of(2026, 12, 4)

    private val flowers = Gift(
        id = "gift-1",
        name = "دسته گل رز",
        description = "گل تازه فصلی",
        price = 3_500_000,
        category = "flowers"
    )

    private val snapshot = AppState(
        profile = UserProfile(
            name = "کاربر ذخیره‌شده",
            inviteCode = "SAVE2026",
            hasInviteDiscount = true
        ),
        birthdays = listOf(
            BirthdayEntry(
                id = "birthday-1",
                name = "سارا",
                relation = BirthdayRelation.FRIEND,
                date = today.plusDays(2),
                note = "عاشق قهوه"
            )
        ),
        gifts = listOf(flowers),
        orders = listOf(
            Order(
                id = "order-1",
                customerName = "سارا",
                gift = flowers,
                recipientName = "مادر",
                discountPercent = 10,
                createdAt = today.minusDays(1),
                status = OrderStatus.PROCESSING
            )
        ),
        discountCodes = listOf(
            DiscountCode(
                code = "SAVE10",
                percent = 10,
                createdBy = "دعوت دوستان",
                expiryDate = today.plusMonths(3)
            )
        ),
        companyEvents = listOf(
            CompanyEvent(
                id = "event-1",
                employeeName = "نازنین رضایی",
                type = CompanyEventType.BIRTHDAY,
                date = today.plusDays(7),
                companyName = "شرکت آفتاب"
            )
        ),
        inviteRegistrations = listOf(
            InviteRegistration(name = "مریم", code = "SAVE2026")
        )
    )

    @Test
    fun snapshotIsMovedIntoTheNormalizedTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = openVersion2Database(context)
        try {
            val database = helper.writableDatabase
            database.execSQL(
                "INSERT INTO users (id, name, email, password_hash, salt, role, created_at) " +
                    "VALUES (1, 'user', 'user@smartgift.app', 'hash', 'salt', 'user', 0)"
            )
            // A catalogue row the old seeder added; the snapshot is the source of truth.
            database.execSQL(
                "INSERT INTO gifts (id, name, description, price, image_url, category, active) " +
                    "VALUES (99, 'هدیه قدیمی', '', 1, '', '', 1)"
            )
            database.execSQL(
                "INSERT INTO app_snapshots (id, json, updated_at) VALUES (1, ?, 0)",
                arrayOf<Any?>(AppStateJson.encode(snapshot))
            )

            AppDatabase.MIGRATION_2_3.migrate(database)

            assertFalse("the JSON blob table must be dropped", tableExists(database, "app_snapshots"))

            database.query(
                "SELECT name, invite_code, has_invite_discount FROM panel_profile"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("کاربر ذخیره‌شده", cursor.getString(0))
                assertEquals("SAVE2026", cursor.getString(1))
                assertEquals(1, cursor.getInt(2))
            }

            database.query("SELECT name, note, event_date FROM persons").use { cursor ->
                assertEquals(1, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals("سارا", cursor.getString(0))
                assertEquals("عاشق قهوه", cursor.getString(1))
                assertEquals(today.plusDays(2).toString(), cursor.getString(2))
            }

            // The old seeded catalogue is replaced by the gifts in the snapshot.
            database.query("SELECT name FROM gifts").use { cursor ->
                assertEquals(1, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals("دسته گل رز", cursor.getString(0))
            }

            database.query(
                "SELECT o.customer_name, o.recipient_name, o.discount_percent, " +
                    "o.final_price, g.name FROM orders o JOIN gifts g ON g.id = o.gift_id"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("سارا", cursor.getString(0))
                assertEquals("مادر", cursor.getString(1))
                assertEquals(10, cursor.getInt(2))
                assertEquals(3_150_000L, cursor.getLong(3))
                assertEquals("دسته گل رز", cursor.getString(4))
            }

            database.query("SELECT code, created_by, active FROM discount_codes").use { cursor ->
                assertEquals(1, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals("SAVE10", cursor.getString(0))
                assertEquals("دعوت دوستان", cursor.getString(1))
                assertEquals(1, cursor.getInt(2))
            }

            database.query(
                "SELECT company_name, employee_name, type, event_date FROM company_events"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("شرکت آفتاب", cursor.getString(0))
                assertEquals("نازنین رضایی", cursor.getString(1))
                assertEquals(CompanyEventType.BIRTHDAY.name, cursor.getString(2))
                assertEquals(today.plusDays(7).toString(), cursor.getString(3))
            }

            database.query("SELECT name, code FROM invite_registrations").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("مریم", cursor.getString(0))
                assertEquals("SAVE2026", cursor.getString(1))
            }
        } finally {
            helper.close()
        }
    }

    /** Opens a file database whose schema is the version 2 schema Room shipped. */
    private fun openVersion2Database(context: Context): SupportSQLiteOpenHelper {
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("migration-2-3-${System.nanoTime()}.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    VERSION_2_SCHEMA.forEach { db.execSQL(it) }
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int
                ) = Unit
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(configuration)
    }

    private fun tableExists(database: SupportSQLiteDatabase, table: String): Boolean =
        database.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?",
            arrayOf(table)
        ).use { cursor -> cursor.moveToFirst() }

    private companion object {

        /** The version 2 tables the migration touches, as the old Room schema created them. */
        val VERSION_2_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `users` (`id` INTEGER NOT NULL, " +
                "`name` TEXT NOT NULL, `email` TEXT NOT NULL, `password_hash` TEXT NOT NULL, " +
                "`salt` TEXT NOT NULL, `role` TEXT NOT NULL, `created_at` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `persons` (`id` INTEGER NOT NULL, " +
                "`owner_id` INTEGER NOT NULL, `name` TEXT NOT NULL, `relation` TEXT NOT NULL, " +
                "`event_type` TEXT NOT NULL, `event_date` TEXT NOT NULL, " +
                "`note` TEXT NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `gifts` (`id` INTEGER NOT NULL, " +
                "`name` TEXT NOT NULL, `description` TEXT NOT NULL, `price` INTEGER NOT NULL, " +
                "`image_url` TEXT NOT NULL, `category` TEXT NOT NULL, " +
                "`active` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `orders` (`id` INTEGER NOT NULL, " +
                "`user_id` INTEGER NOT NULL, `person_id` INTEGER, `gift_id` INTEGER NOT NULL, " +
                "`discount_code_id` INTEGER, `final_price` INTEGER NOT NULL, " +
                "`status` TEXT NOT NULL, `created_at` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `discount_codes` (`id` INTEGER NOT NULL, " +
                "`code` TEXT NOT NULL, `percent` INTEGER NOT NULL, `expires_at` TEXT NOT NULL, " +
                "`max_uses` INTEGER NOT NULL, `used_count` INTEGER NOT NULL, " +
                "`owner_id` INTEGER, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `app_snapshots` (`id` INTEGER NOT NULL, " +
                "`json` TEXT NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}
