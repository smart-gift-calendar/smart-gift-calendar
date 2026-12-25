package com.smartgiftcalendar.app.data

import com.smartgiftcalendar.app.data.local.AppStateStore
import com.smartgiftcalendar.app.data.local.PersistenceOperation
import com.smartgiftcalendar.app.data.local.PersistenceState
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.UserProfile
import com.smartgiftcalendar.app.data.repository.AppState
import com.smartgiftcalendar.app.data.repository.DemoData
import com.smartgiftcalendar.app.data.repository.InMemoryAppRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun loadFailureIsExposedAndRetryRestoresSavedState() {
        val saved = DemoData.initialState(today).copy(
            profile = UserProfile(name = "ذخیره‌شده", inviteCode = "SAVED")
        )
        val store = ControllableStore(saved = saved, failNextLoad = true)
        val repository = InMemoryAppRepository(
            initialState = DemoData.initialState(today).copy(
                profile = UserProfile(name = "نمایشی", inviteCode = "DEMO")
            ),
            currentDate = { today },
            store = store,
            scope = CoroutineScope(Dispatchers.Unconfined)
        )

        val failure = repository.persistenceState.value as PersistenceState.Failed
        assertEquals(PersistenceOperation.LOAD, failure.operation)
        assertTrue(repository.isRestored.value)

        repository.retryPersistence()

        assertEquals(PersistenceState.Loaded, repository.persistenceState.value)
        assertEquals("ذخیره‌شده", repository.state.value.profile.name)
    }

    @Test
    fun failedSaveIsExposedAndRetrySavesLatestMemoryWithoutReloading() {
        val oldSaved = DemoData.initialState(today).copy(
            profile = UserProfile(name = "قدیمی", inviteCode = "OLD")
        )
        val store = ControllableStore(saved = oldSaved)
        val repository = InMemoryAppRepository(
            initialState = DemoData.initialState(today),
            currentDate = { today },
            store = store,
            scope = CoroutineScope(Dispatchers.Unconfined)
        )
        val loadsAfterRestore = store.loadCount

        store.failNextSave = true
        repository.addBirthday("رضا", BirthdayRelation.FRIEND, today.plusDays(2), "همکار")

        val latest = repository.state.value
        assertTrue(latest.birthdays.any { it.name == "رضا" })
        assertFalse(store.saved!!.birthdays.any { it.name == "رضا" })
        val failure = repository.persistenceState.value as PersistenceState.Failed
        assertEquals(PersistenceOperation.SAVE, failure.operation)

        repository.retryPersistence()

        assertEquals(PersistenceState.Saved, repository.persistenceState.value)
        assertEquals(loadsAfterRestore, store.loadCount)
        assertEquals(latest, repository.state.value)
        assertTrue(store.saved!!.birthdays.any { it.name == "رضا" })
    }

    @Test
    fun mutationBeforeInitialLoadIsRejectedAndRealSavedStateWins() {
        val realSaved = DemoData.initialState(today).copy(
            profile = UserProfile(name = "ذخیره‌شده", inviteCode = "SAVED"),
            birthdays = listOf(
                com.smartgiftcalendar.app.data.model.BirthdayEntry(
                    id = "real-birthday",
                    name = "واقعی",
                    relation = BirthdayRelation.FAMILY,
                    date = today.plusDays(5),
                    note = "ذخیره‌شده"
                )
            )
        )
        val demoInitial = DemoData.initialState(today).copy(
            profile = UserProfile(name = "نمایشی", inviteCode = "DEMO")
        )
        val store = GatedStore(saved = realSaved)
        val repository = InMemoryAppRepository(
            initialState = demoInitial,
            currentDate = { today },
            store = store,
            scope = CoroutineScope(Dispatchers.Unconfined)
        )

        assertFalse(repository.isRestored.value)

        // The UI is still loading, but a caller tries every kind of mutation anyway.
        val order = repository.placeOrder(
            "سارا",
            demoInitial.gifts.first().id,
            "مادر",
            ""
        )
        repository.addBirthday("رضا", BirthdayRelation.FRIEND, today.plusDays(2), "همکار")
        repository.resetDemoData()
        assertFalse(repository.addDiscountCode("EARLY10", 10, today.plusDays(10)))
        assertNull(order)

        // Neither memory nor the store was touched by the rejected mutations.
        assertEquals(demoInitial, repository.state.value)
        assertEquals(0, store.saveCount)
        assertEquals(realSaved, store.saved)

        store.releaseLoad()

        // The real saved snapshot replaces the fallback; the early mutations were discarded.
        assertTrue(repository.isRestored.value)
        assertEquals(realSaved, repository.state.value)
        assertEquals(realSaved, store.saved)
        assertEquals(0, store.saveCount)

        // Normal mutations work again once the initial load has completed.
        repository.addBirthday("پس از بارگذاری", BirthdayRelation.FRIEND, today.plusDays(3), "")
        assertEquals(1, store.saveCount)
        assertTrue(store.saved!!.birthdays.any { it.name == "پس از بارگذاری" })
    }

    @Test
    fun failedInitialLoadBlocksMutationsUntilRetrySucceeds() {
        val realSaved = DemoData.initialState(today).copy(
            profile = UserProfile(name = "ذخیره‌شده", inviteCode = "SAVED")
        )
        val demoInitial = DemoData.initialState(today).copy(
            profile = UserProfile(name = "نمایشی", inviteCode = "DEMO")
        )
        val store = ControllableStore(saved = realSaved, failNextLoad = true)
        val repository = InMemoryAppRepository(
            initialState = demoInitial,
            currentDate = { today },
            store = store,
            scope = CoroutineScope(Dispatchers.Unconfined)
        )

        val failure = repository.persistenceState.value as PersistenceState.Failed
        assertEquals(PersistenceOperation.LOAD, failure.operation)

        // Mutations are refused while the fallback snapshot is on screen after the failure.
        assertNull(repository.placeOrder("سارا", demoInitial.gifts.first().id, "مادر", ""))
        repository.addBirthday("رضا", BirthdayRelation.FRIEND, today.plusDays(2), "همکار")
        assertEquals(demoInitial, repository.state.value)
        assertEquals(0, store.saveCount)
        assertEquals(realSaved, store.saved)

        repository.retryPersistence()

        // A successful retry restores the real data and re-enables saves.
        assertTrue(repository.isRestored.value)
        assertEquals(PersistenceState.Loaded, repository.persistenceState.value)
        assertEquals(realSaved, repository.state.value)
        assertEquals(0, store.saveCount)

        repository.addBirthday("پس از تلاش مجدد", BirthdayRelation.FRIEND, today.plusDays(3), "")
        assertEquals(1, store.saveCount)
        assertTrue(store.saved!!.birthdays.any { it.name == "پس از تلاش مجدد" })
    }

    @Test
    fun refreshDoesNotOverwriteAFailedLocalSave() {
        val store = ControllableStore(saved = DemoData.initialState(today))
        val repository = InMemoryAppRepository(
            initialState = DemoData.initialState(today),
            currentDate = { today },
            store = store,
            scope = CoroutineScope(Dispatchers.Unconfined)
        )
        val loadsAfterRestore = store.loadCount

        store.failNextSave = true
        repository.addBirthday("رضا", BirthdayRelation.FRIEND, today.plusDays(2), "همکار")
        repository.refresh()

        assertEquals(loadsAfterRestore, store.loadCount)
        assertTrue(repository.state.value.birthdays.any { it.name == "رضا" })
        val failure = repository.persistenceState.value as PersistenceState.Failed
        assertEquals(PersistenceOperation.SAVE, failure.operation)
    }

    /** In-memory stand-in for [AppStateStore]; the JSON file itself is Android-only. */
    private class FakeStore(var saved: AppState? = null) : AppStateStore {
        override suspend fun load(): AppState? = saved

        override fun save(state: AppState) {
            saved = state
        }
    }

    /** Store whose first load stays suspended until the test releases it. */
    private class GatedStore(var saved: AppState? = null) : AppStateStore {
        private val gate = CompletableDeferred<Unit>()
        var saveCount = 0

        override suspend fun load(): AppState? {
            gate.await()
            return saved
        }

        override fun save(state: AppState) {
            saveCount++
            saved = state
        }

        fun releaseLoad() {
            gate.complete(Unit)
        }
    }

    /** Store whose failure can be toggled while still exposing the real persistence flow. */
    private class ControllableStore(
        var saved: AppState? = null,
        var failNextLoad: Boolean = false,
        var failNextSave: Boolean = false
    ) : AppStateStore {
        var loadCount = 0
        var saveCount = 0
        private val _persistenceState =
            MutableStateFlow<PersistenceState>(PersistenceState.Idle)
        override val persistenceState: StateFlow<PersistenceState> =
            _persistenceState.asStateFlow()

        override suspend fun load(): AppState? {
            loadCount++
            if (failNextLoad) {
                failNextLoad = false
                _persistenceState.value = PersistenceState.Failed(
                    PersistenceOperation.LOAD,
                    IllegalStateException("load failed")
                )
                throw IllegalStateException("load failed")
            }
            _persistenceState.value = PersistenceState.Loaded
            return saved
        }

        override fun save(state: AppState) {
            saveCount++
            if (failNextSave) {
                failNextSave = false
                _persistenceState.value = PersistenceState.Failed(
                    PersistenceOperation.SAVE,
                    IllegalStateException("save failed")
                )
                return
            }
            saved = state
            _persistenceState.value = PersistenceState.Saved
        }
    }
}
