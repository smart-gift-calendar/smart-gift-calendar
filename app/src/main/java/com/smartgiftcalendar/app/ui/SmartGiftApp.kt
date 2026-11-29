package com.smartgiftcalendar.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.appContainer
import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.ui.auth.AuthViewModelFactory
import com.smartgiftcalendar.app.ui.auth.LoginViewModel
import com.smartgiftcalendar.app.ui.auth.SessionUiState
import com.smartgiftcalendar.app.ui.auth.SessionViewModel
import com.smartgiftcalendar.app.ui.auth.SignUpViewModel
import com.smartgiftcalendar.app.ui.screens.AdminScreen
import com.smartgiftcalendar.app.ui.screens.CalendarScreen
import com.smartgiftcalendar.app.ui.screens.CompanyScreen
import com.smartgiftcalendar.app.ui.screens.DashboardScreen
import com.smartgiftcalendar.app.ui.screens.InviteScreen
import com.smartgiftcalendar.app.ui.screens.LoginScreen
import com.smartgiftcalendar.app.ui.screens.ShopScreen
import com.smartgiftcalendar.app.ui.screens.SignUpScreen

@Composable
fun SmartGiftApp() {
    val container = LocalContext.current.appContainer
    val factory = remember(container) { AuthViewModelFactory(container.authRepository) }
    val sessionViewModel: SessionViewModel = viewModel(factory = factory)
    val sessionState by sessionViewModel.uiState.collectAsState()

    // A saved session goes straight to the dashboard; otherwise the login screen shows first.
    when (val state = sessionState) {
        SessionUiState.Loading -> Unit
        SessionUiState.SignedOut -> SignedOutApp(factory)
        is SessionUiState.SignedIn -> AuthenticatedApp(
            user = state.user,
            onLogout = sessionViewModel::logout
        )
    }
}

@Composable
private fun SignedOutApp(factory: ViewModelProvider.Factory) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            val loginViewModel: LoginViewModel = viewModel(factory = factory)
            val uiState by loginViewModel.uiState.collectAsState()
            LoginScreen(
                uiState = uiState,
                onEmailChange = loginViewModel::onEmailChange,
                onPasswordChange = loginViewModel::onPasswordChange,
                onLogin = loginViewModel::submit,
                onNavigateToSignUp = { navController.navigate("signup") }
            )
        }
        composable("signup") {
            val signUpViewModel: SignUpViewModel = viewModel(factory = factory)
            val uiState by signUpViewModel.uiState.collectAsState()
            SignUpScreen(
                uiState = uiState,
                onNameChange = signUpViewModel::onNameChange,
                onEmailChange = signUpViewModel::onEmailChange,
                onPasswordChange = signUpViewModel::onPasswordChange,
                onConfirmPasswordChange = signUpViewModel::onConfirmPasswordChange,
                onSignUp = signUpViewModel::submit,
                onNavigateToLogin = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedApp(user: SessionUser, onLogout: () -> Unit) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route

    Scaffold(
        topBar = {
            if (route != "dashboard") {
                TopAppBar(
                    title = { Text(routeTitle(route)) },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("dashboard") {
                DashboardScreen(
                    user = user,
                    onOpenCalendar = { navController.navigate("calendar") },
                    onOpenInvite = { navController.navigate("invite") },
                    onOpenShop = { navController.navigate("shop") },
                    // Role-protected destinations are only navigated to when the role allows it.
                    onOpenAdmin = {
                        if (user.role.canAccessAdminPanel()) navController.navigate("admin")
                    },
                    onOpenCompany = {
                        if (user.role.canAccessCompanyPanel()) navController.navigate("company")
                    },
                    onLogout = onLogout
                )
            }
            composable("calendar") { CalendarScreen() }
            composable("invite") { InviteScreen() }
            composable("shop") { ShopScreen() }

            // Role-protected screens: any other role gets the access denied message.
            composable("admin") {
                if (user.role.canAccessAdminPanel()) AdminScreen() else AccessDenied()
            }
            composable("company") {
                if (user.role.canAccessCompanyPanel()) CompanyScreen() else AccessDenied()
            }
        }
    }
}

@Composable
private fun AccessDenied() {
    Text(stringResource(R.string.access_denied), modifier = Modifier.padding(16.dp))
}

@Composable
private fun routeTitle(route: String?): String = when (route) {
    "calendar" -> stringResource(R.string.calendar)
    "invite" -> stringResource(R.string.invite_link)
    "shop" -> stringResource(R.string.shop)
    "admin" -> stringResource(R.string.admin_panel)
    "company" -> stringResource(R.string.company_panel)
    else -> stringResource(R.string.app_name)
}
