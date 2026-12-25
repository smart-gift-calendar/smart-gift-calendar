package com.smartgiftcalendar.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.data.repository.AppRepository
import com.smartgiftcalendar.app.data.repository.GiftActor
import com.smartgiftcalendar.app.ui.admin.AdminViewModel
import com.smartgiftcalendar.app.ui.calendar.CalendarViewModel
import com.smartgiftcalendar.app.ui.company.CompanyViewModel
import com.smartgiftcalendar.app.ui.dashboard.DashboardViewModel
import com.smartgiftcalendar.app.ui.invite.InviteViewModel
import com.smartgiftcalendar.app.ui.seller.SellerViewModel
import com.smartgiftcalendar.app.ui.shop.ShopViewModel

/** Builds every signed-in ViewModel from the same repository, once per navigation entry. */
class AppViewModelFactory(
    private val repository: AppRepository,
    private val user: SessionUser,
    private val rbacRepository: com.smartgiftcalendar.app.data.RbacRepository? = null
) : ViewModelProvider.Factory {

    private val actor = GiftActor(
        userId = user.id.toString(),
        role = user.role,
        name = user.name
    )
    private val sellerActor = actor.copy(sellerService = true)

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
            DashboardViewModel(repository, user.role, user.id.toString()) as T
        modelClass.isAssignableFrom(CalendarViewModel::class.java) ->
            CalendarViewModel(repository) as T
        modelClass.isAssignableFrom(ShopViewModel::class.java) ->
            ShopViewModel(repository) as T
        modelClass.isAssignableFrom(AdminViewModel::class.java) ->
            AdminViewModel(repository, actor, rbacRepository) as T
        modelClass.isAssignableFrom(CompanyViewModel::class.java) ->
            CompanyViewModel(repository, user.id.toString()) as T
        modelClass.isAssignableFrom(InviteViewModel::class.java) ->
            InviteViewModel(repository) as T
        modelClass.isAssignableFrom(SellerViewModel::class.java) ->
            SellerViewModel(repository, sellerActor) as T
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
