package com.smartgiftcalendar.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Link
import androidx.compose.ui.graphics.vector.ImageVector
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.data.UserRole

/**
 * One screen the app can open: its route plus the label and icons its bar entry needs.
 *
 * [actionLabelRes] is the wording a call-to-action uses for this screen. It defaults to the bar
 * label, and is set apart only where the action reads better as a task than as a screen name.
 */
internal data class AppDestination(
    val route: String,
    val labelRes: Int,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector,
    val actionLabelRes: Int = labelRes
)

/**
 * The single source of truth for which screen belongs to which role. The bottom bar, the
 * dashboard shortcuts, the page title and the navigation guard all read this one table, so a
 * destination can no longer be offered in one place and missing from another.
 */
internal object AppDestinations {
    val dashboard = AppDestination(
        route = "dashboard",
        labelRes = R.string.dashboard,
        filledIcon = Icons.Filled.Home,
        outlinedIcon = Icons.Outlined.Home
    )
    val calendar = AppDestination(
        route = "calendar",
        labelRes = R.string.calendar,
        filledIcon = Icons.Filled.CalendarMonth,
        outlinedIcon = Icons.Outlined.CalendarMonth
    )
    val invite = AppDestination(
        route = "invite",
        labelRes = R.string.invite_link,
        filledIcon = Icons.Filled.Link,
        outlinedIcon = Icons.Outlined.Link
    )
    val shop = AppDestination(
        route = "shop",
        labelRes = R.string.shop,
        filledIcon = Icons.Filled.Redeem,
        outlinedIcon = Icons.Filled.Redeem,
        // The user's hero sends them shopping for a gift, which is a task, not a tab name.
        actionLabelRes = R.string.dash_order_gift
    )
    /** The shared seller service, opened from the account menu and never a bottom-bar tab. */
    val seller = AppDestination(
        route = "seller",
        labelRes = R.string.seller_area,
        filledIcon = Icons.Filled.CardGiftcard,
        outlinedIcon = Icons.Outlined.CardGiftcard
    )
    val admin = AppDestination(
        route = "admin",
        labelRes = R.string.admin_panel,
        filledIcon = Icons.Filled.AdminPanelSettings,
        outlinedIcon = Icons.Outlined.AdminPanelSettings
    )
    val company = AppDestination(
        route = "company",
        labelRes = R.string.company_panel,
        filledIcon = Icons.Filled.Business,
        outlinedIcon = Icons.Outlined.Business
    )

    private val all = listOf(dashboard, calendar, invite, shop, seller, admin, company)

    /**
     * Bottom-bar destinations for [role], the panel home first.
     *
     * SELLER keeps its real role and permissions but uses the USER shell.
     */
    fun tabsFor(role: UserRole): List<AppDestination> = when (role) {
        UserRole.USER, UserRole.SELLER -> listOf(dashboard, calendar, shop, invite)
        UserRole.ADMIN -> listOf(dashboard, admin)
                UserRole.COMPANY -> listOf(dashboard, company)
    }

    /** Bottom-bar destinations for all of [roles], with duplicates removed. */
    fun tabsFor(roles: Set<UserRole>): List<AppDestination> =
        roles.flatMap { tabsFor(it) }.distinctBy { it.route }

    /** The route the app opens after login for [role]. */
    fun homeFor(role: UserRole): AppDestination = tabsFor(role).first()

    /** Dashboard shortcuts: exactly the role's tabs without the dashboard the user is on. */
    fun shortcutsFor(role: UserRole): List<AppDestination> = tabsFor(role).drop(1)

    /** True only when [route] is a tab of [role], which is what the navigation guard checks. */
    fun isTab(role: UserRole, route: String): Boolean = tabsFor(role).any { it.route == route }

    /** Every signed-in account can open the shared seller service from its account menu. */
    fun canOpenSeller(role: UserRole): Boolean = role.canUseSellerService()

    /** The panel home's main next step per role. */
    fun primaryActionFor(role: UserRole): AppDestination = when (role) {
        UserRole.USER, UserRole.SELLER -> shop
        UserRole.ADMIN -> admin
        UserRole.COMPANY -> company
    }

    /** Where a role manages its occasions: companies stay in their panel, users use the calendar. */
    fun occasionsFor(role: UserRole): AppDestination = when (role) {
        UserRole.COMPANY -> company
        UserRole.USER, UserRole.ADMIN, UserRole.SELLER -> calendar
    }

    fun find(route: String): AppDestination? = all.firstOrNull { it.route == route }
}
