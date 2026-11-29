package com.smartgiftcalendar.app.presentation.ui.components

import java.text.NumberFormat
import java.util.Locale

/** Formats a price with thousands separators, e.g. 3500000.0 becomes "3,500,000". */
fun formatPrice(value: Double): String =
    NumberFormat.getNumberInstance(Locale.US).format(value)
