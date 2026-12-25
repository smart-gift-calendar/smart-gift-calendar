package com.smartgiftcalendar.app

import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.local.AppStateStore
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_NAME
import com.smartgiftcalendar.app.data.model.GiftCategory
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppState
import com.smartgiftcalendar.app.data.repository.DemoData
import com.smartgiftcalendar.app.data.repository.GiftActor
import com.smartgiftcalendar.app.data.repository.GiftActionResult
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
 * End-to-end tests for the feature flows that cross more than one screen or one repository call.
 *
 * They run on the JVM without an emulator, so CI can execute them with the normal unit-test task.
 * Each test starts from [DemoData] and drives the same [InMemoryAppRepository] the ViewModels use.
 */
class UserFlowsEndToEndTest {

    private val today = LocalDate.of(2026, 1, 1)

    private val seller = GiftActor("10", UserRole.SELLER, DEMO_SELLER_NAME)
    private val admin = GiftActor("1", UserRole.ADMIN, "مدیر")

    private fun newRepository(store: AppStateStore? = null) = InMemoryAppRepository(
        initialState = DemoData.initialState(today),
        currentDate = { today },
        store = store,
        scope = CoroutineScope(Dispatchers.Unconfined)
    )

    @Test
    fun sellerFlow_listsAFlowerOrdersItAndTracksDelivery() {
        val store = FakeStore()
        val repository = newRepository(store)

        val result = repository.addGift(
            seller,
            name = "دسته گل لاله",
            description = "گل تازه با روبان",
            price = 2_000_000,
            category = GiftCategory.FLOWERS.key
        )
        val listed = (result as GiftActionResult.Success).gift
        assertEquals(DEMO_SELLER_NAME, listed.sellerName)
        assertEquals(seller.userId, listed.sellerId)
        assertEquals(GiftCategory.FLOWERS.key, listed.category)

        // The same gift is now orderable in the shop, including the invite discount.
        val order = repository.placeOrder("سارا", listed.id, "مادر", "FRIEND10")
        assertNotNull(order)
        assertEquals(1_800_000L, order!!.total)

        // The seller advances the order of their own product.
        assertTrue(repository.updateOrderStatus(seller, order.id, OrderStatus.DELIVERED))
        assertEquals(
            OrderStatus.DELIVERED,
            repository.state.value.orders.first { it.id == order.id }.status
        )

        // The listing and the order reached the persistence store.
        assertNotNull(store.saved)
        assertTrue(store.saved!!.gifts.any { it.id == listed.id })
        assertTrue(store.saved!!.orders.any { it.id == order.id })
    }

    @Test
    fun inviteFlow_registersAFriendOnlyOnce() {
        val repository = newRepository()
        val birthdaysBefore = repository.state.value.birthdays.size

        val first = repository.registerThroughInvite("مریم", "GIFT2026", today.plusDays(30))
        val second = repository.registerThroughInvite("مریم", "GIFT2026", today.plusDays(30))

        assertTrue(first)
        assertTrue(second)
        assertEquals(birthdaysBefore + 1, repository.state.value.birthdays.size)
        assertEquals(1, repository.state.value.inviteRegistrations.size)
        assertTrue(repository.state.value.profile.hasInviteDiscount)
    }

    @Test
    fun adminFlow_managesTheCatalogueAndOrderStatus() {
        val repository = newRepository()
        val giftCountBefore = repository.state.value.gifts.size

        val added = (repository.addGift(
            admin,
            name = "گل آفتابگردان",
            description = "دسته گل روشن",
            price = 900_000,
            category = GiftCategory.FLOWERS.key
        ) as GiftActionResult.Success).gift
        assertEquals(giftCountBefore + 1, repository.state.value.gifts.size)

        repository.updateGift(
            admin,
            added.id,
            "گل آفتابگردان ویژه",
            "دسته بزرگ‌تر",
            1_200_000,
            GiftCategory.FLOWERS.key
        )
        assertEquals(
            "گل آفتابگردان ویژه",
            repository.state.value.gifts.first { it.id == added.id }.name
        )

        val order = repository.state.value.orders.first()
        assertTrue(repository.updateOrderStatus(admin, order.id, OrderStatus.PROCESSING))
        assertEquals(
            OrderStatus.PROCESSING,
            repository.state.value.orders.first { it.id == order.id }.status
        )

        repository.deactivateGift(admin, added.id)
        assertFalse(repository.state.value.gifts.any { it.id == added.id })
    }

    @Test
    fun companyFlow_addsAnEmployeeEventAndPlacesAnOrder() {
        val repository = newRepository()

        repository.addCompanyEvent(
            employeeName = "نازنین رضایی",
            type = CompanyEventType.ANNIVERSARY,
            date = today.plusDays(8),
            companyName = "شرکت آفتاب"
        )
        val event = repository.state.value.companyEvents.last()
        assertEquals("نازنین رضایی", event.employeeName)

        val gift = repository.state.value.gifts.first()
        val order = repository.placeCompanyOrder("شرکت آفتاب", gift.id, "نازنین رضایی")

        assertNotNull(order)
        assertEquals("شرکت آفتاب", order!!.customerName)
        assertEquals("نازنین رضایی", order.recipientName)
        assertEquals(OrderStatus.PENDING, order.status)
    }

    @Test
    fun userFlow_addsAndDeletesABirthday() {
        val repository = newRepository()
        repository.addBirthday("رضا", BirthdayRelation.FRIEND, today.plusDays(2), "همکار")
        val added = repository.state.value.birthdays.last()
        assertEquals("رضا", added.name)

        repository.deleteBirthday(added.id)
        assertFalse(repository.state.value.birthdays.any { it.id == added.id })
    }

    @Test
    fun persistenceFlow_restoresSellerListingsAfterRestart() {
        val store = FakeStore()
        val firstRun = newRepository(store)
        firstRun.addGift(
            seller,
            name = "ست گل رز",
            description = "برای سفارش شرکتی",
            price = 4_000_000,
            category = GiftCategory.FLOWERS.key
        )

        val secondRun = newRepository(store)

        assertTrue(secondRun.state.value.gifts.any { it.name == "ست گل رز" })
        assertTrue(secondRun.state.value.gifts.any { it.sellerId == seller.userId })
    }

    @Test
    fun navigationFlow_keepsExactlyThreePanelsAndASharedSellerService() {
        val userTabs = listOf("dashboard", "calendar", "shop", "invite")
        assertEquals(userTabs, AppDestinations.tabsFor(UserRole.USER).map { it.route })
        assertEquals(userTabs, AppDestinations.tabsFor(UserRole.SELLER).map { it.route })
        assertEquals(
            listOf("dashboard", "admin"),
            AppDestinations.tabsFor(UserRole.ADMIN).map { it.route }
        )
        assertEquals(
            listOf("dashboard", "company"),
            AppDestinations.tabsFor(UserRole.COMPANY).map { it.route }
        )
        listOf(UserRole.USER, UserRole.ADMIN, UserRole.COMPANY, UserRole.SELLER).forEach { role ->
            assertEquals("dashboard", AppDestinations.homeFor(role).route)
        }
        assertEquals("shop", AppDestinations.primaryActionFor(UserRole.SELLER).route)
        assertEquals("calendar", AppDestinations.occasionsFor(UserRole.SELLER).route)

        // SELLER keeps its real internal role while using the USER panel shell.
        assertEquals(UserRole.SELLER, seller.role)
        assertFalse(UserRole.SELLER.canAccessAdminPanel())
        assertFalse(UserRole.SELLER.canAccessCompanyPanel())
        assertTrue(UserRole.SELLER.canUseSellerService())
        assertFalse(AppDestinations.isTab(UserRole.SELLER, "seller"))
        assertFalse(AppDestinations.isTab(UserRole.SELLER, "admin"))
        assertFalse(AppDestinations.isTab(UserRole.SELLER, "company"))

        UserRole.entries.forEach { role ->
            assertTrue(AppDestinations.canOpenSeller(role))
            assertFalse(AppDestinations.isTab(role, "seller"))
        }
    }

    @Test
    fun sharedSellerService_givesEveryMainRoleAnOwnedProduct() {
        val repository = newRepository()
        val actors = listOf(
            GiftActor("2", UserRole.USER, "سارا"),
            GiftActor("3", UserRole.COMPANY, "شرکت افرا"),
            admin.copy(sellerService = true)
        )

        actors.forEach { actor ->
            val result = repository.addGift(
                actor,
                name = "محصول ${actor.name}",
                description = "محصول سرویس مشترک",
                price = 1_500,
                category = GiftCategory.OTHER.key
            )
            val gift = (result as GiftActionResult.Success).gift
            assertEquals(actor.userId, gift.sellerId)
            assertEquals(actor.name, gift.sellerName)
        }
    }

    /** In-memory replacement for the Room store, so the flow runs fast on the JVM. */
    private class FakeStore(var saved: AppState? = null) : AppStateStore {
        override suspend fun load(): AppState? = saved

        override fun save(state: AppState) {
            saved = state
        }
    }
}
