package com.smartgiftcalendar.app.core

/**
 * Formatting helpers for Persian text: digits, grouped numbers and the toman currency.
 *
 * The UI never calls `String.format` directly, so every number in the app goes through this
 * file and stays consistent (Persian digits, Persian thousands separator, toman unit).
 */

private const val PERSIAN_ZERO = '\u06F0'
private const val ARABIC_ZERO = '\u0660'
private const val THOUSANDS_SEPARATOR = '\u066C'

/** Rewrites every Latin digit in [this] as its Persian counterpart. */
fun String.toPersianDigits(): String = buildString(length) {
    for (character in this@toPersianDigits) {
        append(if (character in '0'..'9') PERSIAN_ZERO + (character - '0') else character)
    }
}

fun Int.toPersianDigits(): String = toString().toPersianDigits()

fun Long.toPersianDigits(): String = toString().toPersianDigits()

/** Turns Persian or Arabic digits back into Latin ones, so typed numbers can be parsed. */
fun String.fromPersianDigits(): String = buildString(length) {
    for (character in this@fromPersianDigits) {
        append(
            when (character) {
                in PERSIAN_ZERO..'\u06F9' -> '0' + (character - PERSIAN_ZERO)
                in ARABIC_ZERO..'\u0669' -> '0' + (character - ARABIC_ZERO)
                else -> character
            }
        )
    }
}

/** Groups the number in threes, such as 3500000 -> "۳٬۵۰۰٬۰۰۰". */
fun Long.tomanAmount(): String {
    val grouped = toString()
        .reversed()
        .chunked(3)
        .joinToString(THOUSANDS_SEPARATOR.toString())
        .reversed()
    return grouped.toPersianDigits()
}

/** The amount followed by the toman unit, such as "۳٬۵۰۰٬۰۰۰ تومان". */
fun Long.toToman(): String = "${tomanAmount()} تومان"

/** A short form for tight spaces: millions become "۳٫۵ میلیون". */
fun Long.compactToman(): String = when {
    this >= 1_000_000 -> {
        val millions = this / 100_000 / 10.0
        val text = if (millions % 1.0 == 0.0) millions.toLong().toString() else millions.toString()
        "${text.toPersianDigits().replace('.', '٫')} میلیون"
    }
    else -> tomanAmount()
}
