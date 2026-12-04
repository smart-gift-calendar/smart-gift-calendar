package com.smartgiftcalendar.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.toPersianDigits
import com.smartgiftcalendar.app.core.toToman
import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.ui.components.AppCard
import com.smartgiftcalendar.app.ui.components.EmptyState
import com.smartgiftcalendar.app.ui.components.ScreenIntro
import com.smartgiftcalendar.app.ui.components.SectionHeader
import com.smartgiftcalendar.app.ui.shop.ShopUiState
import com.smartgiftcalendar.app.ui.theme.Spacing

/**
 * Gift catalogue and order form for the personal panel. Prices, discounts and the final total
 * are computed from the catalogue state, so the estimate always matches what is submitted.
 */
@Composable
fun ShopScreen(
    user: SessionUser,
    uiState: ShopUiState,
    onPlaceOrder: (customerName: String, giftId: String, recipientName: String, discountCode: String) -> Order?,
    modifier: Modifier = Modifier
) {
    var selectedGiftId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var customerName by remember(user.name) { mutableStateOf(user.name) }
    var recipientName by remember { mutableStateOf("") }
    var discountCode by remember(uiState.availableDiscount?.code) {
        mutableStateOf(uiState.availableDiscount?.code ?: "")
    }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var placedOrder by remember { mutableStateOf<Order?>(null) }

    val query = searchQuery.trim()
    val visibleGifts = if (query.isEmpty()) {
        uiState.gifts
    } else {
        uiState.gifts.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
        }
    }
    val selectedGift = uiState.gifts.firstOrNull { it.id == selectedGiftId }
        ?: visibleGifts.firstOrNull()
    val normalizedCode = discountCode.trim()
    val discount = uiState.discountCodes.firstOrNull {
        it.isUsable() && it.code.equals(normalizedCode, ignoreCase = true)
    }
    val subtotal = selectedGift?.price ?: 0L
    val discountAmount = subtotal * (discount?.percent ?: 0) / 100
    val total = subtotal - discountAmount

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item {
            ScreenIntro(
                title = stringResource(R.string.gift_shop),
                subtitle = stringResource(R.string.gift_shop_desc)
            )
        }

        uiState.availableDiscount?.let { available ->
            item {
                AppCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocalOffer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Text(
                            text = stringResource(
                                R.string.invite_discount_available,
                                available.code,
                                available.percent.toString().toPersianDigits()
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.gifts))
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(stringResource(R.string.search_gifts)) },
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

        if (visibleGifts.isEmpty()) {
            item {
                EmptyState(
                    icon = if (query.isEmpty()) Icons.Filled.CardGiftcard else Icons.Filled.Search,
                    title = if (query.isEmpty()) {
                        stringResource(R.string.gifts)
                    } else {
                        stringResource(R.string.no_gift_results)
                    },
                    body = if (query.isEmpty()) {
                        stringResource(R.string.dash_no_occasions_hint)
                    } else {
                        stringResource(R.string.no_gift_results_hint)
                    }
                )
            }
        } else {
            items(visibleGifts, key = { it.id }) { gift ->
                GiftOption(
                    gift = gift,
                    selected = gift.id == selectedGift?.id,
                    onClick = { selectedGiftId = gift.id }
                )
            }
        }

        item {
            AppCard {
                Text(
                    text = stringResource(R.string.order_details),
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text(stringResource(R.string.your_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text(stringResource(R.string.recipient)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = discountCode,
                    onValueChange = { discountCode = it },
                    label = { Text(stringResource(R.string.discount_code)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text(
                    text = stringResource(R.string.price_estimate),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = stringResource(R.string.subtotal, subtotal.toToman()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.discount,
                        (discount?.percent ?: 0).toString().toPersianDigits(),
                        discountAmount.toToman()
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.total, total.toToman()),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                errorRes?.let {
                    Text(
                        text = stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                placedOrder?.let {
                    Text(
                        text = stringResource(R.string.order_placed, it.total.toToman()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Button(
                    onClick = {
                        val gift = selectedGift
                        when {
                            gift == null -> {
                                placedOrder = null
                                errorRes = R.string.select_gift_error
                            }
                            customerName.isBlank() || recipientName.isBlank() -> {
                                placedOrder = null
                                errorRes = R.string.enter_name_recipient_error
                            }
                            else -> {
                                val order = onPlaceOrder(
                                    customerName.trim(),
                                    gift.id,
                                    recipientName.trim(),
                                    discountCode
                                )
                                if (order == null) {
                                    errorRes = R.string.select_gift_error
                                } else {
                                    errorRes = null
                                    placedOrder = order
                                    recipientName = ""
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.place_order))
                }
            }
        }
    }
}

@Composable
private fun GiftOption(gift: Gift, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = gift.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = gift.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = gift.price.toToman(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}
