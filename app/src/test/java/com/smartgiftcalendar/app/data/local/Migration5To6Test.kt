package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_EMAIL
import com.smartgiftcalendar.app.data.model.ROLE_SELLER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs the real version 5 → 6 migration against a version 5 database.
 *
 * Version 6 adds `seller_id` to the catalogue and the demo seller account. The migration must keep
 * every gift, give the column a foreign key to `users`, and attribute the existing rows to the
 * seeded seller, so an upgraded install keeps its prices and its owner.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Migration5To6Test {

    @Test
    fun existingGiftsGetTheDemoSellerAndTheSellerAccountAppears() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = openVersion5Database(context)
        try {
            val database = helper.writableDatabase
            database.execSQL(
                "INSERT INTO users (id, name, email, password_hash, salt, role, created_at) " +
                    "VALUES (1, 'کاربر عادی', 'user@smartgift.app', 'hash', 'salt', 'user', 0)"
            )
            database.execSQL(
                "INSERT INTO gifts (id, name, description, price, image_url, category, " +
                    "seller_name, active) " +
                    "VALUES (7, 'دسته گل رز', 'گل تازه فصلی', 3500000, '', 'flowers', " +
                    "'$DEFAULT_SELLER_NAME', 1)"
            )
            database.execSQL(
                "INSERT INTO gifts (id, name, description, price, image_url, category, " +
                    "seller_name, active) " +
                    "VALUES (8, 'کارت هدیه', '', 5000000, '', 'voucher', 'گلستان', 1)"
            )

            AppDatabase.MIGRATION_5_6.migrate(database)

            val sellerId = database.query(
                "SELECT id, role, name FROM users WHERE email = ?",
                arrayOf(DEMO_SELLER_EMAIL)
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(ROLE_SELLER, cursor.getString(1))
                cursor.getLong(0)
            }

            database.query(
                "SELECT id, name, price, seller_name, seller_id FROM gifts ORDER BY id"
            ).use { cursor ->
                assertEquals(2, cursor.count)

                assertTrue(cursor.moveToFirst())
                assertEquals(7L, cursor.getLong(0))
                assertEquals("دسته گل رز", cursor.getString(1))
                assertEquals(3_500_000L, cursor.getLong(2))
                assertEquals(sellerId, cursor.getLong(4))

                assertTrue(cursor.moveToNext())
                assertEquals(8L, cursor.getLong(0))
                assertEquals(sellerId, cursor.getLong(4))
            }

            // The rebuilt table keeps the foreign key to the account row.
            database.query("PRAGMA foreign_key_list(`gifts`)").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("users", cursor.getString(cursor.getColumnIndexOrThrow("table")))
                assertEquals(
                    "seller_id",
                    cursor.getString(cursor.getColumnIndexOrThrow("from"))
                )
            }

            // A seller can list a new product with their own account id.
            database.execSQL(
                "INSERT INTO gifts (name, description, price, image_url, category, " +
                    "seller_name, seller_id, active) " +
                    "VALUES ('لاله', '', 900000, '', 'flowers', 'فروشنده‌ی نمایشی', ?, 1)",
                arrayOf<Any>(sellerId)
            )
            database.query(
                "SELECT seller_id FROM gifts WHERE name = 'لاله'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(sellerId, cursor.getLong(0))
            }
        } finally {
            helper.close()
        }
    }

    /** Opens a file database whose schema is the version 5 schema Room shipped. */
    private fun openVersion5Database(context: Context): SupportSQLiteOpenHelper {
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("migration-5-6-${System.nanoTime()}.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    VERSION_5_SCHEMA.forEach { db.execSQL(it) }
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

    private companion object {

        /** The version 5 tables the migration touches. */
        val VERSION_5_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `users` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `email` TEXT NOT NULL, `password_hash` TEXT NOT NULL, " +
                "`salt` TEXT NOT NULL, `role` TEXT NOT NULL, `created_at` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `gifts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `description` TEXT NOT NULL, `price` INTEGER NOT NULL, " +
                "`image_url` TEXT NOT NULL, `category` TEXT NOT NULL, " +
                "`seller_name` TEXT NOT NULL DEFAULT '$DEFAULT_SELLER_NAME', " +
                "`active` INTEGER NOT NULL)"
        )
    }
}
