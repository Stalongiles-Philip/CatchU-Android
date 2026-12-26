package com.catchu.app.feature.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiState
import com.catchu.app.core.common.ui.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class SplashViewModel @Inject constructor(private val startDestinationResolver: StartDestinationResolver) :
    ViewModel() {

    private val _uiState = MutableStateFlow<UiState<StartDestination>>(UiState.Loading)
    val uiState: StateFlow<UiState<StartDestination>> = _uiState.asStateFlow()

    init {
        resolveStartDestination()
    }

    fun onRetry() {
        resolveStartDestination()
    }

    private fun resolveStartDestination() {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                UiState.Success(startDestinationResolver.resolve())
            } catch (e: IOException) {
                UiState.Error(UiText.Resource(R.string.splash_error), cause = e)
            }
        }
    }
}
