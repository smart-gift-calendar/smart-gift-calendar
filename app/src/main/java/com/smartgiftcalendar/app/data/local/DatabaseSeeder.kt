package com.smartgiftcalendar.app.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_EMAIL
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_PASSWORD
import com.smartgiftcalendar.app.data.model.ROLE_SELLER

/** Permission codes used by the minimal RBAC layer. */
object RbacPermissions {
    const val DASHBOARD_VIEW = "dashboard.view"
    const val CALENDAR_MANAGE = "calendar.manage"
    const val SHOP_ORDER = "shop.order"
    const val INVITE_MANAGE = "invite.manage"
    const val SELLER_MANAGE = "seller.manage"
    const val ADMIN_ORDERS = "admin.orders"
    const val ADMIN_GIFTS = "admin.gifts"
    const val ADMIN_DISCOUNTS = "admin.discounts"
    const val COMPANY_EVENTS = "company.events"
    const val COMPANY_ORDERS = "company.orders"
    const val USERS_MANAGE = "users.manage"
    const val ROLES_MANAGE = "roles.manage"

    val ALL = listOf(
        DASHBOARD_VIEW, CALENDAR_MANAGE, SHOP_ORDER, INVITE_MANAGE, SELLER_MANAGE,
        ADMIN_ORDERS, ADMIN_GIFTS, ADMIN_DISCOUNTS, COMPANY_EVENTS, COMPANY_ORDERS,
        USERS_MANAGE, ROLES_MANAGE
    )
}

/** Role names mirror the legacy single-role values stored in users.role. */
object RbacRoles {
    const val USER = "user"
    const val ADMIN = "admin"
    const val COMPANY = "company"
    const val SELLER = "seller"

    val ALL = listOf(USER, ADMIN, COMPANY, SELLER)
}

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

        seedRbac(db)
    }

    /** Seeds roles, permissions, role-permission links and user-role links. Idempotent. */
    fun seedRbac(db: SupportSQLiteDatabase) {
        if (roleCount(db) > 0) return

        val now = System.currentTimeMillis()
        val roleIds = mutableMapOf<String, Long>()
        RbacRoles.ALL.forEach { roleName ->
            val values = ContentValues().apply {
                put("name", roleName)
                put("description", "")
                put("created_at", now)
            }
            val id = db.insert("roles", SQLiteDatabase.CONFLICT_IGNORE, values)
            roleIds[roleName] = if (id > 0) id else roleIdByName(db, roleName) ?: 0L
        }

        val permissionIds = mutableMapOf<String, Long>()
        RbacPermissions.ALL.forEach { code ->
            val values = ContentValues().apply {
                put("code", code)
                put("description", "")
                put("created_at", now)
            }
            val id = db.insert("permissions", SQLiteDatabase.CONFLICT_IGNORE, values)
            permissionIds[code] = if (id > 0) id else permissionIdByCode(db, code) ?: 0L
        }

        val rolePermissions = mapOf(
            RbacRoles.USER to listOf(
                RbacPermissions.DASHBOARD_VIEW, RbacPermissions.CALENDAR_MANAGE,
                RbacPermissions.SHOP_ORDER, RbacPermissions.INVITE_MANAGE,
                RbacPermissions.SELLER_MANAGE
            ),
            RbacRoles.ADMIN to RbacPermissions.ALL,
            RbacRoles.COMPANY to listOf(
                RbacPermissions.DASHBOARD_VIEW, RbacPermissions.COMPANY_EVENTS,
                RbacPermissions.COMPANY_ORDERS, RbacPermissions.SELLER_MANAGE
            ),
            RbacRoles.SELLER to listOf(
                RbacPermissions.DASHBOARD_VIEW, RbacPermissions.CALENDAR_MANAGE,
                RbacPermissions.SHOP_ORDER, RbacPermissions.INVITE_MANAGE,
                RbacPermissions.SELLER_MANAGE
            )
        )

        rolePermissions.forEach { (roleName, permissions) ->
            val roleId = roleIds[roleName] ?: return@forEach
            permissions.forEach { code ->
                val permissionId = permissionIds[code] ?: return@forEach
                val values = ContentValues().apply {
                    put("role_id", roleId)
                    put("permission_id", permissionId)
                }
                db.insert("role_permissions", SQLiteDatabase.CONFLICT_IGNORE, values)
            }
        }

        db.query("SELECT id, role FROM users").use { cursor ->
            while (cursor.moveToNext()) {
                val userId = cursor.getLong(0)
                val roleName = cursor.getString(1)
                val roleId = roleIds[roleName] ?: roleIds[RbacRoles.USER] ?: continue
                val values = ContentValues().apply {
                    put("user_id", userId)
                    put("role_id", roleId)
                }
                db.insert("user_roles", SQLiteDatabase.CONFLICT_IGNORE, values)
            }
        }
    }

    private fun hasUsers(db: SupportSQLiteDatabase): Boolean =
        db.query("SELECT COUNT(*) FROM users").use { cursor ->
            cursor.moveToFirst() && cursor.getInt(0) > 0
        }

    private fun roleCount(db: SupportSQLiteDatabase): Int =
        db.query("SELECT COUNT(*) FROM roles").use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

    private fun roleIdByName(db: SupportSQLiteDatabase, name: String): Long? =
        db.query("SELECT id FROM roles WHERE name = ?", arrayOf(name)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else null
        }

    private fun permissionIdByCode(db: SupportSQLiteDatabase, code: String): Long? =
        db.query("SELECT id FROM permissions WHERE code = ?", arrayOf(code)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else null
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
        val hashed = com.smartgiftcalendar.app.data.local.PasswordHasher.hash(password)
        val values = ContentValues().apply {
            put("name", name)
            put("email", email)
            put("password_hash", hashed.hash)
            put("salt", hashed.salt)
            put("role", role)
            put("is_active", 1)
            put("created_at", createdAt)
        }
        return db.insert("users", SQLiteDatabase.CONFLICT_ABORT, values)
    }

    private companion object {
        const val ROLE_SELLER = "seller"
    }
}