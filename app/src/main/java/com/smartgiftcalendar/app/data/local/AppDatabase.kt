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
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME_SQL

/** The app's Room database. Created once per process through [getInstance]. */
@Database(
    entities = [
        User::class,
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
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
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
