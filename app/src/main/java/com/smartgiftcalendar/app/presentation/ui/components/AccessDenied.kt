package com.smartgiftcalendar.app.presentation.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.presentation.ui.theme.Spacing

/** Shown when a role opens a destination it is not allowed to use. */
@Composable
fun AccessDenied() {
    Text(
        text = stringResource(R.string.access_denied),
        modifier = Modifier.padding(Spacing.md)
    )
}
