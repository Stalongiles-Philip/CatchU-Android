package com.catchu.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.FacebookSignInRequest
import com.catchu.app.core.network.model.GoogleSignInRequest
import com.catchu.app.core.session.SessionRepository
import com.catchu.app.feature.auth.social.ProviderResult
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val HTTP_UNAUTHORIZED = 401

enum class SignInMethod(val displayName: String) {
    Google("Google"),
    Facebook("Facebook")
}

/** [busyWith] is the provider in progress; while it is set, every sign-in button is disabled. */
data class SignInUiState(val busyWith: SignInMethod? = null, val error: UiText? = null)

/**
 * Social sign-in. The screen gets a token from Google or Facebook, then this exchanges it for a CatchU
 * session. There is nothing to do on success: the app leaves the sign-in screens when the session is saved.
 */
@HiltViewModel
class SignInViewModel @Inject constructor(
    private val api: CatchUApi,
    private val sessionRepository: SessionRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    /** Returns false if another sign-in is still running, in which case the provider must not be shown. */
    fun onProviderStarted(method: SignInMethod): Boolean {
        if (_uiState.value.busyWith != null) return false
        _uiState.value = SignInUiState(busyWith = method)
        return true
    }

    fun onProviderResult(method: SignInMethod, result: ProviderResult) {
        if (_uiState.value.busyWith != method) return
        when (result) {
            is ProviderResult.Token -> viewModelScope.launch { exchange(method, result.value) }
            ProviderResult.Cancelled -> _uiState.value = SignInUiState()
            ProviderResult.NotConfigured -> fail(method, R.string.auth_sign_in_not_configured)
            is ProviderResult.Failed -> fail(method, R.string.auth_sign_in_provider_failed)
        }
    }

    private suspend fun exchange(method: SignInMethod, token: String) {
        try {
            when (val result = fetchSession(method, token)) {
                // Stays busy until the screen goes away, so a second tap cannot start another sign-in.
                is NetworkResult.Success -> sessionRepository.signIn(result.data)
                is NetworkResult.HttpError -> {
                    // The server did not accept the provider's token.
                    val rejected = result.status == HTTP_UNAUTHORIZED
                    fail(method, if (rejected) R.string.auth_sign_in_rejected else R.string.auth_sign_in_error)
                }
                is NetworkResult.NetworkError -> fail(method, R.string.auth_sign_in_offline)
                is NetworkResult.UnexpectedError -> fail(method, R.string.auth_sign_in_error)
            }
        } catch (_: IOException) {
            // The session could not be saved.
            fail(method, R.string.auth_sign_in_error)
        }
    }

    private suspend fun fetchSession(method: SignInMethod, token: String): NetworkResult<AuthSession> = when (method) {
        SignInMethod.Google -> api.signInWithGoogle(GoogleSignInRequest(idToken = token))
        SignInMethod.Facebook -> api.signInWithFacebook(FacebookSignInRequest(accessToken = token))
    }

    private fun fail(method: SignInMethod, message: Int) {
        _uiState.value = SignInUiState(error = UiText.Resource(message, listOf(method.displayName)))
    }
}
