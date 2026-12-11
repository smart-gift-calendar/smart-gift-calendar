package com.smartgiftcalendar.app.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_EMAIL
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_PASSWORD
import com.smartgiftcalendar.app.data.model.ROLE_SELLER

/**
 * Fills a newly created database with the demo accounts.
 *
 * The gift catalogue and discount codes come from the panel data itself, so they are not seeded
 * here; that keeps one source for the demo catalogue instead of two copies in Room.
 *
 * Seeding writes plain rows through [SupportSQLiteDatabase] so it can run synchronously inside
 * `RoomDatabase.Callback.onCreate`, which Room already executes inside the database-creation
 * transaction. Going back through the DAOs there would wait for that outer transaction and block.
 *
 * Seeding is idempotent: it does nothing when accounts already exist, so a second call never
 * duplicates rows.
 */
object DatabaseSeeder {

    /** Inserts the demo data into [db] unless accounts are already present. */
    fun seed(db: SupportSQLiteDatabase) {
        if (hasUsers(db)) return

        val now = System.currentTimeMillis()

        insertUser(db, "admin", "admin@smartgift.app", "admin123", "admin", now)
        insertUser(db, "user", "user@smartgift.app", "1234", "user", now)
        insertUser(db, "company", "company@smartgift.app", "1234", "company", now)
        insertUser(db, DEMO_SELLER_NAME, DEMO_SELLER_EMAIL, DEMO_SELLER_PASSWORD, ROLE_SELLER, now)
    }

    private fun hasUsers(db: SupportSQLiteDatabase): Boolean =
        db.query("SELECT COUNT(*) FROM users").use { cursor ->
            cursor.moveToFirst() && cursor.getInt(0) > 0
        }

    /** Inserts one account and returns its new row id. */
    private fun insertUser(
        db: SupportSQLiteDatabase,
        name: String,
        email: String,
        password: String,
        role: String,
        createdAt: Long
    ): Long {
        val hashed = PasswordHasher.hash(password)
        val values = ContentValues().apply {
            put("name", name)
            put("email", email)
            put("password_hash", hashed.hash)
            put("salt", hashed.salt)
            put("role", role)
            put("created_at", createdAt)
        }
        return db.insert("users", SQLiteDatabase.CONFLICT_ABORT, values)
    }

}
