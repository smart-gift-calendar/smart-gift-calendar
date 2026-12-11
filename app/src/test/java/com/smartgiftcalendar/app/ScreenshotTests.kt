package com.smartgiftcalendar.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.cash.paparazzi.Paparazzi
import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.repository.GiftAccessError
import com.smartgiftcalendar.app.data.repository.GiftActionResult
import com.smartgiftcalendar.app.ui.MainScaffoldShell
import com.smartgiftcalendar.app.ui.auth.LoginUiState
import com.smartgiftcalendar.app.ui.auth.SignUpUiState
import com.smartgiftcalendar.app.ui.screens.AdminScreen
import com.smartgiftcalendar.app.ui.screens.CalendarScreen
import com.smartgiftcalendar.app.ui.screens.CompanyScreen
import com.smartgiftcalendar.app.ui.screens.DashboardScreen
import com.smartgiftcalendar.app.ui.screens.InviteScreen
import com.smartgiftcalendar.app.ui.screens.LoginScreen
import com.smartgiftcalendar.app.ui.screens.SellerScreen
import com.smartgiftcalendar.app.ui.screens.ShopScreen
import com.smartgiftcalendar.app.ui.screens.SignUpScreen
import com.smartgiftcalendar.app.ui.theme.SmartGiftCalendarTheme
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

    private val user = SessionUser(1, "سارا محمدی", UserRole.USER)
    private val admin = SessionUser(2, "امیر رضایی", UserRole.ADMIN)
    private val company = SessionUser(3, "شرکت آفتاب", UserRole.COMPANY)
    private val seller = SessionUser(4, "فروشنده نمایشی", UserRole.SELLER)

    @Test
    fun loginScreen() {
        snapshot {
            LoginScreen(
                uiState = LoginUiState(email = "user@smartgift.app", password = "1234"),
                onEmailChange = {},
                onPasswordChange = {},
                onLogin = {},
                onNavigateToSignUp = {},
                onDemoSelected = { _, _ -> }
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
                onNavigateToSignUp = {},
                onDemoSelected = { _, _ -> }
            )
        }
    }

    @Test
    fun signUpScreen() {
        snapshot {
            SignUpScreen(
                uiState = SignUpUiState(name = "سارا محمدی", email = "sara@smartgift.app"),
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
                user = user,
                uiState = ScreenshotFixtures.dashboard(UserRole.USER),
                onNavigate = {},
                onLogout = {}
            )
        }
    }

    @Test
    fun dashboardAdmin() {
        snapshot {
            DashboardScreen(
                user = admin,
                uiState = ScreenshotFixtures.dashboard(UserRole.ADMIN),
                onNavigate = {},
                onLogout = {}
            )
        }
    }

    @Test
    fun dashboardCompany() {
        snapshot {
            DashboardScreen(
                user = company,
                uiState = ScreenshotFixtures.dashboard(UserRole.COMPANY),
                onNavigate = {},
                onLogout = {}
            )
        }
    }

    @Test
    fun sellerScreen() {
        snapshot {
            SellerScreen(
                uiState = ScreenshotFixtures.seller,
                onSaveGift = { _, _, _, _, _, _ ->
                    GiftActionResult.Failure(GiftAccessError.NOT_FOUND)
                },
                onDeactivateGift = { GiftActionResult.Failure(GiftAccessError.NOT_FOUND) },
                onAdvanceOrder = { _, _ -> true }
            )
        }
    }

    // Main scaffold with the bars for each role; the navigation host is not part of the shell.
    private fun scaffoldSnapshot(user: SessionUser) {
        snapshot {
            MainScaffoldShell(
                user = user,
                selectedRoute = "dashboard",
                onTabSelected = {},
                onLogout = {}
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    DashboardScreen(
                        user = user,
                        uiState = ScreenshotFixtures.dashboard(user.role),
                        onNavigate = {},
                        onLogout = {}
                    )
                }
            }
        }
    }

    @Test
    fun mainScaffoldUser() {
        scaffoldSnapshot(user)
    }

    @Test
    fun mainScaffoldAdmin() {
        scaffoldSnapshot(admin)
    }

    @Test
    fun mainScaffoldCompany() {
        scaffoldSnapshot(company)
    }

    @Test
    fun mainScaffoldSeller() {
        snapshot {
            MainScaffoldShell(
                user = seller,
                selectedRoute = "seller",
                onTabSelected = {},
                onLogout = {}
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    SellerScreen(
                        uiState = ScreenshotFixtures.seller,
                        onSaveGift = { _, _, _, _, _, _ ->
                            GiftActionResult.Failure(GiftAccessError.NOT_FOUND)
                        },
                        onDeactivateGift = { GiftActionResult.Failure(GiftAccessError.NOT_FOUND) },
                        onAdvanceOrder = { _, _ -> true }
                    )
                }
            }
        }
    }

    @Test
    fun calendarScreen() {
        snapshot {
            CalendarScreen(
                uiState = ScreenshotFixtures.calendar,
                onAddBirthday = { _, _, _, _ -> },
                onDeleteBirthday = {}
            )
        }
    }

    @Test
    fun inviteScreen() {
        snapshot {
            InviteScreen(
                uiState = ScreenshotFixtures.invite,
                onRegisterFriend = { _, _, _ -> true }
            )
        }
    }

    @Test
    fun shopScreen() {
        snapshot {
            ShopScreen(
                user = user,
                uiState = ScreenshotFixtures.shop,
                onPlaceOrder = { _, _, _, _ -> null }
            )
        }
    }

    @Test
    fun adminScreen() {
        snapshot {
            AdminScreen(
                uiState = ScreenshotFixtures.admin,
                onUpdateStatus = { _, _ -> },
                onSaveGift = { _, _, _, _, _, _ -> },
                onDeleteGift = {},
                onCreateDiscount = { _, _, _ -> true }
            )
        }
    }

    @Test
    fun companyScreen() {
        snapshot {
            CompanyScreen(
                uiState = ScreenshotFixtures.company,
                onAddEvent = { _, _, _, _ -> },
                onPlaceOrder = { _, _, _ -> null }
            )
        }
    }
}
