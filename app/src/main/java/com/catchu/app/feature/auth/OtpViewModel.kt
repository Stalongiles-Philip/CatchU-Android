package com.catchu.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.feature.auth.phone.PhoneProof
import com.catchu.app.feature.auth.phone.PhoneVerifier
import com.catchu.app.feature.auth.phone.SendCodeResult
import com.catchu.app.feature.auth.phone.VerifyCodeResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val OTP_LENGTH = 6

/** [numberConfirmed]: the number is confirmed but the server has not signed in yet, so Verify only tries that again. */
data class OtpUiState(
    val phoneNumber: String,
    val code: String = "",
    val secondsUntilResend: Int = 0,
    val verifying: Boolean = false,
    val resending: Boolean = false,
    val numberConfirmed: Boolean = false,
    val error: UiText? = null
) {
    val canVerify: Boolean get() = (code.length == OTP_LENGTH || numberConfirmed) && !verifying && !resending
    val canResend: Boolean get() = secondsUntilResend == 0 && !resending && !verifying
}

/**
 * The 6-digit code step of phone sign-in, for the [phoneNumber] the code went to. Counts down until
 * another code may be asked for, and signs in by itself if the phone reads the SMS. There is nothing to do
 * on success: the app leaves the sign-in screens when the session is saved.
 */
@HiltViewModel(assistedFactory = OtpViewModel.Factory::class)
class OtpViewModel @AssistedInject constructor(
    @Assisted phoneNumber: String,
    @Assisted resendAfterSeconds: Int,
    private val phoneVerifier: PhoneVerifier,
    private val phoneSignIn: PhoneSignIn
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(phoneNumber: String, resendAfterSeconds: Int): OtpViewModel
    }

    private val _uiState = MutableStateFlow(OtpUiState(phoneNumber))
    val uiState: StateFlow<OtpUiState> = _uiState.asStateFlow()

    private var countdown: Job? = null

    /** Set once the number is confirmed. A code works only once, so trying again sends this instead. */
    private var proof: PhoneProof? = null

    init {
        startCountdown(resendAfterSeconds)
        viewModelScope.launch {
            phoneVerifier.autoVerified(phoneNumber).collect { autoProof ->
                // Unless a code the user typed is already being checked.
                if (!_uiState.value.verifying) confirmed(autoProof)
            }
        }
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
            val confirmedProof = proof
            if (confirmedProof != null) {
                signIn(confirmedProof)
            } else {
                when (val result = phoneVerifier.verifyCode(state.phoneNumber, state.code)) {
                    is VerifyCodeResult.Verified -> confirmed(result.proof)
                    is VerifyCodeResult.Failed ->
                        fail(result.reason.toVerifyError(), clearCode = result.reason.clearsCode)
                }
            }
        }
    }

    /** Asks for a new code once the countdown has run out. */
    fun onResend() {
        val state = _uiState.value
        if (!state.canResend) return
        _uiState.update { it.copy(resending = true, error = null) }
        viewModelScope.launch {
            when (val result = phoneVerifier.sendCode(state.phoneNumber)) {
                is SendCodeResult.CodeSent -> {
                    proof = null
                    _uiState.update { it.copy(resending = false, code = "", numberConfirmed = false) }
                    startCountdown(result.resendAfterSeconds)
                }
                is SendCodeResult.Verified -> {
                    _uiState.update { it.copy(resending = false) }
                    confirmed(result.proof)
                }
                is SendCodeResult.Failed ->
                    _uiState.update { it.copy(resending = false, error = result.reason.toSendError()) }
            }
        }
    }

    private suspend fun confirmed(newProof: PhoneProof) {
        proof = newProof
        _uiState.update { it.copy(verifying = true, numberConfirmed = true, error = null) }
        signIn(newProof)
    }

    private suspend fun signIn(confirmedProof: PhoneProof) {
        when (val result = phoneSignIn.signIn(confirmedProof)) {
            // Stays busy until the screen goes away, so a second tap cannot sign in twice.
            PhoneSignInResult.SignedIn -> Unit
            is PhoneSignInResult.Failed -> {
                if (result.proofRejected) {
                    proof = null
                    _uiState.update { it.copy(numberConfirmed = false) }
                }
                fail(result.error, clearCode = result.proofRejected)
            }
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
