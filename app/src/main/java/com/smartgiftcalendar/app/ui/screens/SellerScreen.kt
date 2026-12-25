package com.smartgiftcalendar.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.compactToman
import com.smartgiftcalendar.app.core.fromPersianDigits
import com.smartgiftcalendar.app.core.toPersianDigits
import com.smartgiftcalendar.app.core.toToman
import com.smartgiftcalendar.app.data.local.ProductImageStore
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.GiftCategory
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.model.giftCategoryLabelRes
import com.smartgiftcalendar.app.data.repository.GiftActionResult
import com.smartgiftcalendar.app.ui.components.AppCard
import com.smartgiftcalendar.app.ui.components.EmptyState
import com.smartgiftcalendar.app.ui.components.GiftImage
import com.smartgiftcalendar.app.ui.components.Pill
import com.smartgiftcalendar.app.ui.components.ScreenIntro
import com.smartgiftcalendar.app.ui.components.SectionHeader
import com.smartgiftcalendar.app.ui.components.jalaliLabel
import com.smartgiftcalendar.app.ui.seller.SellerUiState
import com.smartgiftcalendar.app.ui.seller.messageRes
import com.smartgiftcalendar.app.ui.theme.JoyfulColors
import com.smartgiftcalendar.app.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The shared seller service: the seller's own products, the orders that contain them, and a
 * summary of that activity.
 *
 * It exposes seller capabilities from the account menu and is not a separate panel or home
 * screen. Photos come from the system photo picker and are copied into the app's private
 * storage, so no storage permission is requested.
 */
@Composable
fun SellerScreen(
    uiState: SellerUiState,
    onSaveGift: (
        id: String?,
        name: String,
        description: String,
        price: Long,
        category: String,
        imageUrl: String
    ) -> GiftActionResult,
    onDeactivateGift: (String) -> GiftActionResult,
    onAdvanceOrder: (String) -> Boolean,
    onSelectOrder: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val labels = listOf(
        stringResource(R.string.seller_tab_dashboard),
        stringResource(R.string.seller_tab_products),
        stringResource(R.string.seller_tab_orders)
    )

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            ScreenIntro(
                title = stringResource(R.string.panel_seller_title),
                subtitle = stringResource(R.string.panel_seller_subtitle)
            )
            SellerTabs(labels = labels, selected = selectedTab, onSelect = { selectedTab = it })
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> SellerDashboard(uiState)
                1 -> SellerProducts(
                    uiState = uiState,
                    onSaveGift = onSaveGift,
                    onDeactivateGift = onDeactivateGift
                )
                else -> SellerOrders(
                uiState = uiState,
                onAdvanceOrder = onAdvanceOrder,
                onSelectOrder = onSelectOrder
            )
            }
        }
    }
}

@Composable
private fun SellerTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
private fun SellerDashboard(uiState: SellerUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item {
            AppCard(containerColor = JoyfulColors.roseContainer) {
                Text(
                    text = stringResource(R.string.seller_greeting, uiState.sellerName),
                    style = MaterialTheme.typography.titleMedium,
                    color = JoyfulColors.roseInk
                )
                Text(
                    text = stringResource(R.string.seller_dashboard_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = JoyfulColors.roseInk
                )
            }
        }

        if (uiState.isLoading) {
            item {
                EmptyState(
                    icon = Icons.Filled.ReceiptLong,
                    title = stringResource(R.string.seller_loading),
                    body = stringResource(R.string.seller_dashboard_hint)
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    SellerStat(
                        icon = Icons.Filled.Inventory2,
                        value = uiState.productCount.toPersianDigits(),
                        label = stringResource(R.string.seller_kpi_products),
                        modifier = Modifier.weight(1f)
                    )
                    SellerStat(
                        icon = Icons.Filled.CheckCircle,
                        value = uiState.newOrderCount.toPersianDigits(),
                        label = stringResource(R.string.seller_kpi_new_orders),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    SellerStat(
                        icon = Icons.Filled.ReceiptLong,
                        value = uiState.processingOrderCount.toPersianDigits(),
                        label = stringResource(R.string.seller_kpi_processing_orders),
                        modifier = Modifier.weight(1f)
                    )
                    SellerStat(
                        icon = Icons.Filled.CardGiftcard,
                        value = uiState.completedOrderCount.toPersianDigits(),
                        label = stringResource(R.string.seller_kpi_completed_orders),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                AppCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        text = stringResource(R.string.seller_kpi_sales),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = uiState.salesTotal.compactToman(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            item {
                SectionHeader(title = stringResource(R.string.seller_recent_orders))
            }
            if (uiState.orders.isEmpty()) {
                item {
                    AppCard {
                        Text(
                            text = stringResource(R.string.seller_no_orders),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(uiState.orders.take(3), key = { it.id }) { order ->
                    SellerOrderCard(order = order, compact = true, selected = false)
                }
            }
        }
    }
}

@Composable
private fun SellerStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SellerProducts(
    uiState: SellerUiState,
    onSaveGift: (String?, String, String, Long, String, String) -> GiftActionResult,
    onDeactivateGift: (String) -> GiftActionResult
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingGift by remember { mutableStateOf<Gift?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GiftCategory.FLOWERS.key) }
    var imageUrl by remember { mutableStateOf("") }
    var feedbackRes by remember { mutableStateOf<Int?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) { ProductImageStore.save(context, uri) }
            if (saved == null) {
                feedbackRes = R.string.seller_image_error
                feedbackIsError = true
            } else {
                imageUrl = saved
                feedbackRes = R.string.seller_image_selected
                feedbackIsError = false
            }
        }
    }

    fun fillForm(gift: Gift) {
        editingGift = gift
        name = gift.name
        description = gift.description
        priceText = gift.price.toString()
        category = GiftCategory.fromKey(gift.category).key
        imageUrl = gift.imageUrl
        feedbackRes = null
    }

    fun clearForm() {
        editingGift = null
        name = ""
        description = ""
        priceText = ""
        category = GiftCategory.FLOWERS.key
        imageUrl = ""
        feedbackRes = null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item {
            AppCard {
                Text(
                    text = stringResource(
                        if (editingGift == null) R.string.seller_add_gift else R.string.seller_edit_gift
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
                    singleLine = true,
                    supportingText = { Text(stringResource(R.string.seller_price_hint)) }
                )

                Text(
                    text = stringResource(R.string.seller_category),
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    items(GiftCategory.entries) { item ->
                        val selected = item.key == category
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { category = item.key }
                                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(item.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.seller_photo),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GiftImage(imageUrl = imageUrl, modifier = Modifier.size(72.dp))
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Text(
                            stringResource(
                                if (imageUrl.isBlank()) R.string.seller_pick_photo
                                else R.string.seller_change_photo
                            )
                        )
                    }
                }

                feedbackRes?.let { res ->
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (feedbackIsError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Button(
                        onClick = {
                            val price = priceText.fromPersianDigits()
                                .filter { it.isDigit() }
                                .toLongOrNull()
                            if (name.isBlank() || description.isBlank() ||
                                price == null || price <= 0
                            ) {
                                feedbackRes = R.string.seller_invalid_error
                                feedbackIsError = true
                            } else {
                                val wasEditing = editingGift != null
                                val result = onSaveGift(
                                    editingGift?.id,
                                    name.trim(),
                                    description.trim(),
                                    price,
                                    category,
                                    imageUrl
                                )
                                when (result) {
                                    is GiftActionResult.Success -> {
                                        clearForm()
                                        feedbackRes = if (wasEditing) {
                                            R.string.seller_updated
                                        } else {
                                            R.string.seller_saved
                                        }
                                        feedbackIsError = false
                                    }
                                    is GiftActionResult.Failure -> {
                                        feedbackRes = result.error.messageRes
                                        feedbackIsError = true
                                    }
                                }
                            }
                        }
                    ) {
                        Text(
                            stringResource(
                                if (editingGift == null) R.string.seller_add_gift
                                else R.string.save_changes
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
            SectionHeader(title = stringResource(R.string.seller_my_products))
        }

        if (uiState.isLoading) {
            item {
                EmptyState(
                    icon = Icons.Filled.CardGiftcard,
                    title = stringResource(R.string.seller_loading),
                    body = stringResource(R.string.seller_dashboard_hint)
                )
            }
        } else if (uiState.gifts.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        icon = Icons.Filled.CardGiftcard,
                        title = stringResource(R.string.seller_my_products),
                        body = stringResource(R.string.seller_empty)
                    )
                }
            }
        } else {
            items(uiState.gifts, key = { it.id }) { gift ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GiftImage(imageUrl = gift.imageUrl, modifier = Modifier.size(56.dp))
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = gift.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = gift.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Pill(
                            text = stringResource(gift.category.giftCategoryLabelRes()),
                            container = JoyfulColors.mintContainer,
                            contentColor = JoyfulColors.mintInk
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = gift.price.toToman(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Pill(
                            text = stringResource(R.string.seller_active_badge),
                            container = JoyfulColors.mintContainer,
                            contentColor = JoyfulColors.mintInk
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        TextButton(onClick = { fillForm(gift) }) {
                            Text(stringResource(R.string.edit))
                        }
                        TextButton(
                            onClick = {
                                val result = onDeactivateGift(gift.id)
                                if (result is GiftActionResult.Failure) {
                                    feedbackRes = result.error.messageRes
                                    feedbackIsError = true
                                } else if (editingGift?.id == gift.id) {
                                    clearForm()
                                }
                            }
                        ) {
                            Text(
                                stringResource(R.string.seller_deactivate),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SellerOrders(
    uiState: SellerUiState,
    onAdvanceOrder: (String) -> Boolean,
    onSelectOrder: (String?) -> Unit
) {
    var statusFeedback by remember { mutableStateOf<String?>(null) }
    val successMessage = stringResource(R.string.seller_status_updated)
    val failureMessage = stringResource(R.string.seller_status_update_failed)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        item {
            SectionHeader(title = stringResource(R.string.seller_my_orders))
        }

        if (uiState.isLoading) {
            item {
                EmptyState(
                    icon = Icons.Filled.ReceiptLong,
                    title = stringResource(R.string.seller_loading),
                    body = stringResource(R.string.seller_dashboard_hint)
                )
            }
        } else if (uiState.orders.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.ReceiptLong,
                    title = stringResource(R.string.seller_my_orders),
                    body = stringResource(R.string.seller_no_orders)
                )
            }
        } else {
            val selected = uiState.selectedOrder
            if (selected != null) {
                item {
                    SellerOrderDetailCard(
                        order = selected,
                        onAdvance = {
                            val ok = onAdvanceOrder(selected.id)
                            statusFeedback = if (ok) successMessage else failureMessage
                        },
                        onClose = { onSelectOrder(null) }
                    )
                }
            }

            statusFeedback?.let { message ->
                item {
                    AppCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(text = message, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            items(uiState.orders, key = { it.id }) { order ->
                SellerOrderCard(
                    order = order,
                    compact = false,
                    selected = uiState.selectedOrderId == order.id,
                    onClick = { onSelectOrder(order.id) },
                    onAdvance = {
                        val ok = onAdvanceOrder(order.id)
                        statusFeedback = if (ok) successMessage else failureMessage
                    }
                )
            }
        }
    }
}

@Composable
private fun SellerOrderDetailCard(
    order: Order,
    onAdvance: () -> Unit,
    onClose: () -> Unit
) {
    val nextStatus = when (order.status) {
        OrderStatus.PENDING -> OrderStatus.PROCESSING
        OrderStatus.PROCESSING -> OrderStatus.SHIPPED
        OrderStatus.SHIPPED -> OrderStatus.DELIVERED
        OrderStatus.DELIVERED -> null
    }
    val accent = when (order.status) {
        OrderStatus.PENDING -> JoyfulColors.amberContainer to JoyfulColors.amberInk
        OrderStatus.PROCESSING -> JoyfulColors.skyContainer to JoyfulColors.skyInk
        OrderStatus.SHIPPED -> JoyfulColors.lavenderContainer to JoyfulColors.lavenderInk
        OrderStatus.DELIVERED -> JoyfulColors.mintContainer to JoyfulColors.mintInk
    }

    AppCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.seller_order_details),
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
        }
        DetailRow(label = stringResource(R.string.seller_order_product), value = order.gift.name)
        DetailRow(label = stringResource(R.string.seller_order_customer), value = order.customerName)
        DetailRow(label = stringResource(R.string.seller_order_recipient), value = order.recipientName)
        DetailRow(label = stringResource(R.string.seller_order_amount), value = order.total.toToman())
        DetailRow(label = stringResource(R.string.seller_order_date), value = jalaliLabel(order.createdAt))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = stringResource(R.string.seller_order_status),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Pill(
                text = stringResource(order.status.labelRes),
                container = accent.first,
                contentColor = accent.second
            )
        }
        if (nextStatus != null) {
            Button(onClick = onAdvance, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.advance_order, stringResource(nextStatus.labelRes)))
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SellerOrderCard(
    order: Order,
    compact: Boolean,
    selected: Boolean = false,
    onClick: () -> Unit = {},
    onAdvance: () -> Unit = {}
) {
    val nextStatus = when (order.status) {
        OrderStatus.PENDING -> OrderStatus.PROCESSING
        OrderStatus.PROCESSING -> OrderStatus.SHIPPED
        OrderStatus.SHIPPED -> OrderStatus.DELIVERED
        OrderStatus.DELIVERED -> null
    }
    val accent = when (order.status) {
        OrderStatus.PENDING -> JoyfulColors.amberContainer to JoyfulColors.amberInk
        OrderStatus.PROCESSING -> JoyfulColors.skyContainer to JoyfulColors.skyInk
        OrderStatus.SHIPPED -> JoyfulColors.lavenderContainer to JoyfulColors.lavenderInk
        OrderStatus.DELIVERED -> JoyfulColors.mintContainer to JoyfulColors.mintInk
    }

    AppCard(
        modifier = if (!compact) Modifier.clickable { onClick() } else Modifier,
        containerColor = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GiftImage(imageUrl = order.gift.imageUrl, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.width(Spacing.sm))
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
        if (nextStatus != null && !compact) {
            Button(
                onClick = onAdvance,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.advance_order, stringResource(nextStatus.labelRes)))
            }
        }
        if (order.status == OrderStatus.DELIVERED && !compact) {
            Text(
                text = stringResource(R.string.status_delivered),
                style = MaterialTheme.typography.labelMedium,
                color = JoyfulColors.mintInk
            )
        }
    }
}
