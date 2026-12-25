package com.smartgiftcalendar.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.smartgiftcalendar.app.data.local.PersistenceOperation
import com.smartgiftcalendar.app.data.local.PersistenceState
import com.smartgiftcalendar.app.ui.admin.AdminViewModel
import com.smartgiftcalendar.app.ui.calendar.CalendarViewModel
import com.smartgiftcalendar.app.ui.company.CompanyViewModel
import com.smartgiftcalendar.app.ui.components.LoadingPanel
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
    val factory = remember(repository, user, container) {
        AppViewModelFactory(repository, user, container.rbacRepository)
    }
    val persistenceState by repository.persistenceState.collectAsState()
    val isRestored by repository.isRestored.collectAsState()
    val persistenceFailure = persistenceState as? PersistenceState.Failed
    val loadFailed = persistenceFailure != null &&
        persistenceFailure.operation != PersistenceOperation.SAVE
    val saveFailed = persistenceFailure?.operation == PersistenceOperation.SAVE
    val snackbarHostState = remember { SnackbarHostState() }
    val saveErrorMessage = stringResource(R.string.persistence_save_error)
    val retryLabel = stringResource(R.string.retry)
    LaunchedEffect(saveFailed, persistenceState) {
        if (saveFailed) {
            val result = snackbarHostState.showSnackbar(
                message = saveErrorMessage,
                actionLabel = retryLabel,
                duration = SnackbarDuration.Indefinite
            )
            if (result == SnackbarResult.ActionPerformed) {
                repository.retryPersistence()
            }
        } else {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val homeRoute = AppDestinations.homeFor(user.role).route
    val currentRoute = backStackEntry?.destination?.route ?: homeRoute

    when {
        loadFailed -> {
            // A failed load must not present the initial demo snapshot as real saved data.
            PersistenceLoadErrorScreen(onRetry = repository::retryPersistence)
        }
        !isRestored -> {
            // Keep every mutating screen out of reach until Room has been restored.
            PersistenceLoadingScreen()
        }
        else -> {
            MainScaffoldShell(
                user = user,
                selectedRoute = currentRoute,
                onTabSelected = { route -> navController.navigateToTab(route, user.role) },
                onLogout = onLogout,
                onResetData = { repository.resetDemoData() },
                onOpenSeller = { navController.navigateToSeller(user.role) },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = homeRoute,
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
                                onDeactivateGift = viewModel::deactivateGift,
                                onAdvanceOrder = viewModel::advanceOrderStatus,
                                onSelectOrder = viewModel::selectOrder
                            )
                        } else {
                            AccessDenied()
                        }
                    }

                    // Guards are kept here as well, so a wrong role landing on these routes sees a refusal.
                    composable(AppDestinations.admin.route) {
                        if (user.roles.any { it.canAccessAdminPanel() }) {
                            val viewModel: AdminViewModel = viewModel(factory = factory)
                            val uiState by viewModel.uiState.collectAsState()
                            AdminScreen(
                                uiState = uiState,
                                onUpdateStatus = viewModel::updateStatus,
                                onSaveGift = viewModel::saveGift,
                                onDeleteGift = viewModel::deleteGift,
                                onCreateDiscount = viewModel::createDiscount, onAddUser = viewModel::addUser, onAssignRole = viewModel::assignRole, onRemoveRole = viewModel::removeRole, onCreateRole = viewModel::createRole, onSetUserActive = viewModel::setUserActive
                            )
                        } else {
                            AccessDenied()
                        }
                    }
                    composable(AppDestinations.company.route) {
                        if (user.roles.any { it.canAccessCompanyPanel() }) {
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

/** Opens the shared seller service without making it a bottom-bar tab. */
private fun NavHostController.navigateToSeller(role: UserRole) {
    if (!AppDestinations.canOpenSeller(role)) return
    navigate(AppDestinations.seller.route) {
        launchSingleTop = true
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
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val tabs = remember(user.roles) { AppDestinations.tabsFor(user.roles) }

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
            if (tabs.isNotEmpty()) {
                MainNavigationBar(
                    tabs = tabs,
                    selectedRoute = selectedRoute,
                    onTabSelected = onTabSelected
                )
            }
        },
        snackbarHost = snackbarHost,
        content = content
    )
}

/** Shown instead of the panels while the first Room load is still running. */
@Composable
private fun PersistenceLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.lg),
        contentAlignment = Alignment.Center
    ) {
        LoadingPanel()
    }
}

/** Shown instead of the panels when loading Room fails, so fallback data is never presented. */
@Composable
private fun PersistenceLoadErrorScreen(onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.lg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Text(
                text = stringResource(R.string.persistence_load_error),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error
            )
            Button(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
    }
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
            if (AppDestinations.canOpenSeller(user.role)) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.seller_service_menu)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        expanded = false
                        onOpenSeller()
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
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
