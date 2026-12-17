package com.smartgiftcalendar.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.smartgiftcalendar.app.data.local.AppDatabase
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppRepository
import com.smartgiftcalendar.app.data.repository.AppRepositoryFactory
import com.smartgiftcalendar.app.data.repository.GiftActor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Verifies that the signed-in account, not the process, owns the personal panel data.
 *
 * Each test uses an in-memory Room database and the real [AppRepositoryFactory], so the owner
 * scoping, persistence and admin order updates are exercised without an emulator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PerUserDataIsolationTest {

    private val today = LocalDate.of(2026, 1, 1)

    private lateinit var database: AppDatabase
    private lateinit var factory: AppRepositoryFactory

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        factory = newFactory()
    }

    @After
    fun tearDown() {
        runBlocking { factory.flushAll() }
        database.close()
    }

    @Test
    fun birthdaysAndProfileAreIsolatedBetweenAccounts() = runBlocking {
        val accountA = createUser("Account A", "a@example.com")
        val accountB = createUser("Account B", "b@example.com")

        val repositoryA = repositoryFor(accountA)
        repositoryA.addBirthday("سارا", BirthdayRelation.FRIEND, today.plusDays(1), "A")
        factory.flush(accountA.id)

        val repositoryB = repositoryFor(accountB)

        assertTrue(repositoryB.state.value.birthdays.isEmpty())
        assertFalse(repositoryB.state.value.birthdays.any { it.name == "سارا" })
        assertEquals("Account B", repositoryB.state.value.profile.name)

        val reloaded = newFactory()
        val repositoryAAgain = repositoryFor(accountA, reloaded)
        assertTrue(repositoryAAgain.state.value.birthdays.any { it.name == "سارا" })
        assertEquals("Account A", repositoryAAgain.state.value.profile.name)
    }

    @Test
    fun ordersAreOwnedByTheirAccountAndTheAdminCanAdvanceThem() = runBlocking {
        val customer = createUser("Customer", "customer@example.com")
        val otherCustomer = createUser("Other", "other@example.com")
        val admin = createUser("Admin", "admin@example.com", role = "admin")

        val customerRepository = repositoryFor(customer)
        val giftId = customerRepository.state.value.gifts.first().id
        customerRepository.placeOrder("Customer", giftId, "Mother", "")
        factory.flush(customer.id)

        val otherRepository = repositoryFor(otherCustomer)
        assertTrue(otherRepository.state.value.orders.isEmpty())

        val adminRepository = repositoryFor(admin)
        val adminOrder = adminRepository.state.value.orders
            .single { it.customerName == "Customer" }
        val adminActor = GiftActor(admin.id.toString(), admin.role, admin.name)
        adminRepository.updateOrderStatus(adminActor, adminOrder.id, OrderStatus.DELIVERED)
        factory.flush(admin.id)

        // Switching back to the customer in the same process refreshes the cached snapshot, so the
        // owner sees the admin's status change without an app restart.
        val customerAgainInProcess = repositoryFor(customer, factory)
        assertEquals(
            OrderStatus.DELIVERED,
            customerAgainInProcess.state.value.orders
                .single { it.customerName == "Customer" }
                .status
        )

        // A fresh factory behaves like the next app launch and reads the admin's update.
        val reloaded = newFactory()
        val customerAgain = repositoryFor(customer, reloaded)
        assertEquals(
            OrderStatus.DELIVERED,
            customerAgain.state.value.orders.single { it.customerName == "Customer" }.status
        )
    }

    @Test
    fun companyEventsAndCompanyOrdersStayWithTheCompanyAccount() = runBlocking {
        val company = createUser("Company", "company@example.com", role = "company")
        val user = createUser("User", "user@example.com")

        val companyRepository = repositoryFor(company)
        val giftId = companyRepository.state.value.gifts.first().id
        companyRepository.addCompanyEvent(
            employeeName = "نازنین رضایی",
            type = CompanyEventType.BIRTHDAY,
            date = today.plusDays(4),
            companyName = "شرکت آفتاب"
        )
        companyRepository.placeCompanyOrder("شرکت آفتاب", giftId, "نازنین رضایی")
        factory.flush(company.id)

        val userRepository = repositoryFor(user)
        assertTrue(userRepository.state.value.companyEvents.isEmpty())
        assertTrue(userRepository.state.value.orders.isEmpty())

        val reloaded = newFactory()
        val companyAgain = repositoryFor(company, reloaded)
        assertEquals(
            "نازنین رضایی",
            companyAgain.state.value.companyEvents.single().employeeName
        )
        assertEquals(
            "شرکت آفتاب",
            companyAgain.state.value.orders.single().customerName
        )
    }

    @Test
    fun perAccountDataSurvivesRecreationAndAccountSwitches() = runBlocking {
        val accountA = createUser("Account A", "switch-a@example.com")
        val accountB = createUser("Account B", "switch-b@example.com")

        val repositoryA = repositoryFor(accountA)
        repositoryA.addBirthday("سارا", BirthdayRelation.FRIEND, today.plusDays(2), "")
        repositoryA.registerThroughInvite(
            name = "مریم",
            inviteCode = repositoryA.state.value.profile.inviteCode,
            birthday = today.plusDays(9)
        )
        factory.flush(accountA.id)

        val repositoryB = repositoryFor(accountB)
        repositoryB.addBirthday("علی", BirthdayRelation.FAMILY, today.plusDays(3), "")
        factory.flush(accountB.id)

        // Switching accounts in the same process keeps both snapshots separate.
        assertTrue(factory.forUser(accountA).state.value.birthdays.any { it.name == "سارا" })
        assertFalse(factory.forUser(accountA).state.value.birthdays.any { it.name == "علی" })
        assertTrue(factory.forUser(accountB).state.value.birthdays.any { it.name == "علی" })
        assertFalse(factory.forUser(accountB).state.value.birthdays.any { it.name == "سارا" })

        // A new factory (process restart) restores the same per-account rows from Room.
        val reloaded = newFactory()
        val repositoryAAgain = repositoryFor(accountA, reloaded)
        val repositoryBAgain = repositoryFor(accountB, reloaded)

        assertTrue(repositoryAAgain.state.value.birthdays.any { it.name == "سارا" })
        assertFalse(repositoryAAgain.state.value.birthdays.any { it.name == "علی" })
        assertTrue(repositoryBAgain.state.value.birthdays.any { it.name == "علی" })
        assertFalse(repositoryBAgain.state.value.birthdays.any { it.name == "سارا" })

        assertEquals(1, repositoryAAgain.state.value.inviteRegistrations.size)
        assertTrue(repositoryAAgain.state.value.profile.hasInviteDiscount)
        assertTrue(repositoryBAgain.state.value.inviteRegistrations.isEmpty())
    }

    private fun newFactory() = AppRepositoryFactory(
        database = database,
        currentDate = { today }
    )

    private suspend fun repositoryFor(
        user: SessionUser,
        factory: AppRepositoryFactory = this.factory
    ): AppRepository {
        val repository = factory.forUser(user)
        repository.isRestored.first { it }
        return repository
    }

    private suspend fun createUser(
        name: String,
        email: String,
        role: String = "user"
    ): SessionUser {
        val id = database.userDao().insert(
            User(
                name = name,
                email = email,
                passwordHash = "hash",
                salt = "salt",
                role = role,
                createdAt = 0
            )
        )
        val userRole = when (role) {
            "admin" -> UserRole.ADMIN
            "company" -> UserRole.COMPANY
            else -> UserRole.USER
        }
        return SessionUser(id = id, name = name, role = userRole)
    }
}
