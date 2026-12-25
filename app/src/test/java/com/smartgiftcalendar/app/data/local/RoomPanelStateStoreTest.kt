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
import com.smartgiftcalendar.app.data.repository.DemoData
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
    private var ownerId: Long = 0

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // A fresh in-memory database uses the current schema and does not touch the app's file.
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        // The panel store needs one local account to own birthdays and orders.
        ownerId = runBlocking {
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
                state.orders.map {
                    it.copy(id = "", gift = it.gift.copy(id = ""), ownerId = ownerId.toString())
                }.toSet(),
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
    fun seedStateIsStoredOnceAndReusedWithoutDuplicateSharedRows() {
        runBlocking {
            val firstId = insertUser("seed-a@smartgift.app", "user")
            val secondId = insertUser("seed-b@smartgift.app", "user")
            val seed = DemoData.accountState("اول", "A1", today)
            val firstStore = RoomPanelStateStore(
                database = database,
                ownerId = firstId,
                initialProfile = seed.profile,
                seedState = seed,
                clock = { 1_700_000_000_000L }
            )

            val firstLoad = requireNotNull(firstStore.load())
            assertEquals(seed.gifts.map { it.name }.toSet(), firstLoad.gifts.map { it.name }.toSet())
            assertEquals(
                seed.discountCodes.map { it.code }.toSet(),
                firstLoad.discountCodes.map { it.code }.toSet()
            )

            // Another account uses the same rows; fresh UUIDs in its seed must not add copies.
            val secondSeed = DemoData.accountState("دوم", "B1", today)
            val secondStore = RoomPanelStateStore(
                database = database,
                ownerId = secondId,
                initialProfile = secondSeed.profile,
                seedState = secondSeed,
                clock = { 1_700_000_000_000L }
            )
            val secondLoad = requireNotNull(secondStore.load())
            assertEquals(seed.gifts.size, secondLoad.gifts.size)
            assertEquals(seed.discountCodes.size, secondLoad.discountCodes.size)

            // Saving again reconciles by content/code and keeps one row per shared item.
            firstStore.save(firstLoad.copy(gifts = DemoData.accountState("اول", "A1", today).gifts))
            secondStore.save(secondLoad.copy(profile = secondSeed.profile))
            firstStore.flush()
            secondStore.flush()

            assertEquals(seed.gifts.size, database.giftDao().getAll().size)
            assertEquals(seed.discountCodes.size, database.discountCodeDao().getAll().size)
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

            // The catalogue is shared, so each seller's own slice is filtered by sellerId.
            val ownA = loadedA?.gifts?.filter { it.sellerId == sellerAId.toString() }
            assertEquals(listOf("گل رز"), ownA?.map { it.name })
            assertEquals(listOf(sellerAId.toString()), ownA?.map { it.sellerId })
            assertEquals(setOf("گل رز", "شکلات"), loadedB?.gifts?.map { it.name }?.toSet())

            // Seller B's stale save must leave seller A's active row untouched in the database.
            val rowA = database.giftDao().getAll().single { it.name == "گل رز" }
            assertTrue(rowA.active)
            assertEquals(sellerAId, rowA.sellerId)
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
            val customerId = insertUser("customer-history@smartgift.app", "user")
            val adminId = insertUser("admin-deactivate@smartgift.app", "admin")
            val customerStore = storeFor(ownerId = customerId, name = "سارا")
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

            // The customer account places the order, so the order row belongs to that account.
            customerStore.save(
                AppState(
                    profile = UserProfile("سارا", "C1"),
                    gifts = listOf(gift, orderedGift),
                    orders = listOf(
                        Order(
                            id = "customer-order",
                            customerName = "سارا",
                            gift = orderedGift,
                            recipientName = "مادر",
                            createdAt = today.minusDays(1),
                            status = OrderStatus.DELIVERED
                        )
                    )
                )
            )
            customerStore.flush()

            // The admin reads every order and removes both gifts from the catalogue. The order keeps
            // its own owner and its real Room row id, so the admin save updates nothing else.
            val adminLoaded = requireNotNull(adminStore.load()) {
                "Admin store expected the saved catalogue and order"
            }
            assertEquals(listOf("محصول سفارش‌شده"), adminLoaded.orders.map { it.gift.name })
            adminStore.save(adminLoaded.copy(gifts = emptyList()))
            adminStore.flush()

            val loaded = storeFor(ownerId = adminId, isAdmin = true, name = "ادمین").load()
            assertTrue(loaded?.gifts.orEmpty().isEmpty())
            assertEquals(1, loaded?.orders?.size)
            assertEquals("محصول سفارش‌شده", loaded?.orders?.single()?.gift?.name)
            assertEquals(OrderStatus.DELIVERED, loaded?.orders?.single()?.status)

            // Order history stays owned by the customer and is never duplicated.
            val orderRows = database.orderDao().getAll()
            assertEquals(1, orderRows.size)
            assertEquals(customerId, orderRows.single().ownerId)

            val rows = database.giftDao().getAll()
            val removed = rows.single { it.name == "محصول ادمین" }
            val archived = rows.single { it.name == "محصول سفارش‌شده" }
            assertTrue(!removed.active)
            // The archive loop exempts orderGiftKeys, but storeGift already wrote active = false
            // for the gift that appears only in the order history.
            assertTrue(!archived.active)
        }
    }

    @Test
    fun legacyImportNormalizesOrderOwnerAndDoesNotDuplicateForAnotherAccount() = runBlocking {
        val legacyGift = Gift(
            id = "legacy-gift",
            name = "هدیه قدیمی",
            description = "نمونه",
            price = 1_200,
            category = "flowers",
            sellerName = "فروشنده قدیمی"
        )
        val legacyOrder = Order(
            id = "legacy-order",
            customerName = "سارا",
            gift = legacyGift,
            recipientName = "مادر",
            createdAt = today,
            status = OrderStatus.PENDING,
            ownerId = null
        )
        val legacyState = AppState(
            profile = UserProfile("کاربر قدیمی", "LEGACY1"),
            gifts = listOf(legacyGift),
            orders = listOf(legacyOrder)
        )
        val legacyStore = object : AppStateStore {
            override suspend fun load(): AppState = legacyState
            override fun save(state: AppState) = Unit
        }

        val oldestStore = RoomPanelStateStore(
            database = database,
            ownerId = ownerId,
            initialProfile = state.profile,
            legacyStore = legacyStore,
            clock = { 1_700_000_000_000L }
        )
        val firstLoad = requireNotNull(oldestStore.load())

        assertEquals(ownerId.toString(), firstLoad.orders.single().ownerId)
        assertEquals("مادر", firstLoad.orders.single().recipientName)
        val rows = database.orderDao().getAll()
        assertEquals(1, rows.size)
        assertEquals(ownerId, rows.single().ownerId)

        val secondId = insertUser("second-legacy@smartgift.app", "user")
        val secondStore = RoomPanelStateStore(
            database = database,
            ownerId = secondId,
            initialProfile = UserProfile("کاربر دوم", "SECOND1"),
            legacyStore = legacyStore,
            clock = { 1_700_000_000_000L }
        )
        val secondLoad = requireNotNull(secondStore.load())

        assertTrue(secondLoad.orders.isEmpty())
        assertTrue(secondLoad.birthdays.isEmpty())
        assertEquals(1, database.orderDao().getAll().size)
    }

    @Test
    fun legacyImportPersistsOrdersForTheOldestAdminAndIsIdempotent() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val adminDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            // The real app seeds the admin first, so the oldest account is the ADMIN.
            val adminId = adminDatabase.userDao().insert(
                User(
                    name = "admin",
                    email = "admin@smartgift.app",
                    passwordHash = "hash",
                    salt = "salt",
                    role = "admin",
                    createdAt = 1
                )
            )
            adminDatabase.userDao().insert(
                User(
                    name = "newer",
                    email = "newer@smartgift.app",
                    passwordHash = "hash",
                    salt = "salt",
                    role = "user",
                    createdAt = 2
                )
            )

            val legacyGift = Gift(
                id = "legacy-admin-gift",
                name = "هدیه قدیمی ادمین",
                description = "نمونه",
                price = 2_500,
                category = "flowers",
                sellerName = "فروشنده قدیمی"
            )
            val legacyOrders = listOf(
                Order(
                    id = "legacy-admin-order-1",
                    customerName = "سارا",
                    gift = legacyGift,
                    recipientName = "مادر",
                    createdAt = today,
                    status = OrderStatus.PENDING,
                    ownerId = null
                ),
                Order(
                    id = "legacy-admin-order-2",
                    customerName = "شرکت آفتاب",
                    gift = legacyGift,
                    recipientName = "نازنین",
                    discountPercent = 10,
                    createdAt = today.minusDays(1),
                    status = OrderStatus.DELIVERED,
                    ownerId = null
                )
            )
            val legacyState = AppState(
                profile = UserProfile("ادمین قدیمی", "LEGACY-ADMIN"),
                gifts = listOf(legacyGift),
                orders = legacyOrders
            )
            val legacyStore = object : AppStateStore {
                override suspend fun load(): AppState = legacyState
                override fun save(state: AppState) = Unit
            }

            fun adminStore() = RoomPanelStateStore(
                database = adminDatabase,
                ownerId = adminId,
                initialProfile = UserProfile("ادمین", "ADMIN1"),
                isAdmin = true,
                legacyStore = legacyStore,
                clock = { 1_700_000_000_000L }
            )

            val firstStore = adminStore()
            val firstLoad = requireNotNull(firstStore.load())

            // Room owns the numeric order ids and assigns every legacy order to the oldest account.
            assertEquals(2, firstLoad.orders.size)
            assertTrue(firstLoad.orders.all { it.ownerId == adminId.toString() })
            assertTrue(firstLoad.orders.all { it.id.toLongOrNull() != null })
            val rows = adminDatabase.orderDao().getAll()
            assertEquals(2, rows.size)
            assertTrue(rows.all { it.ownerId == adminId })
            assertEquals(setOf("مادر", "نازنین"), rows.map { it.recipientName }.toSet())

            // A fresh store loads the persisted Room rows instead of importing them a second time.
            val reloaded = requireNotNull(adminStore().load())
            assertEquals(
                rows.map { it.id.toString() }.toSet(),
                reloaded.orders.map { it.id }.toSet()
            )
            assertEquals(2, adminDatabase.orderDao().getAll().size)

            // The normal admin save path can advance the imported order without duplicating it.
            val pending = reloaded.orders.single { it.status == OrderStatus.PENDING }
            firstStore.save(
                reloaded.copy(
                    orders = reloaded.orders.map { order ->
                        if (order.id == pending.id) order.copy(status = OrderStatus.SHIPPED) else order
                    }
                )
            )
            firstStore.flush()

            assertEquals(2, adminDatabase.orderDao().getAll().size)
            val afterSave = requireNotNull(adminStore().load())
            assertEquals(
                OrderStatus.SHIPPED,
                afterSave.orders.single { it.id == pending.id }.status
            )
        } finally {
            adminDatabase.close()
        }
    }

    @Test
    fun saveFailureIsReportedInsteadOfBeingSwallowed() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val brokenDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val brokenStore = RoomPanelStateStore(
            database = brokenDatabase,
            ownerId = ownerId,
            initialProfile = state.profile,
            clock = { 1_700_000_000_000L }
        )
        brokenDatabase.close()

        brokenStore.save(state)
        brokenStore.flush()

        val failure = brokenStore.persistenceState.value as PersistenceState.Failed
        assertEquals(PersistenceOperation.SAVE, failure.operation)
    }

    @Test
    fun newerSuccessfulSaveIsNotOverriddenByOlderFailure() = runBlocking {
        val adminId = insertUser("admin-save-order@smartgift.app", "admin")
        val adminStore = storeFor(ownerId = adminId, isAdmin = true, name = "ادمین")
        val invalid = AppState(
            profile = UserProfile("نامعتبر", "BAD"),
            gifts = listOf(
                Gift(
                    id = "bad-gift",
                    name = "هدیه نامعتبر",
                    description = "ناموجود",
                    price = 100,
                    category = "general",
                    sellerId = "999999999"
                )
            )
        )
        val valid = AppState(
            profile = UserProfile("معتبر", "OK"),
            gifts = listOf(
                Gift(
                    id = "ok-gift",
                    name = "هدیه معتبر",
                    description = "موجود",
                    price = 200,
                    category = "general"
                )
            )
        )

        adminStore.save(invalid)
        adminStore.save(valid)
        adminStore.flush()

        assertEquals(PersistenceState.Saved, adminStore.persistenceState.value)
        val loaded = requireNotNull(
            storeFor(ownerId = adminId, isAdmin = true, name = "ادمین").load()
        )
        assertEquals("معتبر", loaded.profile.name)
        assertEquals(listOf("هدیه معتبر"), loaded.gifts.map { it.name })
    }

    @Test
    fun failedNewerSaveIsVisibleAfterOlderQueuedSave() = runBlocking {
        val adminId = insertUser("admin-fail-order@smartgift.app", "admin")
        val adminStore = storeFor(ownerId = adminId, isAdmin = true, name = "ادمین")
        val valid = AppState(
            profile = UserProfile("معتبر", "OK"),
            gifts = listOf(
                Gift(
                    id = "ok-gift",
                    name = "هدیه معتبر",
                    description = "موجود",
                    price = 200,
                    category = "general"
                )
            )
        )
        val invalid = AppState(
            profile = UserProfile("نامعتبر", "BAD"),
            gifts = listOf(
                Gift(
                    id = "bad-gift",
                    name = "هدیه نامعتبر",
                    description = "ناموجود",
                    price = 100,
                    category = "general",
                    sellerId = "999999999"
                )
            )
        )

        adminStore.save(valid)
        adminStore.save(invalid)
        adminStore.flush()

        val failure = adminStore.persistenceState.value as PersistenceState.Failed
        assertEquals(PersistenceOperation.SAVE, failure.operation)
        val loaded = requireNotNull(
            storeFor(ownerId = adminId, isAdmin = true, name = "ادمین").load()
        )
        assertEquals("معتبر", loaded.profile.name)
        assertEquals(listOf("هدیه معتبر"), loaded.gifts.map { it.name })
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
