package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs the real version 3 → 4 migration against a version 3 database.
 *
 * Version 4 added `seller_name` to the catalogue. The migration must keep every old gift and
 * attribute it to the built-in shop, so an upgraded install never loses a price or a row.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Migration3To4Test {

    @Test
    fun existingGiftsGetTheDefaultSellerName() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = openVersion3Database(context)
        try {
            val database = helper.writableDatabase
            database.execSQL(
                "INSERT INTO gifts (id, name, description, price, image_url, category, active) " +
                    "VALUES (7, 'دسته گل رز', 'گل تازه فصلی', 3500000, '', 'flowers', 1)"
            )
            database.execSQL(
                "INSERT INTO gifts (id, name, description, price, image_url, category, active) " +
                    "VALUES (8, 'کارت هدیه', '', 5000000, '', 'voucher', 1)"
            )

            AppDatabase.MIGRATION_3_4.migrate(database)

            database.query(
                "SELECT id, name, price, seller_name FROM gifts ORDER BY id"
            ).use { cursor ->
                assertEquals(2, cursor.count)

                assertTrue(cursor.moveToFirst())
                assertEquals(7L, cursor.getLong(0))
                assertEquals("دسته گل رز", cursor.getString(1))
                assertEquals(3_500_000L, cursor.getLong(2))
                assertEquals(DEFAULT_SELLER_NAME, cursor.getString(3))

                assertTrue(cursor.moveToNext())
                assertEquals(8L, cursor.getLong(0))
                assertEquals(DEFAULT_SELLER_NAME, cursor.getString(3))
            }

            // A seller can now list a new gift with a real seller name.
            database.execSQL(
                "INSERT INTO gifts (name, description, price, image_url, category, seller_name, active) " +
                    "VALUES ('لاله', '', 900000, '', 'flowers', 'سارا', 1)"
            )
            database.query(
                "SELECT seller_name FROM gifts WHERE name = 'لاله'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("سارا", cursor.getString(0))
            }
        } finally {
            helper.close()
        }
    }

    /** Opens a file database whose schema is the version 3 schema Room shipped. */
    private fun openVersion3Database(context: Context): SupportSQLiteOpenHelper {
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("migration-3-4-${System.nanoTime()}.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    VERSION_3_GIFTS_SCHEMA.forEach { db.execSQL(it) }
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

        /** The version 3 `gifts` table, before `seller_name` existed. */
        val VERSION_3_GIFTS_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `gifts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `description` TEXT NOT NULL, `price` INTEGER NOT NULL, " +
                "`image_url` TEXT NOT NULL, `category` TEXT NOT NULL, `active` INTEGER NOT NULL)"
        )
    }
}
