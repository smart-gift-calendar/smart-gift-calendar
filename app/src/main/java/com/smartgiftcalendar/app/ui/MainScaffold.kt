package com.smartgiftcalendar.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.appContainer
import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.ui.admin.AdminViewModel
import com.smartgiftcalendar.app.ui.calendar.CalendarViewModel
import com.smartgiftcalendar.app.ui.company.CompanyViewModel
import com.smartgiftcalendar.app.ui.dashboard.DashboardViewModel
import com.smartgiftcalendar.app.ui.invite.InviteViewModel
import com.smartgiftcalendar.app.ui.screens.AdminScreen
import com.smartgiftcalendar.app.ui.screens.CalendarScreen
import com.smartgiftcalendar.app.ui.screens.CompanyScreen
import com.smartgiftcalendar.app.ui.screens.DashboardScreen
import com.smartgiftcalendar.app.ui.screens.InviteScreen
import com.smartgiftcalendar.app.ui.screens.SellerScreen
import com.smartgiftcalendar.app.ui.screens.ShopScreen
import com.smartgiftcalendar.app.ui.seller.SellerViewModel
import com.smartgiftcalendar.app.ui.shop.ShopViewModel
import com.smartgiftcalendar.app.ui.theme.Spacing

/**
 * Signed-in shell: top bar with the screen and panel name, bottom tabs per role, and one
 * ViewModel per destination. Login and sign-up live outside this scaffold.
 */
@Composable
fun MainScaffold(user: SessionUser, onLogout: () -> Unit) {
    val container = LocalContext.current.appContainer
    // Each account gets its own owner-scoped repository; the factory caches one per account id.
    val repository = remember(container, user.id) {
        container.repositoryFactory.forUser(user)
    }
    val factory = remember(repository, user.role, user.name) {
        AppViewModelFactory(repository, user.role, sellerName = user.name)
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestinations.dashboard.route

    MainScaffoldShell(
        user = user,
        selectedRoute = currentRoute,
        onTabSelected = { route -> navController.navigateToTab(route, user.role) },
        onLogout = onLogout,
        onResetData = { repository.resetDemoData() },
        onOpenSeller = {
            if (AppDestinations.canOpenSeller(user.role)) {
                navController.navigate(AppDestinations.seller.route)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestinations.dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppDestinations.dashboard.route) {
                val viewModel: DashboardViewModel = viewModel(factory = factory)
                val uiState by viewModel.uiState.collectAsState()
                DashboardScreen(
                    user = user,
                    uiState = uiState,
                    onNavigate = { route -> navController.navigateToTab(route, user.role) },
                    onLogout = onLogout
                )
            }
            composable(AppDestinations.calendar.route) {
                val viewModel: CalendarViewModel = viewModel(factory = factory)
                val uiState by viewModel.uiState.collectAsState()
                                    CalendarScreen(
                        uiState = uiState,
                        onAddBirthday = viewModel::addBirthday,
                        onDeleteBirthday = viewModel::deleteBirthday
                    )
            }
            composable(AppDestinations.shop.route) {
                val viewModel: ShopViewModel = viewModel(factory = factory)
                val uiState by viewModel.uiState.collectAsState()
                ShopScreen(
                    user = user,
                    uiState = uiState,
                    onPlaceOrder = viewModel::placeOrder
                )
            }
            composable(AppDestinations.invite.route) {
                val viewModel: InviteViewModel = viewModel(factory = factory)
                val uiState by viewModel.uiState.collectAsState()
                InviteScreen(
                    uiState = uiState,
                    onRegisterFriend = viewModel::registerFriend
                )
            }
            composable(AppDestinations.seller.route) {
                if (AppDestinations.canOpenSeller(user.role)) {
                    val viewModel: SellerViewModel = viewModel(factory = factory)
                    val uiState by viewModel.uiState.collectAsState()
                    SellerScreen(
                        uiState = uiState,
                        onSaveGift = viewModel::saveGift,
                        onDeleteGift = viewModel::deleteGift
                    )
                } else {
                    AccessDenied()
                }
            }

            // Guards are kept here as well, so a wrong role landing on these routes sees a refusal.
            composable(AppDestinations.admin.route) {
                if (user.role.canAccessAdminPanel()) {
                    val viewModel: AdminViewModel = viewModel(factory = factory)
                    val uiState by viewModel.uiState.collectAsState()
                    AdminScreen(
                        uiState = uiState,
                        onUpdateStatus = viewModel::updateStatus,
                        onSaveGift = viewModel::saveGift,
                        onDeleteGift = viewModel::deleteGift,
                        onCreateDiscount = viewModel::createDiscount
                    )
                } else {
                    AccessDenied()
                }
            }
            composable(AppDestinations.company.route) {
                if (user.role.canAccessCompanyPanel()) {
                    val viewModel: CompanyViewModel = viewModel(factory = factory)
                    val uiState by viewModel.uiState.collectAsState()
                    CompanyScreen(
                        uiState = uiState,
                        onAddEvent = viewModel::addEvent,
                        onPlaceOrder = viewModel::placeOrder
                    )
                } else {
                    AccessDenied()
                }
            }
        }
    }
}

/**
 * Navigates to [route] as a tab. The guard asks [AppDestinations] whether that route is a tab of
 * [role], so neither the bars nor a dashboard shortcut can open a screen the role does not own.
 */
private fun NavHostController.navigateToTab(route: String, role: UserRole) {
    if (!AppDestinations.isTab(role, route)) return
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Visual shell without navigation, so screenshots and previews can render it with sample data.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffoldShell(
    user: SessionUser,
    selectedRoute: String,
    onTabSelected: (String) -> Unit,
    onLogout: () -> Unit,
    onResetData: () -> Unit = {},
    onOpenSeller: () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val tabs = remember(user.role) { AppDestinations.tabsFor(user.role) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = screenTitle(selectedRoute),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(user.role.panelTitleRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    AccountMenu(
                        user = user,
                        onLogout = onLogout,
                        onResetData = onResetData,
                        onOpenSeller = onOpenSeller
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            MainNavigationBar(
                tabs = tabs,
                selectedRoute = selectedRoute,
                onTabSelected = onTabSelected
            )
        },
        content = content
    )
}

@Composable
private fun MainNavigationBar(
    tabs: List<AppDestination>,
    selectedRoute: String,
    onTabSelected: (String) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 0.dp
    ) {
        // Laid out by the ambient layout direction, so the first tab sits on the right in RTL.
        tabs.forEach { tab ->
            val selected = tab.route == selectedRoute
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(tab.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                        contentDescription = stringResource(tab.labelRes),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                },
                label = { Text(stringResource(tab.labelRes)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun AccountMenu(
    user: SessionUser,
    onLogout: () -> Unit,
    onResetData: () -> Unit,
    onOpenSeller: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.account_menu)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            // Who is signed in and which role decides their tabs.
            Column(
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
            ) {
                Text(user.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(user.role.labelRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            DropdownMenuItem(
                text = { Text(stringResource(R.string.seller_area)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = stringResource(R.string.seller_area)
                    )
                },
                onClick = {
                    expanded = false
                    onOpenSeller()
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            DropdownMenuItem(
                text = { Text(stringResource(R.string.logout)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = stringResource(R.string.logout)
                    )
                },
                onClick = {
                    expanded = false
                    onLogout()
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            DropdownMenuItem(
                text = { Text(stringResource(R.string.reset_demo_data)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null
                    )
                },
                onClick = {
                    expanded = false
                    confirmReset = true
                }
            )
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_demo_data_title)) },
            text = { Text(stringResource(R.string.reset_demo_data_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetData()
                        confirmReset = false
                    }
                ) {
                    Text(stringResource(R.string.reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

/** Page title taken from the same table the tabs use, so two screens can never disagree. */
@Composable
private fun screenTitle(route: String): String = stringResource(
    AppDestinations.find(route)?.labelRes ?: R.string.dashboard
)

@Composable
internal fun AccessDenied() {
    Text(
        text = stringResource(R.string.access_denied),
        modifier = Modifier.padding(Spacing.md)
    )
}
