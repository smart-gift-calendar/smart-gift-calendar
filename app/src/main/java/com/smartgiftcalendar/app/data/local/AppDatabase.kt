package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartgiftcalendar.app.data.local.dao.BirthdayEventDao
import com.smartgiftcalendar.app.data.local.dao.DiscountCodeDao
import com.smartgiftcalendar.app.data.local.dao.EmployeeDao
import com.smartgiftcalendar.app.data.local.dao.GiftEntityDao
import com.smartgiftcalendar.app.data.local.dao.InviteLinkDao
import com.smartgiftcalendar.app.data.local.dao.OrderDao
import com.smartgiftcalendar.app.data.local.dao.OrganizationDao
import com.smartgiftcalendar.app.data.local.dao.PersonDao
import com.smartgiftcalendar.app.data.local.dao.ReminderDao
import com.smartgiftcalendar.app.data.local.dao.UserDao
import com.smartgiftcalendar.app.data.local.dao.UserProfileDao
import com.smartgiftcalendar.app.data.local.entity.BirthdayEventEntity
import com.smartgiftcalendar.app.data.local.entity.DiscountCode
import com.smartgiftcalendar.app.data.local.entity.Employee
import com.smartgiftcalendar.app.data.local.entity.GiftEntity
import com.smartgiftcalendar.app.data.local.entity.InviteLink
import com.smartgiftcalendar.app.data.local.entity.Order
import com.smartgiftcalendar.app.data.local.entity.Organization
import com.smartgiftcalendar.app.data.local.entity.Person
import com.smartgiftcalendar.app.data.local.entity.Reminder
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.data.local.entity.UserProfileEntity

/** The app's Room database. Created once per process through [getInstance]. */
@Database(
    entities = [
        User::class,
        Person::class,
        Reminder::class,
        Order::class,
        DiscountCode::class,
        Organization::class,
        Employee::class,
        InviteLink::class,
        BirthdayEventEntity::class,
        GiftEntity::class,
        UserProfileEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun personDao(): PersonDao
    abstract fun reminderDao(): ReminderDao
    abstract fun orderDao(): OrderDao
    abstract fun discountCodeDao(): DiscountCodeDao
    abstract fun organizationDao(): OrganizationDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun inviteLinkDao(): InviteLinkDao

    // Clean-architecture tables added in version 2.
    abstract fun birthdayEventDao(): BirthdayEventDao
    abstract fun giftEntityDao(): GiftEntityDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {

        private const val DATABASE_NAME = "smart_gift_calendar.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Adds the birthday, gift-catalogue and profile tables introduced in version 2. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `birthday_events` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                        "`relation` TEXT NOT NULL, `note` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `gift_catalog` (" +
                        "`id` TEXT NOT NULL, `title` TEXT NOT NULL, `price` REAL NOT NULL, " +
                        "`image_url` TEXT NOT NULL, `description` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `user_profiles` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                        "`email` TEXT, `invite_code` TEXT NOT NULL, " +
                        "`joined_with_invite_code` TEXT, `has_invite_discount` INTEGER NOT NULL)"
                )
            }
        }

        /**
         * Consolidates the two gift tables into `gift_catalog` and repoints `orders.gift_id` at it.
         *
         * Rows from the old auto-increment `gifts` table keep their data under a `legacy-<id>` key,
         * so orders placed against the old ids still resolve, and the old table is then dropped.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT OR IGNORE INTO `gift_catalog` " +
                        "(`id`, `title`, `price`, `image_url`, `description`) " +
                        "SELECT 'legacy-' || `id`, `name`, CAST(`price` AS REAL), " +
                        "`image_url`, `description` FROM `gifts`"
                )

                // SQLite cannot retype a foreign-key column, so the table is rebuilt.
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `orders_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `user_id` INTEGER NOT NULL, " +
                        "`person_id` INTEGER, `gift_id` TEXT NOT NULL, `discount_code_id` INTEGER, " +
                        "`final_price` INTEGER NOT NULL, `status` TEXT NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`user_id`) REFERENCES `users`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE , " +
                        "FOREIGN KEY(`person_id`) REFERENCES `persons`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL , " +
                        "FOREIGN KEY(`gift_id`) REFERENCES `gift_catalog`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                        "FOREIGN KEY(`discount_code_id`) REFERENCES `discount_codes`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE SET NULL )"
                )
                db.execSQL(
                    "INSERT INTO `orders_new` " +
                        "(`id`, `user_id`, `person_id`, `gift_id`, `discount_code_id`, " +
                        "`final_price`, `status`, `created_at`) " +
                        "SELECT `id`, `user_id`, `person_id`, 'legacy-' || `gift_id`, " +
                        "`discount_code_id`, `final_price`, `status`, `created_at` FROM `orders`"
                )
                db.execSQL("DROP TABLE `orders`")
                db.execSQL("ALTER TABLE `orders_new` RENAME TO `orders`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_orders_user_id` ON `orders` (`user_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_orders_person_id` ON `orders` (`person_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_orders_gift_id` ON `orders` (`gift_id`)")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_orders_discount_code_id` " +
                        "ON `orders` (`discount_code_id`)"
                )

                // The catalogue now lives only in `gift_catalog`.
                db.execSQL("DROP TABLE `gifts`")
            }
        }

        /**
         * Rebuilds `orders` without the user/person foreign keys so a checkout can store the gift,
         * the recipient name and the paid total directly. Legacy rows are carried over with their
         * related names resolved into free text.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `orders_new` (" +
                        "`id` TEXT NOT NULL, `gift_id` TEXT NOT NULL, `recipient_id` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, `total_price` REAL NOT NULL, " +
                        "`customer_name` TEXT NOT NULL, `created_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "INSERT INTO `orders_new` (`id`, `gift_id`, `recipient_id`, `status`, " +
                        "`total_price`, `customer_name`, `created_at`) " +
                        "SELECT 'legacy-order-' || `orders`.`id`, `orders`.`gift_id`, " +
                        "COALESCE((SELECT `name` FROM `persons` WHERE `id` = `orders`.`person_id`), ''), " +
                        "`orders`.`status`, CAST(`orders`.`final_price` AS REAL), " +
                        "COALESCE((SELECT `name` FROM `users` WHERE `id` = `orders`.`user_id`), ''), " +
                        "`orders`.`created_at` FROM `orders`"
                )
                db.execSQL("DROP TABLE `orders`")
                db.execSQL("ALTER TABLE `orders_new` RENAME TO `orders`")
            }
        }

        /** Returns the shared database, building it on first use. */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(SeedCallback())
                    .build()
                    .also { INSTANCE = it }
            }
        }

        /**
         * Inserts the demo data the first time the database file is created.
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
