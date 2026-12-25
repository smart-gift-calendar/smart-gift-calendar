package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.smartgiftcalendar.app.data.local.RbacRoles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Migration6To7Test {

    @Test
    fun keepsUsersAndCreatesRbacTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = openVersion6Database(context)
        try {
            val database = helper.writableDatabase
            database.execSQL(
                "INSERT INTO users (id, name, email, password_hash, salt, role, created_at) " +
                    "VALUES (1, 'کاربر عادی', 'user@smartgift.app', 'hash', 'salt', 'user', 0)"
            )
            database.execSQL(
                "INSERT INTO users (id, name, email, password_hash, salt, role, created_at) " +
                    "VALUES (2, 'مدیر', 'admin@smartgift.app', 'hash', 'salt', 'admin', 1)"
            )

            AppDatabase.MIGRATION_6_7.migrate(database)

            assertTrue(columnExists(database, "users", "is_active"))
            database.query("SELECT is_active FROM users ORDER BY id").use { cursor ->
                assertEquals(2, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
                assertTrue(cursor.moveToNext())
                assertEquals(1, cursor.getInt(0))
            }

            listOf("roles", "permissions", "user_roles", "role_permissions", "audit_logs").forEach { table ->
                database.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                }
            }

            database.query("SELECT COUNT(*) FROM user_roles").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(2, cursor.getInt(0))
            }

            database.query("SELECT COUNT(*) FROM roles").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.getInt(0) >= RbacRoles.ALL.size)
            }

            database.query("SELECT COUNT(*) FROM permissions").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.getInt(0) > 0)
            }

            database.query("SELECT COUNT(*) FROM role_permissions").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.getInt(0) > 0)
            }
        } finally {
            helper.close()
        }
    }

    private fun openVersion6Database(context: Context): SupportSQLiteOpenHelper {
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("migration-6-7-${System.nanoTime()}.db")
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    VERSION_6_SCHEMA.forEach { db.execSQL(it) }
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
        val VERSION_6_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `users` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `email` TEXT NOT NULL, `password_hash` TEXT NOT NULL, " +
                "`salt` TEXT NOT NULL, `role` TEXT NOT NULL, `created_at` INTEGER NOT NULL)"
        )
    }
}