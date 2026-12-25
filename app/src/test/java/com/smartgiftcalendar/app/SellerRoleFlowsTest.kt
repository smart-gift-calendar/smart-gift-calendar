package com.smartgiftcalendar.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.local.AppDatabase
import com.smartgiftcalendar.app.data.local.AppStateStore
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.GiftCategory
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppRepositoryFactory
import com.smartgiftcalendar.app.data.repository.AppState
import com.smartgiftcalendar.app.data.repository.DemoData
import com.smartgiftcalendar.app.data.repository.GiftAccessError
import com.smartgiftcalendar.app.data.repository.GiftActionResult
import com.smartgiftcalendar.app.data.repository.GiftActor
import com.smartgiftcalendar.app.data.repository.InMemoryAppRepository
import com.smartgiftcalendar.app.ui.AppDestinations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import com.smartgiftcalendar.app.data.repository.AppRepository

/**
 * The seller role flow and its access rules, driven through the same repository the panel uses.
 *
 * Every refusal is checked at the repository layer, so a hidden button cannot be the only guard.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SellerRoleFlowsTest {

    private val today = LocalDate.of(2026, 1, 1)

    private val sellerA = GiftActor("10", UserRole.SELLER, "فروشنده‌ی نمایشی")
    private val sellerB = GiftActor("11", UserRole.SELLER, "فروشنده‌ی دیگر")
    private val normalUser = GiftActor("2", UserRole.USER, "سارا")
    private val company = GiftActor("3", UserRole.COMPANY, "شرکت افرا")
    private val admin = GiftActor("1", UserRole.ADMIN, "مدیر")

    private fun newRepository(store: AppStateStore? = null) = InMemoryAppRepository(
        initialState = DemoData.initialState(today),
        currentDate = { today },
        store = store,
        scope = CoroutineScope(Dispatchers.Unconfined)
    )

    @Test
    fun sellerProductIsOrderedAndTheStatusAdvances() {
        val repository = newRepository()

        val gift = (repository.addGift(
            sellerA,
            "دسته گل رز",
            "گل تازه",
            3_000_000,
            GiftCategory.FLOWERS.key,
            "/private/gift-1.jpg"
        ) as GiftActionResult.Success).gift

        // The user shop reads the same state, so the product is visible immediately.
        val inShop = repository.state.value.gifts.single { it.id == gift.id }
        assertEquals("/private/gift-1.jpg", inShop.imageUrl)

        val order = repository.placeOrder("سارا", gift.id, "مادر", "FRIEND10")
        assertNotNull(order)

        // The seller sees the order of their product and moves it along.
        val placed = requireNotNull(order)
        val sellerOrders = repository.state.value.orders.filter {
            it.gift.sellerId == sellerA.userId
        }
        assertEquals(listOf(placed.id), sellerOrders.map { it.id })
        assertTrue(repository.updateOrderStatus(sellerA, placed.id, OrderStatus.PROCESSING))

        // The user sees the new status through the same order row.
        assertEquals(
            OrderStatus.PROCESSING,
            repository.state.value.orders.single { it.id == placed.id }.status
        )
    }

    @Test
    fun sellerCannotEditAnotherSellersProduct() {
        val repository = newRepository()
        val giftA = (repository.addGift(
            sellerA,
            "دسته گل رز",
            "گل تازه",
            2_000_000
        ) as GiftActionResult.Success).gift
        val giftB = (repository.addGift(
            sellerB,
            "جعبه شکلات",
            "شکلات تلخ",
            1_500_000
        ) as GiftActionResult.Success).gift

        val editB = repository.updateGift(
            sellerA,
            giftB.id,
            "نام تقلبی",
            "تغییر",
            1
        )
        assertEquals(GiftAccessError.NOT_THE_OWNER, (editB as GiftActionResult.Failure).error)

        val deactivateB = repository.deactivateGift(sellerA, giftB.id)
        assertEquals(
            GiftAccessError.NOT_THE_OWNER,
            (deactivateB as GiftActionResult.Failure).error
        )

        // Neither refused call changed the other seller's row.
        val stored = repository.state.value.gifts.single { it.id == giftB.id }
        assertEquals("جعبه شکلات", stored.name)
        assertEquals(1_500_000L, stored.price)

        // The owner can still edit and deactivate their own product.
        assertTrue(repository.updateGift(sellerB, giftB.id, "شکلات ویژه", "تازه", 1_600_000)
            is GiftActionResult.Success)
        assertTrue(repository.deactivateGift(sellerB, giftB.id) is GiftActionResult.Success)
        assertFalse(repository.state.value.gifts.any { it.id == giftB.id })
        assertTrue(repository.state.value.gifts.any { it.id == giftA.id })
    }

    @Test
    fun everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers() {
        val repository = newRepository()
        val sellerGift = (repository.addGift(
            sellerA,
            "دسته گل رز",
            "گل تازه",
            2_000_000
        ) as GiftActionResult.Success).gift

        listOf(normalUser, company).forEach { actor ->
            val created = repository.addGift(actor, "محصول ${actor.name}", "توضیح", 1000)
            val gift = (created as GiftActionResult.Success).gift
            assertEquals(actor.userId, gift.sellerId)
            assertEquals(actor.name, gift.sellerName)

            val foreignEdit = repository.updateGift(actor, sellerGift.id, "تغییر", "توضیح", 500)
            assertEquals(
                GiftAccessError.NOT_THE_OWNER,
                (foreignEdit as GiftActionResult.Failure).error
            )
            assertTrue(
                repository.updateGift(actor, gift.id, "محصول ویرایش‌شده", "توضیح", 1500)
                    is GiftActionResult.Success
            )
            assertTrue(repository.deactivateGift(actor, gift.id) is GiftActionResult.Success)
        }

        // The admin catalogue path still owns built-in rows, while the admin seller-service path
        // creates an account-owned product and cannot change another account's product.
        val catalogueGift = (repository.addGift(admin, "هدیه کاتالوگ", "توضیح", 3000)
            as GiftActionResult.Success).gift
        assertNull(catalogueGift.sellerId)
        val adminService = admin.copy(sellerService = true)
        val adminProduct = (repository.addGift(adminService, "محصول مدیر", "توضیح", 4000)
            as GiftActionResult.Success).gift
        assertEquals(admin.userId, adminProduct.sellerId)
        assertEquals(admin.name, adminProduct.sellerName)
        val foreignServiceEdit = repository.updateGift(adminService, sellerGift.id, "تغییر", "توضیح", 500)
        assertEquals(
            GiftAccessError.NOT_THE_OWNER,
            (foreignServiceEdit as GiftActionResult.Failure).error
        )

        assertTrue(repository.deactivateGift(admin, sellerGift.id) is GiftActionResult.Success)
        assertFalse(repository.state.value.gifts.any { it.id == sellerGift.id })
    }

    @Test
    fun sellerCannotAdvanceAnOrderOfAnotherSeller() {
        val repository = newRepository()
        val giftA = (repository.addGift(sellerA, "دسته گل رز", "گل تازه", 2_000_000)
            as GiftActionResult.Success).gift
        val order = repository.placeOrder("سارا", giftA.id, "مادر", "")!!

        assertFalse(repository.updateOrderStatus(sellerB, order.id, OrderStatus.DELIVERED))
        assertEquals(
            OrderStatus.PENDING,
            repository.state.value.orders.single { it.id == order.id }.status
        )
        assertTrue(repository.updateOrderStatus(admin, order.id, OrderStatus.DELIVERED))
    }

    @Test
    fun everyRoleUsesThreePanelsAndTheSharedSellerService() {
        val userTabs = listOf("dashboard", "calendar", "shop", "invite")

        // SELLER uses the USER panel shell without becoming a fourth panel.
        assertEquals(userTabs, AppDestinations.tabsFor(UserRole.USER).map { it.route })
        assertEquals(userTabs, AppDestinations.tabsFor(UserRole.SELLER).map { it.route })
        assertEquals(
            AppDestinations.shortcutsFor(UserRole.USER).map { it.route },
            AppDestinations.shortcutsFor(UserRole.SELLER).map { it.route }
        )
        assertEquals("dashboard", AppDestinations.homeFor(UserRole.SELLER).route)
        assertEquals("shop", AppDestinations.primaryActionFor(UserRole.SELLER).route)
        assertEquals("calendar", AppDestinations.occasionsFor(UserRole.SELLER).route)

        assertEquals("dashboard", AppDestinations.homeFor(UserRole.USER).route)
        assertEquals("dashboard", AppDestinations.homeFor(UserRole.ADMIN).route)
        assertEquals("dashboard", AppDestinations.homeFor(UserRole.COMPANY).route)

        // The real role and its panel restrictions stay unchanged.
        assertEquals(UserRole.SELLER, sellerA.role)
        assertFalse(UserRole.SELLER.canAccessAdminPanel())
        assertFalse(UserRole.SELLER.canAccessCompanyPanel())
        assertTrue(UserRole.SELLER.canUseSellerService())
        assertFalse(AppDestinations.isTab(UserRole.SELLER, "admin"))
        assertFalse(AppDestinations.isTab(UserRole.SELLER, "company"))

        // The shared seller service remains reachable from every account menu, never as a tab.
        UserRole.entries.forEach { role ->
            assertTrue(AppDestinations.canOpenSeller(role))
            assertFalse(AppDestinations.isTab(role, "seller"))
        }
    }

    @Test
    fun productAndImageSurviveARebuiltRepository() {
        val store = FakeStore()
        val firstRun = newRepository(store)

        val gift = (firstRun.addGift(
            sellerA,
            "دسته گل رز",
            "برای سفارش",
            4_000_000,
            GiftCategory.FLOWERS.key,
            "/private/product-images/gift-42.jpg"
        ) as GiftActionResult.Success).gift

        val secondRun = newRepository(store)
        val restored = secondRun.state.value.gifts.single { it.id == gift.id }

        assertEquals("دسته گل رز", restored.name)
        assertEquals("/private/product-images/gift-42.jpg", restored.imageUrl)
        assertEquals(sellerA.userId, restored.sellerId)
        assertEquals(sellerA.name, restored.sellerName)
    }

    /** Waits until a repository has finished loading from Room (every account switch reloads). */
    private suspend fun AppRepository.awaitRestored(): AppRepository {
        isRestored.first { it }
        return this
    }

    /**
     * A seller sees only the orders that contain their own product (from any user), never the
     * other users' calendars/profiles, and the separation survives a repository recreation.
     */
    @Test
    fun sellerSeesOnlyOwnProductOrdersAcrossUsersAndDataPersists() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val factory = AppRepositoryFactory(database = db, currentDate = { today })

            // Every account must exist in users first: panel_profile, persons and orders reference
            // users.id, and gifts.seller_id references the seller account. Insert them before any
            // repository loads or saves, and use the row ids Room returns.
            val userId = db.userDao().insert(
                User(
                    name = "کاربر عادی",
                    email = "user-100@smartgift.app",
                    passwordHash = "hash",
                    salt = "salt",
                    role = "user",
                    createdAt = 0
                )
            )
            val sellerId = db.userDao().insert(
                User(
                    name = "فروشنده‌ی نمایشی",
                    email = "seller-200@smartgift.app",
                    passwordHash = "hash",
                    salt = "salt",
                    role = "seller",
                    createdAt = 0
                )
            )
            val otherSellerId = db.userDao().insert(
                User(
                    name = "فروشنده‌ی دیگر",
                    email = "seller-201@smartgift.app",
                    passwordHash = "hash",
                    salt = "salt",
                    role = "seller",
                    createdAt = 0
                )
            )
            val user = SessionUser(id = userId, name = "کاربر عادی", role = UserRole.USER)
            val seller = SessionUser(id = sellerId, name = "فروشنده‌ی نمایشی", role = UserRole.SELLER)
            val otherSeller = SessionUser(id = otherSellerId, name = "فروشنده‌ی دیگر", role = UserRole.SELLER)

            // Touch repos so they exist (each switch refreshes from Room).
            factory.forUser(user)
            val sellerRepo = factory.forUser(seller)
            val otherSellerRepo = factory.forUser(otherSeller)

            val sellerActor = GiftActor(seller.id.toString(), seller.role, seller.name)
            val otherActor = GiftActor(otherSeller.id.toString(), otherSeller.role, otherSeller.name)

            val myGift = (sellerRepo.addGift(sellerActor, "دسته گل رز", "تازه", 1000L, "flowers") as GiftActionResult.Success).gift
            val otherGift = (otherSellerRepo.addGift(otherActor, "جعبه شکلات", "تازه", 2000L, "flowers") as GiftActionResult.Success).gift
            factory.flushAll()

            // User has personal calendar data and places orders for both sellers.
            val userRepo = factory.forUser(user).awaitRestored() // refreshes to see global gifts
            val myGiftId = userRepo.state.value.gifts
                .singleOrNull { it.sellerId == seller.id.toString() && it.name == myGift.name }
                ?.id
                ?: error(
                    "Seller A gift not found in restored user catalogue; gifts=" +
                        userRepo.state.value.gifts.map { "${it.name}|seller=${it.sellerId}|id=${it.id}" }
                )
            val otherGiftId = userRepo.state.value.gifts
                .singleOrNull { it.sellerId == otherSeller.id.toString() && it.name == otherGift.name }
                ?.id
                ?: error(
                    "Seller B gift not found in restored user catalogue; gifts=" +
                        userRepo.state.value.gifts.map { "${it.name}|seller=${it.sellerId}|id=${it.id}" }
                )
            userRepo.addBirthday("مامان", BirthdayRelation.FAMILY, today.plusDays(2), "یادداشت تولد")
            val myOrder = requireNotNull(userRepo.placeOrder("کاربر عادی", myGiftId, "مادر", "")) {
                "Expected order for seller A gift to be placed (giftId=$myGiftId)"
            }
            val otherOrder = requireNotNull(userRepo.placeOrder("کاربر عادی", otherGiftId, "پدر", "")) {
                "Expected order for seller B gift to be placed (giftId=$otherGiftId)"
            }
            assertEquals("مادر", myOrder.recipientName)
            assertEquals("پدر", otherOrder.recipientName)

            factory.flushAll()

            // Seller sees only the order containing their own product. Room owns order row ids, so
            // compare the restored rows and reuse the restored numeric id below.
            val sellerState = factory.forUser(seller).awaitRestored().state.value
            val sellerOrders = sellerState.orders
                .filter { it.gift.sellerId == seller.id.toString() }
            assertEquals(1, sellerOrders.size)
            assertEquals("مادر", sellerOrders.single().recipientName)
            assertTrue(sellerState.orders.none { it.gift.sellerId == otherSeller.id.toString() })
            val visibleOrderId = sellerOrders.single().id
            // Seller must not see the user's calendar/profile personal data.
            assertTrue(sellerState.birthdays.isEmpty())
            assertEquals("فروشنده‌ی نمایشی", sellerState.profile.name)

            // User's own calendar is intact.
            val userState = factory.forUser(user).awaitRestored().state.value
            assertEquals(listOf("مامان"), userState.birthdays.map { it.name })
            val userOrdersByRecipient = userState.orders.associateBy { it.recipientName }
            assertEquals(setOf("مادر", "پدر"), userOrdersByRecipient.keys)
            assertEquals(
                seller.id.toString(),
                userOrdersByRecipient.getValue("مادر").gift.sellerId
            )
            assertEquals(
                otherSeller.id.toString(),
                userOrdersByRecipient.getValue("پدر").gift.sellerId
            )

            // Seller can advance status of the visible (other user's) order.
            assertTrue(
                factory.forUser(seller).awaitRestored()
                    .updateOrderStatus(sellerActor, visibleOrderId, OrderStatus.PROCESSING)
            )
            factory.flushAll()

            // Recreate factory (fresh repositories) - data must persist.
            val factory2 = AppRepositoryFactory(database = db, currentDate = { today })
            val sellerState2 = factory2.forUser(seller).awaitRestored().state.value
            val visible = sellerState2.orders.filter { it.gift.sellerId == seller.id.toString() }
            assertEquals(listOf(visibleOrderId), visible.map { it.id })
            assertEquals(OrderStatus.PROCESSING, visible.single().status)
            assertTrue(sellerState2.birthdays.isEmpty())

            val userState2 = factory2.forUser(user).awaitRestored().state.value
            assertEquals(listOf("مامان"), userState2.birthdays.map { it.name })
            assertEquals(
                OrderStatus.PROCESSING,
                userState2.orders.single { it.gift.sellerId == seller.id.toString() }.status
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun sellerDashboardCountsReflectOnlyOwnRealOrdersAndProducts() {
        val repository = newRepository()

        val ownGift = (repository.addGift(sellerA, "دسته گل رز", "گل تازه", 2_000_000)
            as GiftActionResult.Success).gift
        val otherGift = (repository.addGift(sellerB, "جعبه شکلات", "شکلات تلخ", 1_500_000)
            as GiftActionResult.Success).gift

        val ownPending = repository.placeOrder("سارا", ownGift.id, "مادر", "")!!
        val ownProcessing = repository.placeOrder("سارا", ownGift.id, "پدر", "")!!
        val ownDelivered = repository.placeOrder("سارا", ownGift.id, "دوست", "")!!
        repository.placeOrder("سارا", otherGift.id, "خواهر", "") // belongs to other seller

        assertTrue(repository.updateOrderStatus(sellerA, ownProcessing.id, OrderStatus.PROCESSING))
        assertTrue(repository.updateOrderStatus(sellerA, ownDelivered.id, OrderStatus.DELIVERED))

        val myProducts = repository.state.value.gifts.filter { it.sellerId == sellerA.userId }
        val myOrders = repository.state.value.orders.filter { it.gift.sellerId == sellerA.userId }

        assertEquals(1, myProducts.size)
        assertEquals(3, myOrders.size)
        assertEquals(1, myOrders.count { it.status == OrderStatus.PENDING })
        assertEquals(1, myOrders.count { it.status == OrderStatus.PROCESSING })
        assertEquals(1, myOrders.count { it.status == OrderStatus.DELIVERED })
        assertTrue(myOrders.none { it.gift.sellerId == sellerB.userId })
        assertEquals(ownPending.id, myOrders.single { it.status == OrderStatus.PENDING }.id)
    }

    /** In-memory replacement for the Room store, so the flow runs fast on the JVM. */
    private class FakeStore(var saved: AppState? = null) : AppStateStore {
        override suspend fun load(): AppState? = saved

        override fun save(state: AppState) {
            saved = state
        }
    }
}
