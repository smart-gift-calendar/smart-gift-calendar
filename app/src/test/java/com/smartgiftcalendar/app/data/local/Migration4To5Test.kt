package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs the real version 4 → 5 migration against a version 4 database.
 *
 * Version 5 makes the personal panels account-scoped. Rows written before the change have no
 * recorded owner, so the migration must assign every one of them to the oldest account instead of
 * dropping them, and it must keep the profile values and order status intact.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Migration4To5Test {

    @Test
    fun existingPanelRowsAreAssignedToTheOldestUser() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = openVersion4Database(context)
        try {
            val database = helper.writableDatabase
            // Two accounts: the lower id is the oldest and inherits the old panel data.
            database.execSQL(
                "INSERT INTO users (id, name, email, password_hash, salt, role, created_at) " +
                    "VALUES (3, 'admin', 'admin@smartgift.app', 'hash', 'salt', 'admin', 0)"
            )
            database.execSQL(
                "INSERT INTO users (id, name, email, password_hash, salt, role, created_at) " +
                    "VALUES (8, 'user', 'user@smartgift.app', 'hash', 'salt', 'user', 1)"
            )
            database.execSQL(
                "INSERT INTO gifts (id, name, description, price, image_url, category, " +
                    "seller_name, active) " +
                    "VALUES (4, 'دسته گل رز', 'گل تازه', 3500000, '', 'flowers', " +
                    "'فروشگاه هوشمند', 1)"
            )
            database.execSQL(
                "INSERT INTO persons (id, owner_id, name, relation, event_type, event_date, note) " +
                    "VALUES (1, 3, 'سارا', 'FRIEND', 'BIRTHDAY', '2026-01-02', '')"
            )
            database.execSQL(
                "INSERT INTO orders (id, user_id, person_id, gift_id, discount_code_id, " +
                    "final_price, status, created_at, customer_name, recipient_name, " +
                    "discount_percent) " +
                    "VALUES (5, 3, 1, 4, NULL, 3150000, 'PROCESSING', 1700000000000, " +
                    "'سارا', 'مادر', 10)"
            )
            database.execSQL(
                "INSERT INTO company_events (id, company_name, employee_name, type, event_date) " +
                    "VALUES (6, 'شرکت آفتاب', 'نازنین رضایی', 'BIRTHDAY', '2026-01-07')"
            )
            database.execSQL(
                "INSERT INTO invite_registrations (id, name, code, created_at) " +
                    "VALUES (7, 'مریم', 'GIFT2026', 1700000000000)"
            )
            database.execSQL(
                "INSERT INTO panel_profile (id, name, invite_code, has_invite_discount) " +
                    "VALUES (1, 'کاربر مهمان', 'GIFT2026', 1)"
            )

            AppDatabase.MIGRATION_4_5.migrate(database)

            database.query(
                "SELECT id, owner_id, final_price, status, customer_name FROM orders"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(5L, cursor.getLong(0))
                assertEquals(3L, cursor.getLong(1))
                assertEquals(3_150_000L, cursor.getLong(2))
                assertEquals("PROCESSING", cursor.getString(3))
                assertEquals("سارا", cursor.getString(4))
            }

            database.query(
                "SELECT id, owner_id, employee_name FROM company_events"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(6L, cursor.getLong(0))
                assertEquals(3L, cursor.getLong(1))
                assertEquals("نازنین رضایی", cursor.getString(2))
            }

            database.query(
                "SELECT id, owner_id, name, code FROM invite_registrations"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(7L, cursor.getLong(0))
                assertEquals(3L, cursor.getLong(1))
                assertEquals("مریم", cursor.getString(2))
                assertEquals("GIFT2026", cursor.getString(3))
            }

            database.query(
                "SELECT owner_id, name, invite_code, has_invite_discount FROM panel_profile"
            ).use { cursor ->
                assertEquals(1, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals(3L, cursor.getLong(0))
                assertEquals("کاربر مهمان", cursor.getString(1))
                assertEquals("GIFT2026", cursor.getString(2))
                assertEquals(1, cursor.getInt(3))
            }

            // A new profile row can now coexist for the other account.
            database.execSQL(
                "INSERT INTO panel_profile (owner_id, name, invite_code, has_invite_discount) " +
                    "VALUES (8, 'کاربر دوم', 'GIFT8', 0)"
            )
            database.query("SELECT COUNT(*) FROM panel_profile").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(2, cursor.getInt(0))
            }

            // The old order column is gone and the new owner foreign key is in place.
            assertFalse(columnExists(database, "orders", "user_id"))
            assertTrue(columnExists(database, "orders", "owner_id"))
        } finally {
            helper.close()
        }
    }

    /** Opens a file database whose schema is the version 4 schema Room shipped. */
    private fun openVersion4Database(context: Context): SupportSQLiteOpenHelper {
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("migration-4-5-${System.nanoTime()}.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    VERSION_4_SCHEMA.forEach { db.execSQL(it) }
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

    private fun columnExists(database: SupportSQLiteDatabase, table: String, column: String): Boolean =
        database.query("PRAGMA table_info(`$table`)").use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == column) return true
            }
            false
        }

    private companion object {

        /** The version 4 tables the migration changes or references. */
        val VERSION_4_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `users` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `email` TEXT NOT NULL, `password_hash` TEXT NOT NULL, " +
                "`salt` TEXT NOT NULL, `role` TEXT NOT NULL, `created_at` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `persons` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`owner_id` INTEGER NOT NULL, `name` TEXT NOT NULL, `relation` TEXT NOT NULL, " +
                "`event_type` TEXT NOT NULL, `event_date` TEXT NOT NULL, " +
                "`note` TEXT NOT NULL DEFAULT '')",
            "CREATE TABLE IF NOT EXISTS `gifts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `description` TEXT NOT NULL, `price` INTEGER NOT NULL, " +
                "`image_url` TEXT NOT NULL DEFAULT '', `category` TEXT NOT NULL DEFAULT '', " +
                "`seller_name` TEXT NOT NULL DEFAULT 'فروشگاه هوشمند', " +
                "`active` INTEGER NOT NULL DEFAULT 1)",
            "CREATE TABLE IF NOT EXISTS `discount_codes` " +
                "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `code` TEXT NOT NULL, " +
                "`percent` INTEGER NOT NULL, `expires_at` TEXT NOT NULL, " +
                "`max_uses` INTEGER NOT NULL, `used_count` INTEGER NOT NULL DEFAULT 0, " +
                "`owner_id` INTEGER, `created_by` TEXT NOT NULL DEFAULT '', " +
                "`active` INTEGER NOT NULL DEFAULT 1)",
            "CREATE TABLE IF NOT EXISTS `orders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`user_id` INTEGER NOT NULL, `person_id` INTEGER, `gift_id` INTEGER NOT NULL, " +
                "`discount_code_id` INTEGER, `final_price` INTEGER NOT NULL, " +
                "`status` TEXT NOT NULL, `created_at` INTEGER NOT NULL, " +
                "`customer_name` TEXT NOT NULL DEFAULT '', " +
                "`recipient_name` TEXT NOT NULL DEFAULT '', " +
                "`discount_percent` INTEGER NOT NULL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS `company_events` " +
                "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `company_name` TEXT NOT NULL, " +
                "`employee_name` TEXT NOT NULL, `type` TEXT NOT NULL, `event_date` TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `invite_registrations` " +
                "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                "`code` TEXT NOT NULL, `created_at` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `panel_profile` (`id` INTEGER NOT NULL, " +
                "`name` TEXT NOT NULL, `invite_code` TEXT NOT NULL, " +
                "`has_invite_discount` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}
