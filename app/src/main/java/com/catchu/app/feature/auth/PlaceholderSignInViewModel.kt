package com.catchu.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.OtpRequest
import com.catchu.app.core.network.model.VerifyOtpRequest
import com.catchu.app.core.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val FAKE_OTP = "123456"

/**
 * Stand-in for phone sign-in until Day 5. It sends a made-up code, which only the fake backend of the
 * `mock` flavor accepts. Google and Facebook are real: see [SignInViewModel].
 *
 * There is nothing to do on success: the app leaves the sign-in screens when the session is saved.
 */
@HiltViewModel
class PlaceholderSignInViewModel @Inject constructor(
    private val api: CatchUApi,
    private val sessionRepository: SessionRepository
) : ViewModel() {
    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    private var signInJob: Job? = null

    fun signInWithPhone(phoneNumber: String) = launchSignIn {
        api.requestOtp(OtpRequest(phoneNumber))
        api.verifyOtp(VerifyOtpRequest(phoneNumber, FAKE_OTP))
    }

    private fun launchSignIn(request: suspend () -> NetworkResult<AuthSession>) {
        if (signInJob?.isActive == true) return
        _failed.value = false
        signInJob = viewModelScope.launch {
            _failed.value = try {
                val result = request()
                if (result is NetworkResult.Success) sessionRepository.signIn(result.data)
                result is NetworkResult.Failure
            } catch (_: IOException) {
                true
            }
        }
    }
}
