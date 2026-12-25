package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartgiftcalendar.app.data.local.dao.CompanyEventDao
import com.smartgiftcalendar.app.data.local.dao.DiscountCodeDao
import com.smartgiftcalendar.app.data.local.dao.EmployeeDao
import com.smartgiftcalendar.app.data.local.dao.GiftDao
import com.smartgiftcalendar.app.data.local.dao.InviteLinkDao
import com.smartgiftcalendar.app.data.local.dao.InviteRegistrationDao
import com.smartgiftcalendar.app.data.local.dao.OrderDao
import com.smartgiftcalendar.app.data.local.dao.OrganizationDao
import com.smartgiftcalendar.app.data.local.dao.PanelProfileDao
import com.smartgiftcalendar.app.data.local.dao.PersonDao
import com.smartgiftcalendar.app.data.local.dao.ReminderDao
import com.smartgiftcalendar.app.data.local.dao.AuditLogDao
import com.smartgiftcalendar.app.data.local.dao.PermissionDao
import com.smartgiftcalendar.app.data.local.dao.RoleDao
import com.smartgiftcalendar.app.data.local.dao.RolePermissionDao
import com.smartgiftcalendar.app.data.local.dao.UserRoleDao
import com.smartgiftcalendar.app.data.local.dao.UserDao
import com.smartgiftcalendar.app.data.local.entity.CompanyEventEntity
import com.smartgiftcalendar.app.data.local.entity.DiscountCode
import com.smartgiftcalendar.app.data.local.entity.Employee
import com.smartgiftcalendar.app.data.local.entity.Gift
import com.smartgiftcalendar.app.data.local.entity.InviteLink
import com.smartgiftcalendar.app.data.local.entity.InviteRegistrationEntity
import com.smartgiftcalendar.app.data.local.entity.Order
import com.smartgiftcalendar.app.data.local.entity.Organization
import com.smartgiftcalendar.app.data.local.entity.PanelProfileEntity
import com.smartgiftcalendar.app.data.local.entity.Person
import com.smartgiftcalendar.app.data.local.entity.Reminder
import com.smartgiftcalendar.app.data.local.entity.AuditLog
import com.smartgiftcalendar.app.data.local.entity.Permission
import com.smartgiftcalendar.app.data.local.entity.Role
import com.smartgiftcalendar.app.data.local.entity.RolePermissionEntity
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.data.local.entity.UserRoleEntity
import com.smartgiftcalendar.app.data.local.PasswordHasher
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME_SQL
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_EMAIL
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_PASSWORD
import com.smartgiftcalendar.app.data.model.ROLE_SELLER

/** The app's Room database. Created once per process through [getInstance]. */
@Database(
    entities = [
        User::class,
        Role::class,
        Permission::class,
        UserRoleEntity::class,
        RolePermissionEntity::class,
        AuditLog::class,
        Person::class,
        Reminder::class,
        Gift::class,
        Order::class,
        DiscountCode::class,
        Organization::class,
        Employee::class,
        InviteLink::class,
        CompanyEventEntity::class,
        InviteRegistrationEntity::class,
        PanelProfileEntity::class
    ],
    version = 7,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun roleDao(): RoleDao
    abstract fun permissionDao(): PermissionDao
    abstract fun userRoleDao(): UserRoleDao
    abstract fun rolePermissionDao(): RolePermissionDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun personDao(): PersonDao
    abstract fun reminderDao(): ReminderDao
    abstract fun giftDao(): GiftDao
    abstract fun orderDao(): OrderDao
    abstract fun discountCodeDao(): DiscountCodeDao
    abstract fun organizationDao(): OrganizationDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun inviteLinkDao(): InviteLinkDao
    abstract fun companyEventDao(): CompanyEventDao
    abstract fun inviteRegistrationDao(): InviteRegistrationDao
    abstract fun panelProfileDao(): PanelProfileDao

    companion object {

        private const val DATABASE_NAME = "smart_gift_calendar.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Returns the shared database, building it on first use. */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addCallback(SeedCallback())
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        /** Version 2 briefly added the single-row JSON snapshot. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `app_snapshots` " +
                        "(`id` INTEGER NOT NULL, `json` TEXT NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        /**
         * Version 3 removes the JSON blob and stores every panel in its own table.
         *
         * The extra order and discount columns keep the data the panels show, the three new tables
         * hold company events, invite registrations and the profile, and [LegacySnapshotImport]
         * copies the old version 2 snapshot into those tables before the blob is dropped.
         */
        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `orders` ADD COLUMN `customer_name` TEXT NOT NULL DEFAULT ''"
                )
                database.execSQL(
                    "ALTER TABLE `orders` ADD COLUMN `recipient_name` TEXT NOT NULL DEFAULT ''"
                )
                database.execSQL(
                    "ALTER TABLE `orders` ADD COLUMN `discount_percent` INTEGER NOT NULL DEFAULT 0"
                )
                database.execSQL(
                    "ALTER TABLE `discount_codes` ADD COLUMN `created_by` TEXT NOT NULL DEFAULT ''"
                )
                database.execSQL(
                    "ALTER TABLE `discount_codes` ADD COLUMN `active` INTEGER NOT NULL DEFAULT 1"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `company_events` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`company_name` TEXT NOT NULL, `employee_name` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, `event_date` TEXT NOT NULL)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `invite_registrations` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `code` TEXT NOT NULL, `created_at` INTEGER NOT NULL)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `panel_profile` (" +
                        "`id` INTEGER NOT NULL, `name` TEXT NOT NULL, " +
                        "`invite_code` TEXT NOT NULL, " +
                        "`has_invite_discount` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                runCatching { LegacySnapshotImport.import(database) }
                database.execSQL("DROP TABLE IF EXISTS `app_snapshots`")
            }
        }

        /**
         * Version 4 adds the seller name to existing catalogue rows.
         *
         * The default keeps old gifts attributed to the built-in shop, so an upgrade never loses a
         * price or changes who listed a gift. Fresh databases get the same column from [Gift].
         */
        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `gifts` ADD COLUMN `seller_name` TEXT NOT NULL " +
                        "DEFAULT $DEFAULT_SELLER_NAME_SQL"
                )
            }
        }

        /**
         * Version 5 scopes the personal panel rows to their account.
         *
         * `orders` already had `user_id`; it becomes the required `owner_id` foreign key. Company
         * events, invite registrations and the profile get the same column, so a save for one
         * signed-in account can no longer read or replace another account's rows. Existing panel
         * data has no recorded owner, so it is assigned to the oldest account, matching the old
         * app-wide store and the migration rule in the requirements.
         *
         * SQLite cannot add a foreign key with `ALTER TABLE`, so the four tables are recreated and
         * their rows copied inside the migration transaction.
         */
        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                val oldestUserId = database.query(
                    "SELECT id FROM users ORDER BY id ASC LIMIT 1"
                ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else 1L }

                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `orders_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`owner_id` INTEGER NOT NULL, " +
                        "`person_id` INTEGER, " +
                        "`gift_id` INTEGER NOT NULL, " +
                        "`discount_code_id` INTEGER, " +
                        "`final_price` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "`customer_name` TEXT NOT NULL DEFAULT '', " +
                        "`recipient_name` TEXT NOT NULL DEFAULT '', " +
                        "`discount_percent` INTEGER NOT NULL DEFAULT 0, " +
                        "FOREIGN KEY(`owner_id`) REFERENCES `users`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`person_id`) REFERENCES `persons`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL, " +
                        "FOREIGN KEY(`gift_id`) REFERENCES `gifts`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT, " +
                        "FOREIGN KEY(`discount_code_id`) REFERENCES `discount_codes`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL)"
                )
                database.execSQL(
                    "INSERT INTO `orders_new` (`id`, `owner_id`, `person_id`, `gift_id`, " +
                        "`discount_code_id`, `final_price`, `status`, `created_at`, " +
                        "`customer_name`, `recipient_name`, `discount_percent`) " +
                        "SELECT `id`, $oldestUserId, `person_id`, `gift_id`, " +
                        "`discount_code_id`, `final_price`, `status`, `created_at`, " +
                        "`customer_name`, `recipient_name`, `discount_percent` FROM `orders`"
                )
                database.execSQL("DROP TABLE `orders`")
                database.execSQL("ALTER TABLE `orders_new` RENAME TO `orders`")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_orders_owner_id` ON `orders` (`owner_id`)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_orders_person_id` ON `orders` (`person_id`)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_orders_gift_id` ON `orders` (`gift_id`)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_orders_discount_code_id` " +
                        "ON `orders` (`discount_code_id`)"
                )

                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `company_events_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`owner_id` INTEGER NOT NULL, " +
                        "`company_name` TEXT NOT NULL, " +
                        "`employee_name` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`event_date` TEXT NOT NULL, " +
                        "FOREIGN KEY(`owner_id`) REFERENCES `users`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "INSERT INTO `company_events_new` (`id`, `owner_id`, `company_name`, " +
                        "`employee_name`, `type`, `event_date`) " +
                        "SELECT `id`, $oldestUserId, `company_name`, `employee_name`, " +
                        "`type`, `event_date` FROM `company_events`"
                )
                database.execSQL("DROP TABLE `company_events`")
                database.execSQL("ALTER TABLE `company_events_new` RENAME TO `company_events`")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_company_events_owner_id` " +
                        "ON `company_events` (`owner_id`)"
                )

                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `invite_registrations_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`owner_id` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`code` TEXT NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`owner_id`) REFERENCES `users`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "INSERT INTO `invite_registrations_new` (`id`, `owner_id`, `name`, `code`, " +
                        "`created_at`) " +
                        "SELECT `id`, $oldestUserId, `name`, `code`, `created_at` " +
                        "FROM `invite_registrations`"
                )
                database.execSQL("DROP TABLE `invite_registrations`")
                database.execSQL(
                    "ALTER TABLE `invite_registrations_new` RENAME TO `invite_registrations`"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_invite_registrations_owner_id` " +
                        "ON `invite_registrations` (`owner_id`)"
                )

                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `panel_profile_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`owner_id` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`invite_code` TEXT NOT NULL, " +
                        "`has_invite_discount` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`owner_id`) REFERENCES `users`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "INSERT INTO `panel_profile_new` (`owner_id`, `name`, `invite_code`, " +
                        "`has_invite_discount`) " +
                        "SELECT $oldestUserId, `name`, `invite_code`, `has_invite_discount` " +
                        "FROM `panel_profile` LIMIT 1"
                )
                database.execSQL("DROP TABLE `panel_profile`")
                database.execSQL("ALTER TABLE `panel_profile_new` RENAME TO `panel_profile`")
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_panel_profile_owner_id` " +
                        "ON `panel_profile` (`owner_id`)"
                )
            }
        }

        /**
         * Version 6 adds the owning seller account to every gift.
         *
         * SQLite cannot add a foreign key with `ALTER TABLE`, so the table is rebuilt and copied,
         * which keeps every row, price and image. The seeded seller account is created when it is
         * missing and existing catalogue rows are attributed to it.
         */
        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `gifts_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `description` TEXT NOT NULL, " +
                        "`price` INTEGER NOT NULL, `image_url` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`seller_name` TEXT NOT NULL DEFAULT $DEFAULT_SELLER_NAME_SQL, " +
                        "`seller_id` INTEGER, `active` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`seller_id`) REFERENCES `users`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL)"
                )
                database.execSQL(
                    "INSERT INTO `gifts_new` " +
                        "(`id`, `name`, `description`, `price`, `image_url`, `category`, " +
                        "`seller_name`, `active`) " +
                        "SELECT `id`, `name`, `description`, `price`, `image_url`, `category`, " +
                        "`seller_name`, `active` FROM `gifts`"
                )
                database.execSQL("DROP TABLE `gifts`")
                database.execSQL("ALTER TABLE `gifts_new` RENAME TO `gifts`")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_gifts_seller_id` ON `gifts` (`seller_id`)"
                )

                // Existing installs never run the seeder again, so the seller account is added
                // here. A fresh database already has it from DatabaseSeeder.
                database.query(
                    "SELECT id FROM users WHERE email = ?",
                    arrayOf(DEMO_SELLER_EMAIL)
                ).use { cursor ->
                    if (!cursor.moveToFirst()) {
                        val hashed = PasswordHasher.hash(DEMO_SELLER_PASSWORD)
                        database.execSQL(
                            "INSERT INTO users (name, email, password_hash, salt, role, created_at) " +
                                "VALUES (?, ?, ?, ?, ?, ?)",
                            arrayOf<Any>(
                                DEMO_SELLER_NAME,
                                DEMO_SELLER_EMAIL,
                                hashed.hash,
                                hashed.salt,
                                ROLE_SELLER,
                                System.currentTimeMillis()
                            )
                        )
                    }
                }
                database.execSQL(
                    "UPDATE gifts SET seller_id = " +
                        "(SELECT id FROM users WHERE email = ?)",
                    arrayOf<Any>(DEMO_SELLER_EMAIL)
                )
            }
        }

        /**
         * Version 7 adds minimal RBAC tables and an active flag on users.
         *
         * Existing roles are copied into user_roles, default roles and permissions are seeded,
         * and every existing account starts active.
         */
        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `users` ADD COLUMN `is_active` INTEGER NOT NULL DEFAULT 1"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `roles` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `description` TEXT NOT NULL DEFAULT '', " +
                        "`created_at` INTEGER NOT NULL)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_roles_name` ON `roles` (`name`)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `permissions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`code` TEXT NOT NULL, `description` TEXT NOT NULL DEFAULT '', " +
                        "`created_at` INTEGER NOT NULL)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_permissions_code` ON `permissions` (`code`)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `user_roles` (" +
                        "`user_id` INTEGER NOT NULL, `role_id` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`user_id`, `role_id`), " +
                        "FOREIGN KEY(`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE, " +
                        "FOREIGN KEY(`role_id`) REFERENCES `roles`(`id`) ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_user_roles_role_id` ON `user_roles` (`role_id`)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `role_permissions` (" +
                        "`role_id` INTEGER NOT NULL, `permission_id` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`role_id`, `permission_id`), " +
                        "FOREIGN KEY(`role_id`) REFERENCES `roles`(`id`) ON DELETE CASCADE, " +
                        "FOREIGN KEY(`permission_id`) REFERENCES `permissions`(`id`) ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_role_permissions_permission_id` " +
                        "ON `role_permissions` (`permission_id`)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `audit_logs` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`actor_user_id` INTEGER, `action` TEXT NOT NULL, " +
                        "`target_type` TEXT NOT NULL, `target_id` TEXT NOT NULL, " +
                        "`details` TEXT NOT NULL DEFAULT '', `created_at` INTEGER NOT NULL)"
                )
                DatabaseSeeder.seedRbac(database)
            }
        }

        /**
         * Inserts the demo accounts the first time the database file is created.
         *
         * Room runs [onCreate] inside the creation transaction, so the seeder writes rows directly
         * through [SupportSQLiteDatabase] rather than through the DAOs, which would deadlock while
         * waiting for that transaction to commit.
         */
        private class SeedCallback : RoomDatabase.Callback() {

            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                DatabaseSeeder.seed(db)
            }
        }
    }
}
