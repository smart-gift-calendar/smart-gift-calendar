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

    @Test
    fun sellerSaveDoesNotDeactivateAnotherSellersActiveProduct() {
        runBlocking {
            val sellerAId = insertUser("seller-a@smartgift.app", "seller")
            val sellerBId = insertUser("seller-b@smartgift.app", "seller")
            val sellerAStore = storeFor(ownerId = sellerAId, sellerId = sellerAId, name = "فروشنده الف")
            val sellerBStore = storeFor(ownerId = sellerBId, sellerId = sellerBId, name = "فروشنده ب")

            val sellerAGift = Gift(
                id = "seller-a-gift",
                name = "گل رز",
                description = "تازه",
                price = 1000,
                category = "flowers",
                sellerName = "فروشنده الف",
                sellerId = sellerAId.toString()
            )
            val sellerBGift = Gift(
                id = "seller-b-gift",
                name = "شکلات",
                description = "تلخ",
                price = 2000,
                category = "sweets",
                sellerName = "فروشنده ب",
                sellerId = sellerBId.toString()
            )

            sellerAStore.save(AppState(profile = UserProfile("فروشنده الف", "A1"), gifts = listOf(sellerAGift)))
            sellerAStore.flush()

            // Seller B has a stale snapshot (does not include A's gift) and saves its own product.
            sellerBStore.save(AppState(profile = UserProfile("فروشنده ب", "B1"), gifts = listOf(sellerBGift)))
            sellerBStore.flush()

            val loadedA = storeFor(ownerId = sellerAId, sellerId = sellerAId, name = "فروشنده الف").load()
            val loadedB = storeFor(ownerId = sellerBId, sellerId = sellerBId, name = "فروشنده ب").load()

            assertEquals(listOf("گل رز"), loadedA?.gifts?.map { it.name })
            assertEquals(listOf(sellerAId.toString()), loadedA?.gifts?.map { it.sellerId })
            assertEquals(setOf("گل رز", "شکلات"), loadedB?.gifts?.map { it.name }?.toSet())
        }
    }

    @Test
    fun staleOrderSnapshotDoesNotDeactivateAnotherSellersActiveProduct() {
        runBlocking {
            val sellerAId = insertUser("seller-a2@smartgift.app", "seller")
            val sellerBId = insertUser("seller-b2@smartgift.app", "seller")
            val sellerAStore = storeFor(ownerId = sellerAId, sellerId = sellerAId, name = "فروشنده الف")
            val sellerBStore = storeFor(ownerId = sellerBId, sellerId = sellerBId, name = "فروشنده ب")

            val sellerAGift = Gift(
                id = "seller-a-gift-2",
                name = "گل رز",
                description = "تازه",
                price = 1000,
                category = "flowers",
                sellerName = "فروشنده الف",
                sellerId = sellerAId.toString()
            )
            sellerAStore.save(AppState(profile = UserProfile("فروشنده الف", "A2"), gifts = listOf(sellerAGift)))
            sellerAStore.flush()

            // Stale seller-B snapshot references A's gift in an order but omits it from catalogue.
            val staleOrder = Order(
                id = "stale-order",
                customerName = "خریدار",
                gift = sellerAGift,
                recipientName = "گیرنده",
                createdAt = today,
                status = OrderStatus.PENDING
            )
            sellerBStore.save(
                AppState(
                    profile = UserProfile("فروشنده ب", "B2"),
                    gifts = emptyList(),
                    orders = listOf(staleOrder)
                )
            )
            sellerBStore.flush()

            val loadedA = storeFor(ownerId = sellerAId, sellerId = sellerAId, name = "فروشنده الف").load()
            val activeRows = database.giftDao().getAll().filter { it.active }

            assertEquals(listOf("گل رز"), loadedA?.gifts?.map { it.name })
            assertTrue(activeRows.any { it.name == "گل رز" && it.sellerId == sellerAId })
        }
    }

    @Test
    fun sellerSaveDoesNotDeactivateNullSellerPublicProduct() {
        runBlocking {
            val adminId = insertUser("admin-public@smartgift.app", "admin")
            val sellerId = insertUser("seller-public@smartgift.app", "seller")
            val adminStore = storeFor(ownerId = adminId, isAdmin = true, name = "ادمین")
            val sellerStore = storeFor(ownerId = sellerId, sellerId = sellerId, name = "فروشنده")

            val publicGift = Gift(
                id = "public-gift",
                name = "هدیه عمومی",
                description = "نمونه",
                price = 500,
                category = "general",
                sellerName = "Smart Gift Calendar",
                sellerId = null
            )
            adminStore.save(AppState(profile = UserProfile("ادمین", "ADMIN1"), gifts = listOf(publicGift)))
            adminStore.flush()

            // Seller stale snapshot does not include the public gift.
            sellerStore.save(AppState(profile = UserProfile("فروشنده", "S1"), gifts = emptyList()))
            sellerStore.flush()

            val loadedAdmin = storeFor(ownerId = adminId, isAdmin = true, name = "ادمین").load()
            assertEquals(listOf("هدیه عمومی"), loadedAdmin?.gifts?.map { it.name })
            assertEquals(listOf(null), loadedAdmin?.gifts?.map { it.sellerId })
        }
    }

    @Test
    fun adminCanDeactivateProductAndOrderHistoryRemainsReadable() {
        runBlocking {
            val adminId = insertUser("admin-deactivate@smartgift.app", "admin")
            val adminStore = storeFor(ownerId = adminId, isAdmin = true, name = "ادمین")

            val gift = Gift(
                id = "admin-gift",
                name = "محصول ادمین",
                description = "قابل حذف",
                price = 700,
                category = "general",
                sellerName = "Smart Gift Calendar",
                sellerId = null
            )
            val orderedGift = Gift(
                id = "ordered-gift",
                name = "محصول سفارش‌شده",
                description = "دارای سابقه",
                price = 900,
                category = "general",
                sellerName = "Smart Gift Calendar",
                sellerId = null
            )
            val order = Order(
                id = "order-history",
                customerName = "سارا",
                gift = orderedGift,
                recipientName = "مادر",
                createdAt = today.minusDays(1),
                status = OrderStatus.DELIVERED
            )

            adminStore.save(
                AppState(
                    profile = UserProfile("ادمین", "ADMIN2"),
                    gifts = listOf(gift, orderedGift),
                    orders = listOf(order)
                )
            )
            adminStore.flush()

            // Admin removes gift from catalogue; ordered gift remains only in order history.
            adminStore.save(
                AppState(
                    profile = UserProfile("ادمین", "ADMIN2"),
                    gifts = emptyList(),
                    orders = listOf(order)
                )
            )
            adminStore.flush()

            val loaded = storeFor(ownerId = adminId, isAdmin = true, name = "ادمین").load()
            assertTrue(loaded?.gifts.orEmpty().isEmpty())
            assertEquals(1, loaded?.orders?.size)
            assertEquals("محصول سفارش‌شده", loaded?.orders?.single()?.gift?.name)

            val rows = database.giftDao().getAll()
            val removed = rows.single { it.name == "محصول ادمین" }
            val archived = rows.single { it.name == "محصول سفارش‌شده" }
            assertTrue(!removed.active)
            assertTrue(!archived.active)
        }
    }

    private suspend fun insertUser(email: String, role: String): Long {
        return database.userDao().insert(
            User(
                name = email.substringBefore("@"),
                email = email,
                passwordHash = "hash",
                salt = "salt",
                role = role,
                createdAt = 0
            )
        )
    }

    private fun storeFor(
        ownerId: Long,
        name: String,
        isAdmin: Boolean = false,
        sellerId: Long? = null
    ): RoomPanelStateStore {
        return RoomPanelStateStore(
            database = database,
            ownerId = ownerId,
            initialProfile = UserProfile(name = name, inviteCode = "CODE$ownerId"),
            isAdmin = isAdmin,
            sellerId = sellerId,
            clock = { 1_700_000_000_000L }
        )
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
