package com.smartgiftcalendar.app.data

import com.smartgiftcalendar.app.data.local.AppStateStore
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.UserProfile
import com.smartgiftcalendar.app.data.repository.AppState
import com.smartgiftcalendar.app.data.repository.DemoData
import com.smartgiftcalendar.app.data.repository.InMemoryAppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AppRepositoryTest {

    private val today = LocalDate.of(2026, 1, 1)

    private fun repository() = InMemoryAppRepository(
        initialState = DemoData.initialState(today),
        currentDate = { today }
    )

    @Test
    fun validCodeReducesTheOrderTotal() {
        val repository = repository()
        val gift = repository.state.value.gifts.first()

        val order = repository.placeOrder("سارا", gift.id, "مادر", "FRIEND10")

        assertNotNull(order)
        assertEquals(gift.price * 90 / 100, order!!.total)
        assertEquals(10, order.discountPercent)
        assertEquals(repository.state.value.orders.size, 2)
    }

    @Test
    fun unknownCodeChargesTheFullPrice() {
        val repository = repository()
        val gift = repository.state.value.gifts.first()

        val order = repository.placeOrder("سارا", gift.id, "مادر", "NO-SUCH-CODE")

        assertNotNull(order)
        assertEquals(gift.price, order!!.total)
        assertEquals(0, order.discountPercent)
    }

    @Test
    fun expiredCodeIsIgnored() {
        val repository = repository()
        val gift = repository.state.value.gifts.first()
        repository.addDiscountCode("OLD5", 5, today.minusDays(1))

        val order = repository.placeOrder("سارا", gift.id, "مادر", "OLD5")

        assertNotNull(order)
        assertEquals(gift.price, order!!.total)
    }

    @Test
    fun inviteRegistersTheFriendAndEnablesTheDiscount() {
        val repository = repository()
        val before = repository.state.value.birthdays.size

        val registered = repository.registerThroughInvite(
            name = "مریم",
            inviteCode = " gift2026 ",
            birthday = today.plusDays(30)
        )

        assertTrue(registered)
        assertEquals(before + 1, repository.state.value.birthdays.size)
        assertTrue(repository.state.value.profile.hasInviteDiscount)
        assertEquals(1, repository.state.value.inviteRegistrations.size)
    }

    @Test
    fun wrongInviteCodeAddsNothing() {
        val repository = repository()
        val before = repository.state.value.birthdays.size

        val registered = repository.registerThroughInvite("مریم", "WRONG", today)

        assertFalse(registered)
        assertEquals(before, repository.state.value.birthdays.size)
    }

    @Test
    fun duplicateDiscountCodeIsRejected() {
        val repository = repository()

        assertFalse(repository.addDiscountCode("friend10", 20, today.plusDays(10)))
        assertTrue(repository.addDiscountCode("NEW20", 20, today.plusDays(10)))
    }

    @Test
    fun addingABirthdayKeepsTheListSortedForDisplay() {
        val repository = repository()
        repository.addBirthday("رضا", BirthdayRelation.FRIEND, today.plusDays(2), "همکار")

        val added = repository.state.value.birthdays.last()

        assertEquals("رضا", added.name)
        assertEquals(BirthdayRelation.FRIEND, added.relation)
    }

    @Test
    fun deletingABirthdayRemovesIt() {
        val repository = repository()
        val birthday = repository.state.value.birthdays.first()

        repository.deleteBirthday(birthday.id)

        assertFalse(repository.state.value.birthdays.any { it.id == birthday.id })
    }

    @Test
    fun savedStateIsRestoredInsteadOfTheDemoData() {
        val saved = DemoData.initialState(today).copy(
            profile = UserProfile(name = "ذخیره‌شده", inviteCode = "SAVED")
        )
        val repository = InMemoryAppRepository(
            currentDate = { today },
            store = FakeStore(saved),
            scope = CoroutineScope(Dispatchers.Unconfined)
        )

        assertEquals("ذخیره‌شده", repository.state.value.profile.name)
    }

    @Test
    fun everyMutationIsWrittenToTheStore() {
        val store = FakeStore()
        val repository = InMemoryAppRepository(
            initialState = DemoData.initialState(today),
            currentDate = { today },
            store = store,
            scope = CoroutineScope(Dispatchers.Unconfined)
        )

        repository.addBirthday("رضا", BirthdayRelation.FRIEND, today.plusDays(2), "همکار")

        assertNotNull(store.saved)
        assertTrue(store.saved!!.birthdays.any { it.name == "رضا" })
    }

    @Test
    fun resettingRestoresTheDemoSnapshot() {
        val empty = DemoData.initialState(today).copy(birthdays = emptyList())
        val store = FakeStore()
        val repository = InMemoryAppRepository(
            initialState = empty,
            currentDate = { today },
            store = store,
            scope = CoroutineScope(Dispatchers.Unconfined)
        )

        repository.resetDemoData()

        assertTrue(repository.state.value.birthdays.isNotEmpty())
        assertTrue(store.saved!!.birthdays.isNotEmpty())
    }

    /** In-memory stand-in for [AppStateStore]; the JSON file itself is Android-only. */
    private class FakeStore(var saved: AppState? = null) : AppStateStore {
        override suspend fun load(): AppState? = saved

        override fun save(state: AppState) {
            saved = state
        }
    }
}
