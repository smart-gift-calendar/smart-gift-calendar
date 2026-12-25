package com.smartgiftcalendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.DateInput
import com.smartgiftcalendar.app.core.compactToman
import com.smartgiftcalendar.app.core.fromPersianDigits
import com.smartgiftcalendar.app.core.toPersianDigits
import com.smartgiftcalendar.app.core.toToman
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.local.entity.AuditLog
import com.smartgiftcalendar.app.data.local.entity.Permission
import com.smartgiftcalendar.app.data.local.entity.Role
import com.smartgiftcalendar.app.data.local.entity.User
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.ui.admin.AdminUiState
import com.smartgiftcalendar.app.ui.components.AppCard
import com.smartgiftcalendar.app.ui.components.EmptyState
import com.smartgiftcalendar.app.ui.components.GiftImage
import com.smartgiftcalendar.app.ui.components.LoadingPanel
import com.smartgiftcalendar.app.ui.components.Pill
import com.smartgiftcalendar.app.ui.components.ScreenIntro
import com.smartgiftcalendar.app.ui.components.SectionHeader
import com.smartgiftcalendar.app.ui.components.jalaliLabel
import com.smartgiftcalendar.app.ui.theme.JoyfulColors
import com.smartgiftcalendar.app.ui.theme.Spacing
import java.time.LocalDate

/**
 * Shop admin panel: the order pipeline, the gift catalogue and discount codes. Each section is a
 * tab, and every action goes back through the ViewModel so the dashboard stays in sync.
 */
@Composable
fun AdminScreen(
    uiState: AdminUiState,
    onUpdateStatus: (orderId: String, status: OrderStatus) -> Unit,
    onSaveGift: (
        id: String?,
        name: String,
        description: String,
        price: Long,
        category: String,
        sellerName: String
    ) -> Unit,
    onDeleteGift: (id: String) -> Unit,
    onCreateDiscount: (code: String, percent: Int, expiryDate: LocalDate) -> Boolean,
    onAddUser: (name: String, email: String, password: String, roleName: String) -> Unit = { _, _, _, _ -> },
    onAssignRole: (userId: Long, roleId: Long) -> Unit = { _, _ -> },
    onRemoveRole: (userId: Long, roleId: Long) -> Unit = { _, _ -> },
    onCreateRole: (name: String, permissionCodes: List<String>) -> Unit = { _, _ -> },
    onSetUserActive: (userId: Long, active: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val labels = listOf(
        stringResource(R.string.orders),
        stringResource(R.string.gifts),
        stringResource(R.string.discount_codes),
        stringResource(R.string.users)
    )

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            ScreenIntro(
                title = stringResource(R.string.admin_panel_title),
                subtitle = stringResource(R.string.admin_panel_subtitle)
            )
            if (!uiState.isLoading) {
                AdminKpis(uiState)
            }
        }

        if (uiState.isLoading) {
            LoadingPanel(modifier = Modifier.padding(horizontal = Spacing.md))
        } else {
            SegmentedTabs(labels = labels, selected = selectedTab, onSelect = { selectedTab = it })

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> OrdersTab(uiState.orders, onUpdateStatus)
                    1 -> GiftsTab(
                        gifts = uiState.gifts,
                        onSaveGift = onSaveGift,
                        onDeleteGift = onDeleteGift
                    )
                    2 -> DiscountsTab(
                        discounts = uiState.discounts,
                        onCreateDiscount = onCreateDiscount
                    )
                    else -> UsersTab(
                        users = uiState.users,
                        roles = uiState.roles,
                        permissions = uiState.permissions,
                        auditLogs = uiState.auditLogs,
                        onAddUser = onAddUser,
                        onAssignRole = onAssignRole,
                        onRemoveRole = onRemoveRole,
                        onCreateRole = onCreateRole,
                        onSetUserActive = onSetUserActive
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminKpis(uiState: AdminUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        AdminStat(
            icon = Icons.Filled.ReceiptLong,
            value = uiState.orders.size.toPersianDigits(),
            label = stringResource(R.string.orders),
            modifier = Modifier.weight(1f)
        )
        AdminStat(
            icon = Icons.Filled.LocalOffer,
            value = uiState.pendingCount.toPersianDigits(),
            label = stringResource(R.string.dash_kpi_pending),
            modifier = Modifier.weight(1f)
        )
        AdminStat(
            icon = Icons.Filled.CheckCircle,
            value = uiState.deliveredRevenue.compactToman(),
            label = stringResource(R.string.dash_kpi_revenue),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AdminStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SegmentedTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun OrdersTab(orders: List<Order>, onUpdateStatus: (String, OrderStatus) -> Unit) {
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val query = searchQuery.trim()
    val visibleOrders = orders.filter { order ->
        (statusFilter == null || order.status == statusFilter) &&
            (
                query.isEmpty() ||
                    order.customerName.contains(query, ignoreCase = true) ||
                    order.recipientName.contains(query, ignoreCase = true) ||
                    order.gift.name.contains(query, ignoreCase = true)
                )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(stringResource(R.string.search_orders)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                OrderFilterChip(
                    label = stringResource(R.string.all_orders_filter),
                    selected = statusFilter == null,
                    onClick = { statusFilter = null }
                )
                OrderStatus.entries.forEach { status ->
                    OrderFilterChip(
                        label = stringResource(status.labelRes),
                        selected = statusFilter == status,
                        onClick = { statusFilter = status }
                    )
                }
            }
        }

        if (visibleOrders.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.ReceiptLong,
                    title = if (orders.isEmpty()) {
                        stringResource(R.string.dash_no_orders)
                    } else {
                        stringResource(R.string.no_order_results)
                    },
                    body = if (orders.isEmpty()) {
                        stringResource(R.string.admin_panel_subtitle)
                    } else {
                        stringResource(R.string.no_order_results_hint)
                    }
                )
            }
        } else {
            items(visibleOrders, key = { it.id }) { order ->
                AdminOrderCard(order = order, onUpdateStatus = onUpdateStatus)
            }
        }
    }
}

@Composable
private fun OrderFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AdminOrderCard(order: Order, onUpdateStatus: (String, OrderStatus) -> Unit) {
    val accent = adminStatusAccent(order.status)
    val nextStatus = when (order.status) {
        OrderStatus.PENDING -> OrderStatus.PROCESSING
        OrderStatus.PROCESSING -> OrderStatus.SHIPPED
        OrderStatus.SHIPPED -> OrderStatus.DELIVERED
        OrderStatus.DELIVERED -> null
    }

    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.gift_for_recipient,
                        order.gift.name,
                        order.recipientName
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.customer_label, order.customerName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Pill(
                text = stringResource(order.status.labelRes),
                container = accent.first,
                contentColor = accent.second
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = order.total.toToman(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = jalaliLabel(order.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (nextStatus != null) {
            Button(
                onClick = { onUpdateStatus(order.id, nextStatus) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.advance_order, stringResource(nextStatus.labelRes)))
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = JoyfulColors.mintInk,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.status_delivered),
                    style = MaterialTheme.typography.labelMedium,
                    color = JoyfulColors.mintInk
                )
            }
        }
    }
}

@Composable
private fun GiftsTab(
    gifts: List<Gift>,
    onSaveGift: (String?, String, String, Long, String, String) -> Unit,
    onDeleteGift: (String) -> Unit
) {
    var editingGift by remember { mutableStateOf<Gift?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var feedbackRes by remember { mutableStateOf<Int?>(null) }

    fun fillForm(gift: Gift) {
        editingGift = gift
        name = gift.name
        description = gift.description
        priceText = gift.price.toString()
        feedbackRes = null
    }

    fun clearForm() {
        editingGift = null
        name = ""
        description = ""
        priceText = ""
        feedbackRes = null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        item {
            AppCard {
                Text(
                    text = stringResource(
                        if (editingGift == null) R.string.add_gift else R.string.edit_gift
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.gift_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.description)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(stringResource(R.string.price_toman)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                feedbackRes?.let {
                    Text(
                        text = stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (it == R.string.invalid_gift_error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Button(
                        onClick = {
                            val price = priceText.fromPersianDigits()
                                .filter { it.isDigit() }
                                .toLongOrNull()
                            if (name.isBlank() || description.isBlank() || price == null || price <= 0) {
                                feedbackRes = R.string.invalid_gift_error
                            } else {
                                onSaveGift(
                                    editingGift?.id,
                                    name.trim(),
                                    description.trim(),
                                    price,
                                    editingGift?.category.orEmpty(),
                                    editingGift?.sellerName ?: DEFAULT_SELLER_NAME
                                )
                                feedbackRes = if (editingGift == null) {
                                    R.string.gift_added
                                } else {
                                    R.string.gift_updated
                                }
                                editingGift = null
                                name = ""
                                description = ""
                                priceText = ""
                            }
                        }
                    ) {
                        Text(
                            stringResource(
                                if (editingGift == null) R.string.add_gift else R.string.save_changes
                            )
                        )
                    }
                    if (editingGift != null) {
                        TextButton(onClick = { clearForm() }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.gifts))
        }

        items(gifts, key = { it.id }) { gift ->
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GiftImage(imageUrl = gift.imageUrl, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = gift.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = gift.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = gift.price.toToman(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    TextButton(onClick = { fillForm(gift) }) {
                        Text(stringResource(R.string.edit))
                    }
                    TextButton(onClick = { onDeleteGift(gift.id) }) {
                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscountsTab(
    discounts: List<DiscountCode>,
    onCreateDiscount: (String, Int, LocalDate) -> Boolean
) {
    var code by remember { mutableStateOf("") }
    var percentText by remember { mutableStateOf("") }
    var expiryText by remember { mutableStateOf("") }
    var feedbackRes by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        item {
            AppCard {
                Text(
                    text = stringResource(R.string.create_discount_code),
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(stringResource(R.string.code)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = percentText,
                    onValueChange = { percentText = it },
                    label = { Text(stringResource(R.string.percent)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = expiryText,
                    onValueChange = { expiryText = it },
                    label = { Text(stringResource(R.string.expiry_date_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                feedbackRes?.let {
                    Text(
                        text = stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (it == R.string.discount_code_created) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
                Button(
                    onClick = {
                        val percent = percentText.fromPersianDigits().trim().toIntOrNull()
                        val expiry = DateInput.parse(expiryText)
                        when {
                            code.isBlank() || percent == null || percent !in 1..100 || expiry == null ->
                                feedbackRes = R.string.invalid_discount_error
                            onCreateDiscount(code.trim(), percent, expiry) -> {
                                feedbackRes = R.string.discount_code_created
                                code = ""
                                percentText = ""
                                expiryText = ""
                            }
                            else -> feedbackRes = R.string.discount_code_exists
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.create_code))
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.discount_codes))
        }

        items(discounts, key = { it.code }) { discount ->
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = discount.code,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(
                                R.string.expiry_date_label,
                                jalaliLabel(discount.expiryDate)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Pill(
                        text = stringResource(
                            R.string.percent_off,
                            discount.percent.toString().toPersianDigits()
                        ),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun UsersTab(
    users: List<User>,
    roles: List<Role>,
    permissions: List<Permission>,
    auditLogs: List<AuditLog>,
    onAddUser: (String, String, String, String) -> Unit,
    onAssignRole: (Long, Long) -> Unit,
    onRemoveRole: (Long, Long) -> Unit,
    onCreateRole: (String, List<String>) -> Unit,
    onSetUserActive: (Long, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var roleName by remember { mutableStateOf("") }
    var newRoleName by remember { mutableStateOf("") }
    var newRolePermissions by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        item {
            AppCard {
                Text(text = stringResource(R.string.add_user), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.user_name)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(stringResource(R.string.user_email)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(stringResource(R.string.user_password)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = roleName, onValueChange = { roleName = it }, label = { Text(stringResource(R.string.user_role_name)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(onClick = {
                    if (name.isNotBlank() && email.isNotBlank() && password.isNotBlank() && roleName.isNotBlank()) {
                        onAddUser(name.trim(), email.trim(), password, roleName.trim())
                        name = ""
                        email = ""
                        password = ""
                        roleName = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.add_user))
                }
            }
        }

        item {
            AppCard {
                Text(text = stringResource(R.string.create_role), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = newRoleName, onValueChange = { newRoleName = it }, label = { Text(stringResource(R.string.role_name)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = newRolePermissions, onValueChange = { newRolePermissions = it }, label = { Text(stringResource(R.string.permission_codes)) }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (newRoleName.isNotBlank()) {
                        onCreateRole(
                            newRoleName.trim(),
                            newRolePermissions.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        )
                        newRoleName = ""
                        newRolePermissions = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.create_role))
                }
            }
        }

        item { SectionHeader(title = stringResource(R.string.users)) }
        if (users.isEmpty()) {
            item { EmptyState(icon = Icons.Filled.Search, title = stringResource(R.string.no_users), body = "") }
        } else {
            items(users, key = { it.id }) { user ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = user.name, style = MaterialTheme.typography.titleMedium)
                            Text(text = user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = if (user.isActive) stringResource(R.string.active) else stringResource(R.string.inactive), style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { onSetUserActive(user.id, !user.isActive) }) {
                            Text(if (user.isActive) stringResource(R.string.inactive) else stringResource(R.string.active))
                        }
                    }
                    roles.forEach { role ->
                        val assigned = false
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Text(text = role.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onAssignRole(user.id, role.id) }) {
                                Text(stringResource(R.string.assign_role))
                            }
                            TextButton(onClick = { onRemoveRole(user.id, role.id) }) {
                                Text(stringResource(R.string.remove_role))
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = stringResource(R.string.roles)) }
        if (roles.isEmpty()) {
            item { EmptyState(icon = Icons.Filled.Search, title = stringResource(R.string.no_roles), body = "") }
        } else {
            items(roles, key = { it.id }) { role ->
                AppCard {
                    Text(text = role.name, style = MaterialTheme.typography.titleMedium)
                    Text(text = role.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item { SectionHeader(title = stringResource(R.string.audit_logs)) }
        items(auditLogs, key = { it.id }) { log ->
            AppCard {
                Text(text = log.action, style = MaterialTheme.typography.titleSmall)
                Text(text = "${log.targetType} #${log.targetId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = log.details, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun adminStatusAccent(status: OrderStatus): Pair<Color, Color> = when (status) {
    OrderStatus.PENDING -> JoyfulColors.amberContainer to JoyfulColors.amberInk
    OrderStatus.PROCESSING -> JoyfulColors.skyContainer to JoyfulColors.skyInk
    OrderStatus.SHIPPED -> JoyfulColors.lavenderContainer to JoyfulColors.lavenderInk
    OrderStatus.DELIVERED -> JoyfulColors.mintContainer to JoyfulColors.mintInk
}
