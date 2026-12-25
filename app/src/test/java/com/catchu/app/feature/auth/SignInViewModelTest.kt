package com.catchu.app.feature.auth

import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.FacebookSignInRequest
import com.catchu.app.core.network.model.GoogleSignInRequest
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.User
import com.catchu.app.core.session.DefaultSessionRepository
import com.catchu.app.core.session.Session
import com.catchu.app.feature.auth.social.ProviderResult
import com.catchu.app.testing.InMemoryDataStore
import com.catchu.app.testing.MainDispatcherRule
import com.catchu.app.testing.unusedApi
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SignInViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val store = InMemoryDataStore<Session?>(null)
    private val sentTokens = mutableListOf<String>()
    private var answer: NetworkResult<AuthSession> = NetworkResult.Success(authSession)

    private val api = object : CatchUApi by unusedApi() {
        override suspend fun signInWithGoogle(request: GoogleSignInRequest): NetworkResult<AuthSession> {
            sentTokens += "google:${request.idToken}"
            return answer
        }

        override suspend fun signInWithFacebook(request: FacebookSignInRequest): NetworkResult<AuthSession> {
            sentTokens += "facebook:${request.accessToken}"
            return answer
        }
    }

    private val viewModel = SignInViewModel(api, DefaultSessionRepository(store, api))

    @Test
    fun `exchanges the Google token for a session and stays busy`() = runTest {
        assertTrue(viewModel.onProviderStarted(SignInMethod.Google))
        viewModel.onProviderResult(SignInMethod.Google, ProviderResult.Token("id-token"))
        runCurrent()

        assertEquals(listOf("google:id-token"), sentTokens)
        assertEquals("user-1", store.value?.userId)
        assertEquals(SignInUiState(busyWith = SignInMethod.Google), viewModel.uiState.value)
    }

    @Test
    fun `exchanges the Facebook token with the Facebook endpoint`() = runTest {
        viewModel.onProviderStarted(SignInMethod.Facebook)
        viewModel.onProviderResult(SignInMethod.Facebook, ProviderResult.Token("access-token"))
        runCurrent()

        assertEquals(listOf("facebook:access-token"), sentTokens)
        assertEquals("user-1", store.value?.userId)
    }

    @Test
    fun `starts only one sign-in at a time`() = runTest {
        assertTrue(viewModel.onProviderStarted(SignInMethod.Google))

        assertFalse(viewModel.onProviderStarted(SignInMethod.Facebook))
        viewModel.onProviderResult(SignInMethod.Facebook, ProviderResult.Token("late"))
        runCurrent()

        assertEquals(emptyList<String>(), sentTokens)
        assertEquals(SignInMethod.Google, viewModel.uiState.value.busyWith)
    }

    @Test
    fun `cancelling unlocks the buttons without an error`() = runTest {
        viewModel.onProviderStarted(SignInMethod.Google)

        viewModel.onProviderResult(SignInMethod.Google, ProviderResult.Cancelled)

        assertEquals(SignInUiState(), viewModel.uiState.value)
        assertTrue(viewModel.onProviderStarted(SignInMethod.Facebook))
    }

    @Test
    fun `explains each failure and unlocks the buttons`() = runTest {
        assertEquals(R.string.auth_sign_in_not_configured, errorFor(ProviderResult.NotConfigured))
        assertEquals(R.string.auth_sign_in_provider_failed, errorFor(ProviderResult.Failed(IllegalStateException())))

        answer = NetworkResult.HttpError(status = 401, problem = null)
        assertEquals(R.string.auth_sign_in_rejected, errorFor(ProviderResult.Token("t")))

        answer = NetworkResult.HttpError(status = 503, problem = null)
        assertEquals(R.string.auth_sign_in_error, errorFor(ProviderResult.Token("t")))

        answer = NetworkResult.NetworkError(IOException("offline"))
        assertEquals(R.string.auth_sign_in_offline, errorFor(ProviderResult.Token("t")))

        assertNull(store.value)
    }

    @Test
    fun `names the provider in the error`() = runTest {
        viewModel.onProviderStarted(SignInMethod.Facebook)
        viewModel.onProviderResult(SignInMethod.Facebook, ProviderResult.NotConfigured)

        assertEquals(
            SignInUiState(error = UiText.Resource(R.string.auth_sign_in_not_configured, listOf("Facebook"))),
            viewModel.uiState.value
        )
    }

    @Test
    fun `keeps tokens out of logs`() {
        assertEquals("Token(██)", ProviderResult.Token("secret").toString())
    }

    private fun TestScope.errorFor(result: ProviderResult): Int {
        assertTrue(viewModel.onProviderStarted(SignInMethod.Google))
        viewModel.onProviderResult(SignInMethod.Google, result)
        runCurrent()
        val state = viewModel.uiState.value
        assertNull("buttons stay locked after a failure", state.busyWith)
        return (state.error as UiText.Resource).id
    }

    private companion object {
        val authSession = AuthSession(
            TokenPair("access", "refresh", 900),
            User("user-1", onboardingCompleted = true, identities = emptyList()),
            isNewUser = false
        )
    }
}
