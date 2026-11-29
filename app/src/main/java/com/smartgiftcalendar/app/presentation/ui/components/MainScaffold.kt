package com.smartgiftcalendar.app.presentation.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Person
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
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.domain.models.SessionUser
import com.smartgiftcalendar.app.presentation.navigation.Screen
import com.smartgiftcalendar.app.presentation.navigation.SmartGiftNavGraph
import com.smartgiftcalendar.app.presentation.navigation.navigateToTab
import com.smartgiftcalendar.app.presentation.ui.theme.SemanticColors
import com.smartgiftcalendar.app.presentation.ui.theme.Spacing

/**
 * Signed-in shell: top bar with the title of the current route and the account menu, bottom tabs
 * for Home, Store and Profile. The B2B panel is pushed on top and hides the bottom bar.
 */
@Composable
fun MainScaffold(
    user: SessionUser,
    onLogout: () -> Unit,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentScreen = Screen.fromRoute(backStackEntry?.destination?.route) ?: Screen.Home

    MainScaffoldContent(
        titleRes = currentScreen.titleRes,
        selectedScreen = currentScreen,
        user = user,
        showBottomBar = currentScreen.showsBottomBar,
        onTabSelected = { screen -> navController.navigateToTab(screen) },
        onLogout = onLogout
    ) { innerPadding ->
        SmartGiftNavGraph(
            navController = navController,
            user = user,
            onLogout = onLogout,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

/**
 * Visual shell without navigation, so screenshots and previews can render it with sample data.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffoldContent(
    @StringRes titleRes: Int,
    selectedScreen: Screen,
    user: SessionUser,
    showBottomBar: Boolean,
    onTabSelected: (Screen) -> Unit,
    onLogout: () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(titleRes)) },
                actions = { AccountMenu(user = user, onLogout = onLogout) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (showBottomBar) {
                MainNavigationBar(
                    selectedScreen = selectedScreen,
                    onTabSelected = onTabSelected
                )
            }
        },
        content = content
    )
}

@Composable
private fun MainNavigationBar(
    selectedScreen: Screen,
    onTabSelected: (Screen) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 0.dp
    ) {
        // Laid out by the ambient layout direction, so the first tab sits on the right in RTL.
        Screen.bottomBarDestinations.forEach { screen ->
            val selected = screen == selectedScreen
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(screen) },
                icon = {
                    Icon(
                        imageVector = tabIcon(screen, selected),
                        contentDescription = stringResource(screen.titleRes),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                },
                label = { Text(stringResource(screen.titleRes)) },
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

/** Filled icon for the selected tab, outlined for the others. */
private fun tabIcon(screen: Screen, selected: Boolean): ImageVector = when (screen) {
    Screen.Home ->
        if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth

    Screen.Store ->
        if (selected) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag

    Screen.Profile ->
        if (selected) Icons.Filled.Person else Icons.Outlined.Person

    else -> Icons.Filled.CalendarMonth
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
