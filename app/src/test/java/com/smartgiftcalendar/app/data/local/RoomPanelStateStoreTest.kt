package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.smartgiftcalendar.app.data.local.entity.User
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Saves a complete panel snapshot through [RoomPanelStateStore] and reads it back from Room.
 *
 * The test uses a real in-memory Room database through Robolectric, so the production mappers,
 * transaction and async writer all run. It also checks the archive rule: a gift removed from the
 * catalogue disappears from the shop but stays in the `gifts` table for the orders that used it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomPanelStateStoreTest {

    private val today = LocalDate.of(2026, 12, 10)

    private val flowers = Gift(
        id = "gift-flowers",
        name = "دسته گل رز",
        description = "گل تازه فصلی",
        price = 3_500_000,
        category = "flowers",
        sellerName = "گل‌فروشی سارا"
    )

    private val watch = Gift(
        id = "gift-watch",
        name = "ساعت هوشمند",
        description = "ساعت ورزشی",
        price = 12_000_000,
        category = "electronics"
    )

    private val state = AppState(
        profile = UserProfile(
            name = "کاربر ذخیره‌شده",
            inviteCode = "SAVE2026",
            hasInviteDiscount = true
        ),
        birthdays = listOf(
            BirthdayEntry(
                id = "birthday-mother",
                name = "مادر",
                relation = BirthdayRelation.FAMILY,
                date = today.plusDays(3),
                note = "گل رز"
            ),
            BirthdayEntry(
                id = "birthday-friend",
                name = "سارا",
                relation = BirthdayRelation.FRIEND,
                date = today.plusDays(8),
                note = "قهوه"
            )
        ),
        // The watch is no longer in the catalogue, but an old order still points to it.
        gifts = listOf(flowers),
        orders = listOf(
            Order(
                id = "order-flowers",
                customerName = "سارا",
                gift = flowers,
                recipientName = "مادر",
                discountPercent = 10,
                createdAt = today.minusDays(1),
                status = OrderStatus.PROCESSING
            ),
            Order(
                id = "order-watch",
                customerName = "شرکت آفتاب",
                gift = watch,
                recipientName = "نازنین",
                createdAt = today.minusDays(2),
                status = OrderStatus.SHIPPED
            )
        ),
        discountCodes = listOf(
            DiscountCode(
                code = "SAVE10",
                percent = 10,
                createdBy = "مدیر",
                active = true,
                expiryDate = today.plusMonths(2)
            )
        ),
        companyEvents = listOf(
            CompanyEvent(
                id = "event-1",
                employeeName = "نازنین رضایی",
                type = CompanyEventType.ANNIVERSARY,
                date = today.plusDays(5),
                companyName = "شرکت آفتاب"
            )
        ),
        inviteRegistrations = listOf(
            InviteRegistration(name = "مریم", code = "SAVE2026")
        )
    )

    private lateinit var database: AppDatabase
    private lateinit var store: RoomPanelStateStore

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // A fresh in-memory database uses the current schema and does not touch the app's file.
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        // The panel store needs one local account to own birthdays and orders.
        val ownerId = runBlocking {
            database.userDao().insert(
                User(
                    name = "owner",
                    email = "owner@smartgift.app",
                    passwordHash = "hash",
                    salt = "salt",
                    role = "user",
                    createdAt = 0
                )
            )
        }
        store = RoomPanelStateStore(
            database = database,
            ownerId = ownerId,
            initialProfile = state.profile,
            clock = { 1_700_000_000_000L }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun savedStateComesBackWithEveryPanelAndTheArchivedGift() {
        runBlocking {
            store.save(state)

            val loaded = awaitSavedState(profileName = state.profile.name)

            // Profile, calendar and active catalogue.
            assertEquals(state.profile, loaded.profile)
            assertEquals(
                state.birthdays.map { it.copy(id = "") }.toSet(),
                loaded.birthdays.map { it.copy(id = "") }.toSet()
            )
            assertEquals(
                state.gifts.map { it.copy(id = "") },
                loaded.gifts.map { it.copy(id = "") }
            )
            assertNull(loaded.gifts.firstOrNull { it.name == watch.name })

            // The archived gift leaves the shop but stays in Room for its old order.
            val archivedRows = database.giftDao().getAll().filter { !it.active }
            assertEquals(1, archivedRows.size)
            val archivedRow = archivedRows.single()
            assertEquals(watch.name, archivedRow.name)
            assertEquals(watch.description, archivedRow.description)
            assertEquals(watch.price, archivedRow.price)
            assertEquals(watch.category, archivedRow.category)
            assertEquals(watch.sellerName, archivedRow.sellerName)

            assertEquals(
                state.orders.map { it.copy(id = "", gift = it.gift.copy(id = "")) }.toSet(),
                loaded.orders.map { it.copy(id = "", gift = it.gift.copy(id = "")) }.toSet()
            )
            val archivedOrder = loaded.orders.single { it.gift.name == watch.name }
            assertEquals("نازنین", archivedOrder.recipientName)
            assertEquals(watch.price, archivedOrder.total)

            // The remaining panels.
            assertEquals(state.discountCodes, loaded.discountCodes)
            assertEquals(
                state.companyEvents.map { it.copy(id = "") }.toSet(),
                loaded.companyEvents.map { it.copy(id = "") }.toSet()
            )
            assertEquals(state.inviteRegistrations, loaded.inviteRegistrations)
            assertTrue(loaded.profile.hasInviteDiscount)
        }
    }

    /**
     * [RoomPanelStateStore.save] writes on its own thread, so read until the new profile appears.
     * A fresh database returns null before the first save, which makes the wait unambiguous.
     */
    private suspend fun awaitSavedState(profileName: String): AppState {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            val loaded = store.load()
            if (loaded != null && loaded.profile.name == profileName) return loaded
            delay(20)
        }
        throw AssertionError("RoomPanelStateStore did not save the state within 5 seconds")
    }
}
