package com.smartgiftcalendar.app.presentation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.presentation.ui.components.EmptyBox
import com.smartgiftcalendar.app.presentation.ui.components.LoadingBox
import com.smartgiftcalendar.app.presentation.ui.components.formatPrice
import com.smartgiftcalendar.app.presentation.viewmodels.CheckoutUiState
import com.smartgiftcalendar.app.presentation.viewmodels.CheckoutViewModel

/**
 * Checkout for the gift in the navigation arguments: recipient, discount code, calculated total and
 * the button that stores the order locally.
 */
@Composable
fun CheckoutScreen(
    onBack: () -> Unit,
    onOrderPlaced: () -> Unit,
    viewModel: CheckoutViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    CheckoutContent(
        uiState = uiState,
        onRecipientChange = viewModel::onRecipientChange,
        onDiscountCodeChange = viewModel::onDiscountCodeChange,
        onApplyDiscount = viewModel::applyDiscount,
        onCompleteOrder = viewModel::placeOrder,
        onBack = onBack,
        onOrderPlaced = onOrderPlaced
    )
}

/** Stateless checkout body, rendered from [uiState]; used by the screenshots too. */
@Composable
fun CheckoutContent(
    uiState: CheckoutUiState,
    onRecipientChange: (String) -> Unit,
    onDiscountCodeChange: (String) -> Unit,
    onApplyDiscount: () -> Unit,
    onCompleteOrder: () -> Unit,
    onBack: () -> Unit,
    onOrderPlaced: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gift = uiState.gift
    when {
        uiState.isLoading -> LoadingBox(modifier = modifier)
        gift == null -> EmptyBox(
            message = stringResource(R.string.gift_not_found),
            modifier = modifier
        )
        else -> Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.checkout), style = MaterialTheme.typography.headlineMedium)

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(gift.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = priceText(gift.price),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (uiState.orderPlaced) {
                Text(
                    text = stringResource(R.string.order_placed, priceText(uiState.totalPrice)),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium
                )
                Button(onClick = onOrderPlaced, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.back_to_home))
                }
            } else {
                OutlinedTextField(
                    value = uiState.recipientName,
                    onValueChange = onRecipientChange,
                    label = { Text(stringResource(R.string.recipient)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.discountInput,
                        onValueChange = onDiscountCodeChange,
                        label = { Text(stringResource(R.string.discount_code)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = onApplyDiscount) {
                        Text(stringResource(R.string.apply))
                    }
                }

                uiState.appliedCode?.let { code ->
                    Text(
                        text = stringResource(
                            R.string.discount_applied,
                            code,
                            uiState.discountPercent
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                uiState.errorRes?.let { errorRes ->
                    Text(
                        text = stringResource(errorRes),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.price_estimate),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(stringResource(R.string.subtotal, priceText(uiState.subtotal)))
                        Text(
                            stringResource(
                                R.string.discount,
                                uiState.discountPercent,
                                priceText(uiState.discountAmount)
                            )
                        )
                        Text(
                            text = stringResource(R.string.total, priceText(uiState.totalPrice)),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Button(
                    onClick = onCompleteOrder,
                    enabled = !uiState.isPlacing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.complete_order))
                }

                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.back))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun priceText(value: Double): String =
    stringResource(R.string.price_format, formatPrice(value))
