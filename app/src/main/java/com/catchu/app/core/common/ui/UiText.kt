package com.catchu.app.core.common.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Text produced by a ViewModel without access to a Context.
 * Resolve it in the UI with [asString] so it follows the device language.
 */
sealed interface UiText {
    data class Dynamic(val value: String) : UiText

    data class Resource(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Dynamic -> value
    is UiText.Resource -> stringResource(id, *args.toTypedArray())
}
