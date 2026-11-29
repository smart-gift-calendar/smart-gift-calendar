package com.smartgiftcalendar.app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.smartgiftcalendar.app.domain.models.SessionUser
import com.smartgiftcalendar.app.presentation.ui.components.AccessDenied
import com.smartgiftcalendar.app.presentation.ui.screens.AdminScreen
import com.smartgiftcalendar.app.presentation.ui.screens.CalendarScreen
import com.smartgiftcalendar.app.presentation.ui.screens.CheckoutScreen
import com.smartgiftcalendar.app.presentation.ui.screens.CompanyScreen
import com.smartgiftcalendar.app.presentation.ui.screens.GiftDetailScreen
import com.smartgiftcalendar.app.presentation.ui.screens.InviteScreen
import com.smartgiftcalendar.app.presentation.ui.screens.LoginScreen
import com.smartgiftcalendar.app.presentation.ui.screens.ProfileScreen
import com.smartgiftcalendar.app.presentation.ui.screens.ShopScreen
import com.smartgiftcalendar.app.presentation.ui.screens.SignUpScreen
import com.smartgiftcalendar.app.presentation.viewmodels.LoginViewModel
import com.smartgiftcalendar.app.presentation.viewmodels.SignUpViewModel

/**
 * Signed-out graph. Login and register have no app bars, so it is hosted outside the
 * [com.smartgiftcalendar.app.presentation.ui.components.MainScaffold].
 */
@Composable
fun AuthNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Login.route,
        modifier = modifier
    ) {
        composable(Screen.Login.route) {
            val viewModel: LoginViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsState()
            LoginScreen(
                uiState = uiState,
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onLogin = viewModel::submit,
                onNavigateToSignUp = {
                    navController.navigate(Screen.Register.route) { launchSingleTop = true }
                }
            )
        }
        composable(Screen.Register.route) {
            val viewModel: SignUpViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsState()
            SignUpScreen(
                uiState = uiState,
                onNameChange = viewModel::onNameChange,
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
                onSignUp = viewModel::submit,
                onNavigateToLogin = { navController.popBackStack() }
            )
        }
    }
}

/**
 * Signed-in graph. The bottom-bar destinations are Home, Store and Profile; the B2B panel is
 * pushed on top of Profile and keeps its role guard.
 */
@Composable
fun SmartGiftNavGraph(
    navController: NavHostController,
    user: SessionUser,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            CalendarScreen(
                onOrderGift = { navController.navigateToTab(Screen.Store) }
            )
        }
        composable(Screen.Store.route) {
            ShopScreen(
                onGiftSelected = { giftId ->
                    navController.navigate(Screen.GiftDetail.routeFor(giftId)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Screen.GiftDetail.route,
            arguments = listOf(
                navArgument(Screen.GiftDetail.ARG_GIFT_ID) { type = NavType.StringType }
            )
        ) {
            GiftDetailScreen(
                onBack = { navController.popBackStack() },
                onProceedToCheckout = { giftId ->
                    navController.navigate(Screen.Checkout.routeFor(giftId)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Screen.Checkout.route,
            arguments = listOf(
                navArgument(Screen.Checkout.ARG_GIFT_ID) { type = NavType.StringType }
            )
        ) {
            CheckoutScreen(
                onBack = { navController.popBackStack() },
                onOrderPlaced = { navController.navigateToTab(Screen.Home) }
            )
        }
        composable(Screen.Profile.route) {
            ProfileScreen(
                user = user,
                onLogout = onLogout,
                onOpenInvite = {
                    navController.navigate(Screen.Invite.route) { launchSingleTop = true }
                },
                onOpenOrgDashboard = {
                    if (user.role.canAccessCompanyPanel()) {
                        navController.navigate(Screen.OrgDashboard.route) { launchSingleTop = true }
                    }
                },
                onOpenAdmin = {
                    if (user.role.canAccessAdminPanel()) {
                        navController.navigate(Screen.Admin.route) { launchSingleTop = true }
                    }
                }
            )
        }

        // Pushed from the Profile tab; the screen saves the friend's birthday through the data layer.
        composable(Screen.Invite.route) { InviteScreen() }

        // The guard stays here as well, so the B2B panel cannot be opened by other roles.
        composable(Screen.OrgDashboard.route) {
            if (user.role.canAccessCompanyPanel()) CompanyScreen() else AccessDenied()
        }

        // Same guard for store management; only admins reach it from the Profile tab.
        composable(Screen.Admin.route) {
            if (user.role.canAccessAdminPanel()) AdminScreen() else AccessDenied()
        }
    }
}

/**
 * Navigates to a bottom-bar destination: one entry per tab, the previous tab's state is saved and
 * the back stack is trimmed to the start destination so back never walks through visited tabs.
 */
fun NavHostController.navigateToTab(screen: Screen) {
    navigate(screen.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
