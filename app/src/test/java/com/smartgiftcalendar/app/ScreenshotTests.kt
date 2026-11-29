package com.smartgiftcalendar.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.cash.paparazzi.Paparazzi
import com.smartgiftcalendar.app.domain.models.BirthdayEvent
import com.smartgiftcalendar.app.domain.models.BirthdayRelation
import com.smartgiftcalendar.app.domain.models.Order
import com.smartgiftcalendar.app.domain.models.SessionUser
import com.smartgiftcalendar.app.domain.models.UserRole
import com.smartgiftcalendar.app.presentation.navigation.Screen
import com.smartgiftcalendar.app.data.repository.FakeRepository
import com.smartgiftcalendar.app.presentation.ui.components.MainScaffoldContent
import com.smartgiftcalendar.app.presentation.viewmodels.HomeUiState
import com.smartgiftcalendar.app.presentation.viewmodels.UpcomingBirthday
import com.smartgiftcalendar.app.presentation.viewmodels.AdminOrder
import com.smartgiftcalendar.app.presentation.viewmodels.InviteRegistration
import com.smartgiftcalendar.app.presentation.viewmodels.InviteUiState
import com.smartgiftcalendar.app.presentation.viewmodels.LoginUiState
import com.smartgiftcalendar.app.presentation.viewmodels.SignUpUiState
import com.smartgiftcalendar.app.presentation.viewmodels.StoreUiState
import com.smartgiftcalendar.app.presentation.ui.screens.AdminContent
import com.smartgiftcalendar.app.presentation.ui.screens.CalendarContent
import com.smartgiftcalendar.app.presentation.ui.screens.CompanyScreen
import com.smartgiftcalendar.app.presentation.ui.screens.DashboardScreen
import com.smartgiftcalendar.app.presentation.ui.screens.InviteContent
import com.smartgiftcalendar.app.presentation.ui.screens.LoginScreen
import com.smartgiftcalendar.app.presentation.ui.screens.ShopContent
import com.smartgiftcalendar.app.presentation.ui.screens.SignUpScreen
import com.smartgiftcalendar.app.presentation.ui.theme.SmartGiftCalendarTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class ScreenshotTests {
    @get:Rule
    val paparazzi = Paparazzi()

    // Helper to render screens in Persian RTL.
    private fun snapshot(content: @androidx.compose.runtime.Composable () -> Unit) {
        paparazzi.snapshot {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SmartGiftCalendarTheme {
                    content()
                }
            }
        }
    }

    @Test
    fun loginScreen() {
        snapshot {
            LoginScreen(
                uiState = LoginUiState(email = "user@smartgift.app", password = "1234"),
                onEmailChange = {},
                onPasswordChange = {},
                onLogin = {},
                onNavigateToSignUp = {}
            )
        }
    }

    @Test
    fun loginScreenError() {
        snapshot {
            LoginScreen(
                uiState = LoginUiState(
                    email = "user@smartgift.app",
                    errorRes = R.string.auth_error_wrong_credentials
                ),
                onEmailChange = {},
                onPasswordChange = {},
                onLogin = {},
                onNavigateToSignUp = {}
            )
        }
    }

    @Test
    fun signUpScreen() {
        snapshot {
            SignUpScreen(
                uiState = SignUpUiState(name = "Alex User", email = "alex@smartgift.app"),
                onNameChange = {},
                onEmailChange = {},
                onPasswordChange = {},
                onConfirmPasswordChange = {},
                onSignUp = {},
                onNavigateToLogin = {}
            )
        }
    }

    @Test
    fun dashboardUser() {
        snapshot {
            DashboardScreen(
                user = SessionUser(1, "Alex User", UserRole.USER),
                onOpenCalendar = {},
                onOpenInvite = {},
                onOpenShop = {},
                onOpenAdmin = {},
                onOpenCompany = {},
                onLogout = {}
            )
        }
    }

    @Test
    fun dashboardAdmin() {
        snapshot {
            DashboardScreen(
                user = SessionUser(2, "Sam Admin", UserRole.ADMIN),
                onOpenCalendar = {},
                onOpenInvite = {},
                onOpenShop = {},
                onOpenAdmin = {},
                onOpenCompany = {},
                onLogout = {}
            )
        }
    }

    @Test
    fun dashboardCompany() {
        snapshot {
            DashboardScreen(
                user = SessionUser(3, "Casey Company", UserRole.COMPANY),
                onOpenCalendar = {},
                onOpenInvite = {},
                onOpenShop = {},
                onOpenAdmin = {},
                onOpenCompany = {},
                onLogout = {}
            )
        }
    }

    // Home state shaped like the repository output, so the screenshots need no Hilt graph.
    private fun homeState(): HomeUiState {
        val today = LocalDate.now()
        val upcoming = listOf(
            BirthdayEvent(id = "sam", name = "Sam", relation = BirthdayRelation.FRIEND, date = today.plusDays(1), note = "Coffee fan"),
            BirthdayEvent(id = "alex", name = "Alex", relation = BirthdayRelation.SELF, date = today.plusDays(3), note = "My birthday"),
            BirthdayEvent(id = "mom", name = "Mom", relation = BirthdayRelation.FAMILY, date = today.plusDays(10), note = "Loves flowers")
        ).map { event -> UpcomingBirthday(event, event.daysUntil(today)) }
        return HomeUiState(
            isLoading = false,
            upcoming = upcoming,
            reminders = upcoming.filter { it.daysLeft == 3L }
        )
    }

    // Main scaffold with the bars for each role; the navigation host is not part of the shell.
    private fun scaffoldSnapshot(user: SessionUser) {
        snapshot {
            MainScaffoldContent(
                titleRes = R.string.calendar,
                selectedScreen = Screen.Home,
                user = user,
                showBottomBar = true,
                onTabSelected = {},
                onLogout = {}
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    CalendarContent(
                        uiState = homeState(),
                        onAddEvent = { _, _, _ -> },
                        onOrderGift = {}
                    )
                }
            }
        }
    }

    @Test
    fun mainScaffoldUser() {
        scaffoldSnapshot(SessionUser(1, "Alex User", UserRole.USER))
    }

    @Test
    fun mainScaffoldAdmin() {
        scaffoldSnapshot(SessionUser(2, "Sam Admin", UserRole.ADMIN))
    }

    @Test
    fun mainScaffoldCompany() {
        scaffoldSnapshot(SessionUser(3, "Casey Company", UserRole.COMPANY))
    }

    @Test
    fun calendarScreen() {
        snapshot {
            CalendarContent(
                uiState = homeState(),
                onAddEvent = { _, _, _ -> },
                onOrderGift = {}
            )
        }
    }

    @Test
    fun inviteScreen() {
        snapshot {
            InviteContent(
                uiState = InviteUiState(
                    inviteCode = "ALEX2026",
                    inviteCodeInput = "ALEX2026",
                    friendName = "Sam",
                    friendBirthday = "2026-04-12",
                    registrations = listOf(InviteRegistration("Sam", "ALEX2026"))
                ),
                onInviteCodeChange = {},
                onFriendNameChange = {},
                onFriendBirthdayChange = {},
                onRegister = {}
            )
        }
    }

    @Test
    fun shopScreen() {
        snapshot {
            ShopContent(
                uiState = StoreUiState(isLoading = false, gifts = FakeRepository.gifts.toList()),
                onGiftSelected = {},
                onRetry = {}
            )
        }
    }

    @Test
    fun adminScreen() {
        snapshot {
            AdminContent(
                orders = listOf(
                    AdminOrder(
                        order = Order(
                            giftId = "gift-flower-bouquet",
                            recipientId = "Mom",
                            totalPrice = 3_150_000.0,
                            customerName = "Alex"
                        ),
                        giftTitle = "Flower Bouquet"
                    )
                ),
                onAdvanceOrderStatus = {}
            )
        }
    }

    @Test
    fun companyScreen() {
        snapshot { CompanyScreen() }
    }
}
