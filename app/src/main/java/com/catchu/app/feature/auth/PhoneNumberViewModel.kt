package com.catchu.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.feature.auth.phone.PhoneVerifier
import com.catchu.app.feature.auth.phone.SendCodeResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A code went out to [phoneNumber] (E.164); another may be asked for after [resendAfterSeconds]. */
data class CodeSent(val phoneNumber: String, val resendAfterSeconds: Int)

/** [codeSent] is set once a code went out: the screen then moves on to the code and clears it. */
data class PhoneNumberUiState(
    val country: CountryCode = CountryCode.Default,
    val nationalNumber: String = "",
    val sending: Boolean = false,
    val error: UiText? = null,
    val codeSent: CodeSent? = null
) {
    val isValid: Boolean get() = country.isValid(nationalNumber)

    /** True once the number is long enough to judge and is not a mobile number of [country]. */
    val showInvalid: Boolean get() = nationalNumber.length >= country.nationalLength.first && !isValid

    val canSend: Boolean get() = isValid && !sending
}

/**
 * The mobile number step of phone sign-in: checks the number and has [PhoneVerifier] text a code to it. If the phone
 * confirms the number at once, it signs in without a code.
 */
@HiltViewModel
class PhoneNumberViewModel @Inject constructor(
    private val phoneVerifier: PhoneVerifier,
    private val phoneSignIn: PhoneSignIn
) : ViewModel() {
    private val _uiState = MutableStateFlow(PhoneNumberUiState())
    val uiState: StateFlow<PhoneNumberUiState> = _uiState.asStateFlow()

    fun onCountryChange(country: CountryCode) {
        _uiState.update { it.copy(country = country, error = null) }
    }

    /** Keeps digits only, without the country's dial code, so pasting "+91 98765 43210" works. */
    fun onNumberChange(text: String) {
        _uiState.update {
            val national = text.trim().removePrefix(it.country.dialCode)
            it.copy(nationalNumber = national.filter(Char::isDigit).take(CountryCode.MAX_NATIONAL_LENGTH), error = null)
        }
    }

    /** Does nothing while the number is not valid, or while a request is on its way. */
    fun onSendCode() {
        val state = _uiState.value
        if (!state.canSend) return
        val phoneNumber = state.country.toE164(state.nationalNumber)
        _uiState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            when (val result = phoneVerifier.sendCode(phoneNumber)) {
                is SendCodeResult.CodeSent -> _uiState.update {
                    it.copy(sending = false, codeSent = CodeSent(phoneNumber, result.resendAfterSeconds))
                }
                is SendCodeResult.Verified -> when (val signIn = phoneSignIn.signIn(result.proof)) {
                    // Stays busy until the screen goes away, so a second tap cannot sign in twice.
                    PhoneSignInResult.SignedIn -> Unit
                    is PhoneSignInResult.Failed -> fail(signIn.error)
                }
                is SendCodeResult.Failed -> fail(result.reason.toSendError())
            }
        }
    }

    /** The screen has moved on to the code. */
    fun onCodeSentHandled() {
        _uiState.update { it.copy(codeSent = null) }
    }

    private fun fail(error: UiText) {
        _uiState.update { it.copy(sending = false, error = error) }
    }
}
