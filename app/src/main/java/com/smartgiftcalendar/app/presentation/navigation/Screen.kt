package com.smartgiftcalendar.app.presentation.navigation

import androidx.annotation.StringRes
import com.smartgiftcalendar.app.R

/**
 * Every destination of the app, with the route used by the navigation graph and the title the
 * [com.smartgiftcalendar.app.presentation.ui.components.MainScaffold] top bar shows.
 */
sealed class Screen(
    val route: String,
    @StringRes val titleRes: Int
) {

    data object Login : Screen(route = "login", titleRes = R.string.login)

    data object Register : Screen(route = "register", titleRes = R.string.sign_up)

    /** Home is the calendar view of the signed-in user. */
    data object Home : Screen(route = "home", titleRes = R.string.calendar)

    data object Store : Screen(route = "store", titleRes = R.string.shop)

    data object Profile : Screen(route = "profile", titleRes = R.string.profile)

    /** Invite screen, pushed from the Profile tab rather than shown in the bottom bar. */
    data object Invite : Screen(route = "invite", titleRes = R.string.invite_friends)

    /** Gift details, reached from the store grid. */
    data object GiftDetail : Screen(route = "gift/{giftId}", titleRes = R.string.gift_details) {
        const val ARG_GIFT_ID = "giftId"

        /** Concrete route for one gift. */
        fun routeFor(giftId: String): String = "gift/$giftId"
    }

    /** Checkout for one gift, reached from the details screen. */
    data object Checkout : Screen(route = "checkout/{giftId}", titleRes = R.string.checkout) {
        const val ARG_GIFT_ID = "giftId"

        /** Concrete route for one gift. */
        fun routeFor(giftId: String): String = "checkout/$giftId"
    }

    /** B2B destination, only opened by company accounts. */
    data object OrgDashboard : Screen(route = "org_dashboard", titleRes = R.string.org_dashboard)

    /** Store management destination, only opened by admin accounts. */
    data object Admin : Screen(route = "admin", titleRes = R.string.admin_panel)

    /** The bottom bar is only part of the main tabs, never of auth or the B2B panel. */
    val showsBottomBar: Boolean
        get() = this == Home || this == Store || this == Profile

    companion object {

        /** Tabs shown in the bottom bar, in layout order (right to left in RTL). */
        val bottomBarDestinations: List<Screen> = listOf(Home, Store, Profile)

        private val allScreens: List<Screen> = listOf(
            Login, Register, Home, Store, Profile, Invite, GiftDetail, Checkout, OrgDashboard, Admin
        )

        /** Maps a NavHost route back to its destination, or null when it is unknown. */
        fun fromRoute(route: String?): Screen? = allScreens.firstOrNull { it.route == route }
    }
}
