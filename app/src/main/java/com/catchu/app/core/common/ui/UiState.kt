package com.catchu.app.core.common.ui

/**
 * State of a screen that loads data of type [T].
 *
 * ViewModels expose `StateFlow<UiState<T>>` (or a screen-specific state that contains one), and
 * screens render each case. Data only flows down; user actions flow up as ViewModel calls.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    data class Success<out T>(val data: T) : UiState<T>

    /** [cause] is kept for logging and crash reporting; the UI only shows [message]. */
    data class Error(val message: UiText, val cause: Throwable? = null) : UiState<Nothing>
}
