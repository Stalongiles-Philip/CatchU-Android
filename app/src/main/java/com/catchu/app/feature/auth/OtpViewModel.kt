package com.catchu.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.OtpRequest
import com.catchu.app.core.network.model.VerifyOtpRequest
import com.catchu.app.core.session.SessionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val OTP_LENGTH = 6

data class OtpUiState(
    val phoneNumber: String,
    val code: String = "",
    val secondsUntilResend: Int = 0,
    val verifying: Boolean = false,
    val resending: Boolean = false,
    val error: UiText? = null
) {
    val canVerify: Boolean get() = code.length == OTP_LENGTH && !verifying
    val canResend: Boolean get() = secondsUntilResend == 0 && !resending && !verifying
}

/**
 * The 6-digit code step of phone sign-in, for the [phoneNumber] the code went to. Counts down until
 * another code may be asked for. There is nothing to do on success: the app leaves the sign-in screens
 * when the session is saved.
 */
@HiltViewModel(assistedFactory = OtpViewModel.Factory::class)
class OtpViewModel @AssistedInject constructor(
    @Assisted phoneNumber: String,
    @Assisted resendAfterSeconds: Int,
    private val api: CatchUApi,
    private val sessionRepository: SessionRepository
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(phoneNumber: String, resendAfterSeconds: Int): OtpViewModel
    }

    private val _uiState = MutableStateFlow(OtpUiState(phoneNumber))
    val uiState: StateFlow<OtpUiState> = _uiState.asStateFlow()

    private var countdown: Job? = null

    init {
        startCountdown(resendAfterSeconds)
    }

    /** Keeps up to six digits, so a pasted or autofilled code works. */
    fun onCodeChange(text: String) {
        val code = text.filter(Char::isDigit).take(OTP_LENGTH)
        _uiState.update { it.copy(code = code, error = null) }
    }

    /** Does nothing until all six digits are in, or while a check is on its way. */
    fun onVerify() {
        val state = _uiState.value
        if (!state.canVerify) return
        _uiState.update { it.copy(verifying = true, error = null) }
        viewModelScope.launch {
            when (val result = api.verifyOtp(VerifyOtpRequest(state.phoneNumber, state.code))) {
                // Stays busy until the screen goes away, so a second tap cannot sign in twice.
                is NetworkResult.Success -> saveSession(result.data)
                // A code the server turned down can't be used again, so the boxes empty for the next one.
                is NetworkResult.HttpError -> fail(result.toVerifyError(), clearCode = true)
                is NetworkResult.NetworkError, is NetworkResult.UnexpectedError -> fail(result.toVerifyError())
            }
        }
    }

    /** Asks for a new code once the countdown has run out. */
    fun onResend() {
        val state = _uiState.value
        if (!state.canResend) return
        _uiState.update { it.copy(resending = true, error = null) }
        viewModelScope.launch {
            when (val result = api.requestOtp(OtpRequest(state.phoneNumber))) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(resending = false, code = "") }
                    startCountdown(result.data.resendAfterSeconds)
                }
                is NetworkResult.Failure -> {
                    _uiState.update { it.copy(resending = false, error = result.toCodeRequestError()) }
                    result.retryAfterSeconds()?.let { startCountdown(it) }
                }
            }
        }
    }

    private suspend fun saveSession(session: AuthSession) {
        try {
            sessionRepository.signIn(session)
        } catch (_: IOException) {
            fail(UiText.Resource(R.string.auth_sign_in_error))
        }
    }

    private fun fail(error: UiText, clearCode: Boolean = false) {
        _uiState.update { it.copy(verifying = false, error = error, code = if (clearCode) "" else it.code) }
    }

    private fun startCountdown(seconds: Int) {
        countdown?.cancel()
        _uiState.update { it.copy(secondsUntilResend = seconds.coerceAtLeast(0)) }
        countdown = viewModelScope.launch {
            while (_uiState.value.secondsUntilResend > 0) {
                delay(1.seconds)
                _uiState.update { it.copy(secondsUntilResend = it.secondsUntilResend - 1) }
            }
        }
    }
}
