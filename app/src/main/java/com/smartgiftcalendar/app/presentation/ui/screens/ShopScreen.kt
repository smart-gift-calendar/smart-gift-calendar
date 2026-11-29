package com.smartgiftcalendar.app.presentation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.presentation.ui.components.EmptyBox
import com.smartgiftcalendar.app.presentation.ui.components.ErrorBox
import com.smartgiftcalendar.app.presentation.ui.components.GiftImage
import com.smartgiftcalendar.app.presentation.ui.components.LoadingBox
import com.smartgiftcalendar.app.presentation.ui.components.formatPrice
import com.smartgiftcalendar.app.presentation.viewmodels.StoreUiState
import com.smartgiftcalendar.app.presentation.viewmodels.StoreViewModel

/**
 * Store tab: the cached catalogue from [StoreViewModel] as a two-column grid. Tapping a card opens
 * the gift details, where the checkout flow starts.
 */
@Composable
fun ShopScreen(
    onGiftSelected: (String) -> Unit,
    viewModel: StoreViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    ShopContent(
        uiState = uiState,
        onGiftSelected = onGiftSelected,
        onRetry = viewModel::refresh
    )
}

/** Stateless store grid, rendered from [uiState]; used by the screenshots too. */
@Composable
fun ShopContent(
    uiState: StoreUiState,
    onGiftSelected: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        uiState.isLoading -> LoadingBox(modifier = modifier)
        uiState.hasError -> ErrorBox(
            message = stringResource(R.string.store_error),
            modifier = modifier,
            onRetry = onRetry
        )
        uiState.isEmpty -> EmptyBox(
            message = stringResource(R.string.store_empty),
            modifier = modifier
        )
        else -> GiftGrid(
            gifts = uiState.gifts,
            onGiftSelected = onGiftSelected,
            modifier = modifier
        )
    }
}

@Composable
private fun GiftGrid(
    gifts: List<Gift>,
    onGiftSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(stringResource(R.string.gift_shop), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.gift_shop_desc), style = MaterialTheme.typography.bodyMedium)
            }
        }
        items(gifts, key = { it.id }) { gift ->
            GiftCard(gift = gift, onGiftSelected = onGiftSelected)
        }
    }
}

@Composable
private fun GiftCard(gift: Gift, onGiftSelected: (String) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            GiftImage(gift = gift)
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = gift.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.price_format, formatPrice(gift.price)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { onGiftSelected(gift.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.view_details))
                }
            }
        }
    }
}
