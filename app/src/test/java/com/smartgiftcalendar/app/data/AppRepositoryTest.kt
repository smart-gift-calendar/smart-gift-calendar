package com.smartgiftcalendar.app.data

import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.repository.DemoData
import com.smartgiftcalendar.app.data.repository.InMemoryAppRepository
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
}
