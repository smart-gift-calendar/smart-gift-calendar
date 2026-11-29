package com.smartgiftcalendar.app.presentation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.ShoppingBag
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.domain.models.SessionUser
import com.smartgiftcalendar.app.domain.models.UserRole
import com.smartgiftcalendar.app.presentation.ui.screens.AdminScreen
import com.smartgiftcalendar.app.presentation.ui.screens.CalendarScreen
import com.smartgiftcalendar.app.presentation.ui.screens.CompanyScreen
import com.smartgiftcalendar.app.presentation.ui.screens.DashboardScreen
import com.smartgiftcalendar.app.presentation.ui.screens.InviteScreen
import com.smartgiftcalendar.app.presentation.ui.screens.ShopScreen
import com.smartgiftcalendar.app.presentation.ui.theme.SemanticColors
import com.smartgiftcalendar.app.presentation.ui.theme.Spacing

private const val DASHBOARD_ROUTE = "dashboard"
private const val CALENDAR_ROUTE = "calendar"
private const val SHOP_ROUTE = "shop"
private const val INVITE_ROUTE = "invite"
private const val ADMIN_ROUTE = "admin"
private const val COMPANY_ROUTE = "company"

/** One bottom-bar destination tied to a [NavHost] route. */
private data class MainTab(
    val route: String,
    val labelRes: Int,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector
)

/** Each role only gets the tabs it may open; panels stay out of reach for normal users. */
private fun mainTabsFor(role: UserRole): List<MainTab> = when (role) {
    UserRole.USER -> listOf(
        MainTab(DASHBOARD_ROUTE, R.string.dashboard, Icons.Filled.Home, Icons.Outlined.Home),
        MainTab(CALENDAR_ROUTE, R.string.calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        MainTab(SHOP_ROUTE, R.string.shop, Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag),
        MainTab(INVITE_ROUTE, R.string.invite_link, Icons.Filled.Link, Icons.Outlined.Link)
    )

    UserRole.ADMIN -> listOf(
        MainTab(DASHBOARD_ROUTE, R.string.dashboard, Icons.Filled.Home, Icons.Outlined.Home),
        MainTab(
            ADMIN_ROUTE,
            R.string.admin_panel,
            Icons.Filled.AdminPanelSettings,
            Icons.Outlined.AdminPanelSettings
        )
    )

    UserRole.COMPANY -> listOf(
        MainTab(DASHBOARD_ROUTE, R.string.dashboard, Icons.Filled.Home, Icons.Outlined.Home),
        MainTab(
            COMPANY_ROUTE,
            R.string.company_panel,
            Icons.Filled.Business,
            Icons.Outlined.Business
        )
    )
}

/**
 * Signed-in shell: top bar with the current screen title and account menu, bottom tabs per role.
 * Login and sign-up live outside this scaffold, so both bars are hidden there.
 */
@Composable
fun MainScaffold(user: SessionUser, onLogout: () -> Unit) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DASHBOARD_ROUTE

    MainScaffoldShell(
        user = user,
        selectedRoute = currentRoute,
        onTabSelected = { route -> navController.navigateToTab(route) },
        onLogout = onLogout
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DASHBOARD_ROUTE,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(DASHBOARD_ROUTE) {
                DashboardScreen(
                    user = user,
                    onOpenCalendar = { navController.navigateToTab(CALENDAR_ROUTE) },
                    onOpenInvite = { navController.navigateToTab(INVITE_ROUTE) },
                    onOpenShop = { navController.navigateToTab(SHOP_ROUTE) },
                    // Role-protected destinations stay closed unless the role allows them.
                    onOpenAdmin = {
                        if (user.role.canAccessAdminPanel()) navController.navigateToTab(ADMIN_ROUTE)
                    },
                    onOpenCompany = {
                        if (user.role.canAccessCompanyPanel()) navController.navigateToTab(COMPANY_ROUTE)
                    },
                    onLogout = onLogout
                )
            }
            composable(CALENDAR_ROUTE) { CalendarScreen() }
            composable(SHOP_ROUTE) { ShopScreen() }
            composable(INVITE_ROUTE) { InviteScreen() }

            // Guards are kept here as well, so a wrong role landing on these routes sees a refusal.
            composable(ADMIN_ROUTE) {
                if (user.role.canAccessAdminPanel()) AdminScreen() else AccessDenied()
            }
            composable(COMPANY_ROUTE) {
                if (user.role.canAccessCompanyPanel()) CompanyScreen() else AccessDenied()
            }
        }
    }
}

/**
 * Navigates to [route] as a tab: one entry per tab, the previous tab's state is saved and the
 * back stack is trimmed to the start destination so back never walks through visited tabs.
 */
private fun NavHostController.navigateToTab(route: String) {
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
    content: @Composable (PaddingValues) -> Unit
) {
    val tabs = remember(user.role) { mainTabsFor(user.role) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(screenTitle(selectedRoute)) },
                actions = { AccountMenu(user = user, onLogout = onLogout) },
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
    tabs: List<MainTab>,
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
                    indicatorColor = SemanticColors.roseContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun AccountMenu(user: SessionUser, onLogout: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }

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
        }
    }
}

@Composable
private fun screenTitle(route: String): String = stringResource(
    when (route) {
        CALENDAR_ROUTE -> R.string.calendar
        SHOP_ROUTE -> R.string.shop
        INVITE_ROUTE -> R.string.invite_link
        ADMIN_ROUTE -> R.string.admin_panel
        COMPANY_ROUTE -> R.string.company_panel
        else -> R.string.dashboard
    }
)

@Composable
internal fun AccessDenied() {
    Text(
        text = stringResource(R.string.access_denied),
        modifier = Modifier.padding(Spacing.md)
    )
}
