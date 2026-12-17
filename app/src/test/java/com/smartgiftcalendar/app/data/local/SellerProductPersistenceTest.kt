package com.smartgiftcalendar.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.UserProfile
import com.smartgiftcalendar.app.data.repository.AppState
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Saves a seller product through [RoomPanelStateStore] and reads it back.
 *
 * The check covers the `seller_id` column and the photo path in `image_url`, so a restart of the
 * app keeps both the owner and the JPEG path the seller form stored. The store is owner-scoped
 * (per-user isolation) while the catalogue itself stays global.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SellerProductPersistenceTest {

    private lateinit var database: AppDatabase
    private lateinit var store: RoomPanelStateStore

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        runBlocking {
            database.userDao().insert(
                User(
                    name = "فروشنده‌ی نمایشی",
                    email = "seller@smartgift.app",
                    passwordHash = "hash",
                    salt = "salt",
                    role = "seller",
                    createdAt = 0
                )
            )
        }
        val sellerId = runBlocking { database.userDao().firstId() }!!
        store = RoomPanelStateStore(
            database = database,
            ownerId = sellerId,
            initialProfile = UserProfile(name = "فروشنده‌ی نمایشی", inviteCode = "GIFT$sellerId"),
            sellerId = sellerId,
            clock = { 1_700_000_000_000L }
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun productAndItsPhotoPathComeBackWithTheOwner() {
        val sellerId = runBlocking { database.userDao().firstId() }!!
        val gift = Gift(
            id = "seller-gift",
            name = "دسته گل رز",
            description = "گل تازه",
            price = 3_000_000,
            category = "flowers",
            sellerName = "فروشنده‌ی نمایشی",
            imageUrl = "/data/user/0/com.smartgiftcalendar.app/files/product-images/gift-1.jpg",
            sellerId = sellerId.toString()
        )
        val state = AppState(
            profile = UserProfile(name = "فروشنده‌ی نمایشی", inviteCode = "GIFT$sellerId"),
            gifts = listOf(gift)
        )

        runBlocking {
            store.save(state)
            val loaded = awaitSavedState("فروشنده‌ی نمایشی")
            val restored = loaded.gifts.single()

            assertEquals(gift.name, restored.name)
            assertEquals(gift.price, restored.price)
            assertEquals(gift.imageUrl, restored.imageUrl)
            assertEquals(gift.sellerId, restored.sellerId)
            assertEquals(gift.sellerName, restored.sellerName)
        }
    }

    private suspend fun awaitSavedState(profileName: String): AppState {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            val loaded = store.load()
            if (loaded != null && loaded.profile.name == profileName && loaded.gifts.isNotEmpty()) return loaded
            delay(20)
        }
        throw AssertionError("RoomPanelStateStore did not save the state within 5 seconds")
    }
}
