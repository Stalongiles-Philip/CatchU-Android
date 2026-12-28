package com.catchu.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the user tells their contacts in step 7. */
enum class Availability { Available, Busy, Away, Custom }

/** The hours of [Availability.Custom]. When [until] is earlier than [from], the range ends the next day. */
data class TimeRange(val from: LocalTime, val until: LocalTime) {
    /** A range needs some length. */
    val isValid: Boolean get() = from != until

    companion object {
        /** An evening, when most people meet. */
        val Default = TimeRange(LocalTime.of(18, 0), LocalTime.of(21, 0))
    }
}

data class OnboardingUiState(
    val availability: Availability = Availability.Available,
    val customRange: TimeRange = TimeRange.Default,
    val finishing: Boolean = false,
    val error: UiText? = null
) {
    val canContinue: Boolean get() = availability != Availability.Custom || customRange.isValid
}

/**
 * Shared by the onboarding steps, for as long as onboarding is on the back stack.
 *
 * The availability is held here only: the server cannot store it yet, so it is lost once onboarding ends.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(private val sessionRepository: SessionRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onAvailabilityChange(availability: Availability) {
        _uiState.update { it.copy(availability = availability) }
    }

    fun onCustomRangeChange(range: TimeRange) {
        _uiState.update { it.copy(customRange = range) }
    }

    /**
     * Step 8: tells the server that onboarding is finished, so it does not show again after the next
     * sign-in. The app then opens the main screens by itself, so on success
     * [OnboardingUiState.finishing] stays true until this screen goes away.
     */
    fun onFinish() {
        if (_uiState.value.finishing) return
        _uiState.update { it.copy(finishing = true, error = null) }
        viewModelScope.launch {
            val error = try {
                when (sessionRepository.completeOnboarding()) {
                    is NetworkResult.Success -> null
                    is NetworkResult.NetworkError -> R.string.onboarding_offline
                    is NetworkResult.HttpError, is NetworkResult.UnexpectedError -> R.string.onboarding_finish_error
                }
            } catch (_: IOException) {
                R.string.onboarding_finish_error
            }
            if (error != null) _uiState.update { it.copy(finishing = false, error = UiText.Resource(error)) }
        }
    }
}
