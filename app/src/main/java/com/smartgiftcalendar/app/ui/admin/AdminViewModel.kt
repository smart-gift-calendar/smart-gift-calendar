package com.smartgiftcalendar.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.RbacRepository
import com.smartgiftcalendar.app.data.local.entity.AuditLog
import com.smartgiftcalendar.app.data.local.entity.Permission
import com.smartgiftcalendar.app.data.local.entity.Role
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppRepository
import com.smartgiftcalendar.app.data.repository.GiftActor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AdminUiState(
    val orders: List<Order> = emptyList(),
    val gifts: List<Gift> = emptyList(),
    val discounts: List<DiscountCode> = emptyList(),
    val users: List<User> = emptyList(),
    val roles: List<Role> = emptyList(),
    val permissions: List<Permission> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val pendingCount: Int = 0,
    val deliveredRevenue: Long = 0,
    val isLoading: Boolean = false
)

/** The shop admin panel: order pipeline, gift catalogue and discount codes. */
class AdminViewModel(
    private val repository: AppRepository,
    private val actor: GiftActor,
    private val rbacRepository: RbacRepository? = null
) : ViewModel() {

    private val usersFlow: Flow<List<User>> =
        rbacRepository?.users() ?: flowOf(emptyList())
    private val rolesFlow: Flow<List<Role>> =
        rbacRepository?.roles() ?: flowOf(emptyList())
    private val permissionsFlow: Flow<List<Permission>> =
        rbacRepository?.permissions() ?: flowOf(emptyList())
    private val auditFlow: Flow<List<AuditLog>> =
        rbacRepository?.auditLogs() ?: flowOf(emptyList())

    private data class RbacSnapshot(
        val users: List<User>,
        val roles: List<Role>,
        val permissions: List<Permission>,
        val auditLogs: List<AuditLog>
    )

    private val rbacState = combine(
        usersFlow,
        rolesFlow,
        permissionsFlow,
        auditFlow
    ) { users, roles, permissions, auditLogs ->
        RbacSnapshot(users, roles, permissions, auditLogs)
    }

    val uiState: StateFlow<AdminUiState> = combine(
        repository.state,
        repository.isRestored,
        rbacState
    ) { state, restored, rbac ->
        AdminUiState(
            orders = state.orders,
            gifts = state.gifts,
            discounts = state.discountCodes,
            users = rbac.users,
            roles = rbac.roles,
            permissions = rbac.permissions,
            auditLogs = rbac.auditLogs,
            pendingCount = state.orders.count { it.status == OrderStatus.PENDING },
            deliveredRevenue = state.orders
                .filter { it.status == OrderStatus.DELIVERED }
                .sumOf { it.total },
            isLoading = !restored
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AdminUiState(isLoading = true)
    )

    fun updateStatus(orderId: String, status: OrderStatus) {
        repository.updateOrderStatus(actor, orderId, status)
    }

    fun saveGift(
        id: String?,
        name: String,
        description: String,
        price: Long,
        category: String,
        sellerName: String
    ) {
        if (id == null) {
            repository.addGift(actor, name, description, price, category)
        } else {
            repository.updateGift(actor, id, name, description, price, category)
        }
    }

    fun deleteGift(id: String) {
        repository.deactivateGift(actor, id)
    }

    fun createDiscount(code: String, percent: Int, expiryDate: LocalDate): Boolean =
        repository.addDiscountCode(code, percent, expiryDate)

    fun addUser(name: String, email: String, password: String, roleName: String) {
        viewModelScope.launch {
            rbacRepository?.addUser(actor.userId?.toLongOrNull(), name, email, password, roleName)
        }
    }

    fun assignRole(userId: Long, roleId: Long) {
        viewModelScope.launch {
            rbacRepository?.assignRole(actor.userId?.toLongOrNull(), userId, roleId)
        }
    }

    fun removeRole(userId: Long, roleId: Long) {
        viewModelScope.launch {
            rbacRepository?.removeRole(actor.userId?.toLongOrNull(), userId, roleId)
        }
    }

    fun createRole(name: String, permissionCodes: List<String>) {
        viewModelScope.launch {
            rbacRepository?.createRole(actor.userId?.toLongOrNull(), name, permissionCodes)
        }
    }

    fun setUserActive(userId: Long, active: Boolean) {
        viewModelScope.launch {
            rbacRepository?.setActive(actor.userId?.toLongOrNull(), userId, active)
        }
    }

}
