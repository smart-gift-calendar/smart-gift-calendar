package com.smartgiftcalendar.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.ui.screens.AdminScreen
import com.smartgiftcalendar.app.ui.screens.CalendarScreen
import com.smartgiftcalendar.app.ui.screens.CompanyScreen
import com.smartgiftcalendar.app.ui.screens.DashboardScreen
import com.smartgiftcalendar.app.ui.screens.InviteScreen
import com.smartgiftcalendar.app.ui.screens.ShopScreen
import com.smartgiftcalendar.app.ui.theme.SemanticColors
import com.smartgiftcalendar.app.ui.theme.Spacing

/**
 * Signed-in shell: top bar with the current screen title and account menu, bottom tabs per role.
 * Login and sign-up live outside this scaffold, so both bars are hidden there.
 */
@Composable
fun MainScaffold(user: SessionUser, onLogout: () -> Unit) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestinations.dashboard.route

    MainScaffoldShell(
        user = user,
        selectedRoute = currentRoute,
        onTabSelected = { route -> navController.navigateToTab(route, user.role) },
        onLogout = onLogout
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestinations.dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppDestinations.dashboard.route) {
                DashboardScreen(
                    user = user,
                    onNavigate = { route -> navController.navigateToTab(route, user.role) },
                    onLogout = onLogout
                )
            }
            composable(AppDestinations.calendar.route) { CalendarScreen() }
            composable(AppDestinations.shop.route) { ShopScreen() }
            composable(AppDestinations.invite.route) { InviteScreen() }

            // Guards are kept here as well, so a wrong role landing on these routes sees a refusal.
            composable(AppDestinations.admin.route) {
                if (user.role.canAccessAdminPanel()) AdminScreen() else AccessDenied()
            }
            composable(AppDestinations.company.route) {
                if (user.role.canAccessCompanyPanel()) CompanyScreen() else AccessDenied()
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
    content: @Composable (PaddingValues) -> Unit
) {
    val tabs = remember(user.role) { AppDestinations.tabsFor(user.role) }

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
