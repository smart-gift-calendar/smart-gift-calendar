package com.smartgiftcalendar.app.presentation.components

import androidx.annotation.StringRes

/**
 * Text produced by a ViewModel without holding a `Context`.
 *
 * Screens resolve a [Resource] with `stringResource` and render a [Plain] value as it is.
 */
sealed interface UiText {

    data class Plain(val text: String) : UiText

    data class Resource(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList()
    ) : UiText
}
