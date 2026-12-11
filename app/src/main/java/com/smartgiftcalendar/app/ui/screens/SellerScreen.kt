package com.smartgiftcalendar.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.compactToman
import com.smartgiftcalendar.app.core.fromPersianDigits
import com.smartgiftcalendar.app.core.toPersianDigits
import com.smartgiftcalendar.app.core.toToman
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.GiftCategory
import com.smartgiftcalendar.app.data.model.giftCategoryLabelRes
import com.smartgiftcalendar.app.ui.components.AppCard
import com.smartgiftcalendar.app.ui.components.EmptyState
import com.smartgiftcalendar.app.ui.components.Pill
import com.smartgiftcalendar.app.ui.components.ScreenIntro
import com.smartgiftcalendar.app.ui.components.SectionHeader
import com.smartgiftcalendar.app.ui.seller.SellerUiState
import com.smartgiftcalendar.app.ui.theme.JoyfulColors
import com.smartgiftcalendar.app.ui.theme.Spacing

/**
 * Seller service reachable from the account menu of all three panels.
 *
 * It is intentionally not a fourth panel or role: the signed-in account lists its own gifts here,
 * and the same [Gift] rows appear in the user shop and the admin catalogue. Prices stay in toman.
 */
@Composable
fun SellerScreen(
    uiState: SellerUiState,
    onSaveGift: (
        id: String?,
        name: String,
        description: String,
        price: Long,
        category: String
    ) -> Unit,
    onDeleteGift: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingGift by remember { mutableStateOf<Gift?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GiftCategory.FLOWERS.key) }
    var feedbackRes by remember { mutableStateOf<Int?>(null) }

    fun fillForm(gift: Gift) {
        editingGift = gift
        name = gift.name
        description = gift.description
        priceText = gift.price.toString()
        category = if (GiftCategory.fromKey(gift.category) == GiftCategory.OTHER &&
            gift.category.isNotBlank()
        ) {
            gift.category
        } else {
            GiftCategory.fromKey(gift.category).key
        }
        feedbackRes = null
    }

    fun clearForm() {
        editingGift = null
        name = ""
        description = ""
        priceText = ""
        category = GiftCategory.FLOWERS.key
        feedbackRes = null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item {
            ScreenIntro(
                title = stringResource(R.string.seller_title),
                subtitle = stringResource(R.string.seller_subtitle)
            )
        }

        item {
            AppCard(containerColor = JoyfulColors.roseContainer) {
                Text(
                    text = stringResource(
                        R.string.seller_summary,
                        uiState.listedCount.toPersianDigits(),
                        uiState.catalogueValue.compactToman()
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = JoyfulColors.roseInk
                )
                Text(
                    text = stringResource(R.string.seller_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = JoyfulColors.roseInk
                )
            }
        }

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
                    value = uiState.sellerName,
                    onValueChange = {},
                    label = { Text(stringResource(R.string.seller_seller_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    readOnly = true,
                    supportingText = { Text(stringResource(R.string.seller_info)) }
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(stringResource(R.string.price_toman)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(
                    text = stringResource(R.string.seller_category),
                    style = MaterialTheme.typography.labelLarge
                )
                // Categories scroll sideways, so every Persian label keeps its full width.
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    items(GiftCategory.entries) { item ->
                        val selected = item.key == category || (
                            item == GiftCategory.OTHER && category !in GiftCategory.entries.map { it.key }
                            )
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
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }
                }

                feedbackRes?.let { res ->
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (res == R.string.seller_invalid_error) {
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
                            if (name.isBlank() || description.isBlank() ||
                                price == null || price <= 0
                            ) {
                                feedbackRes = R.string.seller_invalid_error
                            } else {
                                val wasEditing = editingGift != null
                                onSaveGift(
                                    editingGift?.id,
                                    name.trim(),
                                    description.trim(),
                                    price,
                                    category.trim()
                                )
                                clearForm()
                                feedbackRes = if (wasEditing) {
                                    R.string.seller_updated
                                } else {
                                    R.string.seller_saved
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
            SectionHeader(title = stringResource(R.string.seller_my_gifts))
        }

        if (uiState.gifts.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        icon = Icons.Filled.CardGiftcard,
                        title = stringResource(R.string.seller_my_gifts),
                        body = stringResource(R.string.seller_empty)
                    )
                }
            }
        } else {
            items(uiState.gifts, key = { it.id }) { gift ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = gift.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = gift.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(
                                    R.string.seller_listed_by,
                                    gift.sellerName
                                ),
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
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = gift.price.toToman(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        TextButton(onClick = { fillForm(gift) }) {
                            Text(stringResource(R.string.edit))
                        }
                        TextButton(onClick = { onDeleteGift(gift.id) }) {
                            Text(
                                stringResource(R.string.delete),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
