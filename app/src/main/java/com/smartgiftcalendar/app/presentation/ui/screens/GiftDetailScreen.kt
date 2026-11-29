package com.smartgiftcalendar.app.presentation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.presentation.ui.components.EmptyBox
import com.smartgiftcalendar.app.presentation.ui.components.GiftImage
import com.smartgiftcalendar.app.presentation.ui.components.LoadingBox
import com.smartgiftcalendar.app.presentation.ui.components.formatPrice
import com.smartgiftcalendar.app.presentation.viewmodels.GiftDetailUiState
import com.smartgiftcalendar.app.presentation.viewmodels.GiftDetailViewModel

/** Gift details for the id in the navigation arguments. */
@Composable
fun GiftDetailScreen(
    onBack: () -> Unit,
    onProceedToCheckout: (String) -> Unit,
    viewModel: GiftDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    GiftDetailContent(
        uiState = uiState,
        onBack = onBack,
        onProceedToCheckout = onProceedToCheckout
    )
}

/** Stateless gift details, rendered from [uiState]; used by the screenshots too. */
@Composable
fun GiftDetailContent(
    uiState: GiftDetailUiState,
    onBack: () -> Unit,
    onProceedToCheckout: (String) -> Unit,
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
            GiftImage(gift = gift, height = 220.dp)
            Text(gift.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.price_format, formatPrice(gift.price)),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (gift.description.isNotBlank()) {
                Text(gift.description, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onProceedToCheckout(gift.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.proceed_to_checkout))
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.back))
            }
        }
    }
}
