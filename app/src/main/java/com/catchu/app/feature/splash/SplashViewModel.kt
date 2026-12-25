package com.catchu.app.feature.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiState
import com.catchu.app.core.common.ui.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** How long the brand stays after the account is read: on launch only, not on retry or after an error. */
internal val MIN_SPLASH_DURATION = 1.seconds

@HiltViewModel
class SplashViewModel @Inject constructor(private val startDestinationResolver: StartDestinationResolver) :
    ViewModel() {

    private val _uiState = MutableStateFlow<UiState<StartDestination>>(UiState.Loading)
    val uiState: StateFlow<UiState<StartDestination>> = _uiState.asStateFlow()

    init {
        resolveStartDestination(isLaunch = true)
    }

    fun onRetry() {
        resolveStartDestination(isLaunch = false)
    }

    private fun resolveStartDestination(isLaunch: Boolean) {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                val destination = startDestinationResolver.resolve()
                // Reading the account takes milliseconds, which would only flash the artwork.
                if (isLaunch) delay(MIN_SPLASH_DURATION)
                UiState.Success(destination)
            } catch (e: IOException) {
                UiState.Error(UiText.Resource(R.string.splash_error), cause = e)
            }
        }
    }
}
