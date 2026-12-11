package com.smartgiftcalendar.app

import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.local.AppStateStore
import com.smartgiftcalendar.app.data.model.GiftCategory
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppState
import com.smartgiftcalendar.app.data.repository.DemoData
import com.smartgiftcalendar.app.data.repository.GiftAccessError
import com.smartgiftcalendar.app.data.repository.GiftActionResult
import com.smartgiftcalendar.app.data.repository.GiftActor
import com.smartgiftcalendar.app.data.repository.InMemoryAppRepository
import com.smartgiftcalendar.app.ui.AppDestinations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The seller role flow and its access rules, driven through the same repository the panel uses.
 *
 * Every refusal is checked at the repository layer, so a hidden button cannot be the only guard.
 */
class SellerRoleFlowsTest {

    private val today = LocalDate.of(2026, 1, 1)

    private val sellerA = GiftActor("10", UserRole.SELLER, "فروشنده الف")
    private val sellerB = GiftActor("11", UserRole.SELLER, "فروشنده ب")
    private val normalUser = GiftActor("2", UserRole.USER, "سارا")
    private val company = GiftActor("3", UserRole.COMPANY, "شرکت آفتاب")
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
            "دسته گل",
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
            "نام جعلی",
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
        assertTrue(repository.updateGift(sellerB, giftB.id, "شکلات", "تازه", 1_600_000)
            is GiftActionResult.Success)
        assertTrue(repository.deactivateGift(sellerB, giftB.id) is GiftActionResult.Success)
        assertFalse(repository.state.value.gifts.any { it.id == giftB.id })
        assertTrue(repository.state.value.gifts.any { it.id == giftA.id })
    }

    @Test
    fun userAndCompanyCannotCreateOrEditProductsAndTheAdminCanDeactivateAny() {
        val repository = newRepository()
        val gift = (repository.addGift(
            sellerA,
            "دسته گل",
            "گل تازه",
            2_000_000
        ) as GiftActionResult.Success).gift

        listOf(normalUser, company).forEach { actor ->
            val created = repository.addGift(actor, "محصول", "توضیح", 1000)
            assertEquals(GiftAccessError.NOT_A_SELLER, (created as GiftActionResult.Failure).error)

            val edited = repository.updateGift(actor, gift.id, "محصول", "توضیح", 1000)
            assertEquals(GiftAccessError.NOT_THE_OWNER, (edited as GiftActionResult.Failure).error)
        }

        assertTrue(repository.deactivateGift(admin, gift.id) is GiftActionResult.Success)
        assertFalse(repository.state.value.gifts.any { it.id == gift.id })
    }

    @Test
    fun sellerCannotAdvanceAnOrderOfAnotherSeller() {
        val repository = newRepository()
        val giftA = (repository.addGift(sellerA, "دسته گل", "گل تازه", 2_000_000)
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
    fun everyRoleKeepsItsOwnPanelAndTheSellerRouteIsClosedToTheOthers() {
        assertEquals(
            listOf("seller"),
            AppDestinations.tabsFor(UserRole.SELLER).map { it.route }
        )
        assertEquals("seller", AppDestinations.homeFor(UserRole.SELLER).route)
        assertEquals("dashboard", AppDestinations.homeFor(UserRole.USER).route)
        assertEquals("dashboard", AppDestinations.homeFor(UserRole.ADMIN).route)
        assertEquals("dashboard", AppDestinations.homeFor(UserRole.COMPANY).route)

        UserRole.entries.forEach { role ->
            val expected = role == UserRole.SELLER
            assertEquals(expected, AppDestinations.canOpenSeller(role))
            assertEquals(expected, AppDestinations.isTab(role, "seller"))
        }
        assertEquals(
            listOf("dashboard", "calendar", "shop", "invite"),
            AppDestinations.tabsFor(UserRole.USER).map { it.route }
        )
    }

    @Test
    fun productAndImageSurviveARebuiltRepository() {
        val store = FakeStore()
        val firstRun = newRepository(store)

        val gift = (firstRun.addGift(
            sellerA,
            "ست گل رز",
            "برای سفارش",
            4_000_000,
            GiftCategory.FLOWERS.key,
            "/private/product-images/gift-42.jpg"
        ) as GiftActionResult.Success).gift

        val secondRun = newRepository(store)
        val restored = secondRun.state.value.gifts.single { it.id == gift.id }

        assertEquals("ست گل رز", restored.name)
        assertEquals("/private/product-images/gift-42.jpg", restored.imageUrl)
        assertEquals(sellerA.userId, restored.sellerId)
        assertEquals(sellerA.name, restored.sellerName)
    }

    /** In-memory replacement for the Room store, so the flow runs fast on the JVM. */
    private class FakeStore(var saved: AppState? = null) : AppStateStore {
        override suspend fun load(): AppState? = saved

        override fun save(state: AppState) {
            saved = state
        }
    }
}
