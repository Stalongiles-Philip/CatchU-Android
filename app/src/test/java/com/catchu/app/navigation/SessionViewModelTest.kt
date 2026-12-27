package com.catchu.app.navigation

import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.session.AuthState
import com.catchu.app.core.session.DefaultSessionRepository
import com.catchu.app.core.session.Session
import com.catchu.app.feature.auth.social.ProviderSignOut
import com.catchu.app.testing.InMemoryDataStore
import com.catchu.app.testing.MainDispatcherRule
import com.catchu.app.testing.unusedApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val stored = Session("user-1", "access", "refresh", onboardingCompleted = true)
    private val store = InMemoryDataStore<Session?>(stored)
    private val revoked = mutableListOf<String>()

    /** One entry per call to [ProviderSignOut]: whether the session was already gone at that point. */
    private val providerSignOuts = mutableListOf<Boolean>()

    private val api = object : CatchUApi by unusedApi() {
        override suspend fun logout(request: RefreshTokenRequest): NetworkResult<Unit> {
            revoked += request.refreshToken
            return NetworkResult.Success(Unit)
        }
    }

    // Built on first use, inside a test: the constructor starts reading the session on
    // Dispatchers.Main, which MainDispatcherRule replaces only once the test starts.
    private val viewModel: SessionViewModel by lazy {
        val providerSignOut = ProviderSignOut { providerSignOuts += store.value == null }
        SessionViewModel(DefaultSessionRepository(store, api), providerSignOut)
    }

    @Test
    fun `auth state is null until the stored session has been read`() = runTest {
        assertNull(viewModel.authState.value)

        runCurrent()

        assertEquals(AuthState.SignedIn("user-1", onboardingCompleted = true), viewModel.authState.value)
    }

    @Test
    fun `signing out revokes the refresh token, clears the session and forgets the providers`() = runTest {
        viewModel.onSignOut()
        runCurrent()

        assertEquals(listOf("refresh"), revoked)
        assertNull(store.value)
        assertEquals(listOf(true), providerSignOuts)
        assertEquals(AuthState.SignedOut, viewModel.authState.value)
    }

    @Test
    fun `a second tap while signing out does nothing`() = runTest {
        viewModel.onSignOut()
        viewModel.onSignOut()
        runCurrent()

        assertEquals(listOf("refresh"), revoked)
        assertEquals(listOf(true), providerSignOuts)
    }
}
