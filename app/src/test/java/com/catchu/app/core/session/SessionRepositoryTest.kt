package com.catchu.app.core.session

import app.cash.turbine.test
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.UpdateMeRequest
import com.catchu.app.core.network.model.User
import com.catchu.app.testing.InMemoryDataStore
import com.catchu.app.testing.unusedApi
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionRepositoryTest {
    private val stored = Session("user-1", "access", "refresh", onboardingCompleted = true)

    @Test
    fun `follows sign-in and sign-out, but not token refreshes`() = runTest {
        val store = InMemoryDataStore<Session?>(null)
        val repository = DefaultSessionRepository(store, LogoutApi { NetworkResult.Success(Unit) })

        repository.authState.test {
            assertEquals(AuthState.SignedOut, awaitItem())

            val user = User("user-1", displayName = "Asha", onboardingCompleted = false, identities = emptyList())
            repository.signIn(AuthSession(TokenPair("access", "refresh", 900), user, isNewUser = true))
            assertEquals(AuthState.SignedIn("user-1", onboardingCompleted = false), awaitItem())
            assertEquals(Session("user-1", "access", "refresh", onboardingCompleted = false), store.value)

            store.updateData { it?.copy(accessToken = "access-2", refreshToken = "refresh-2") }
            expectNoEvents()

            repository.signOut()
            assertEquals(AuthState.SignedOut, awaitItem())
        }
    }

    @Test
    fun `an account without a name needs the name step`() = runTest {
        val store = InMemoryDataStore<Session?>(null)
        val repository = DefaultSessionRepository(store, unusedApi())
        val user = User("user-1", onboardingCompleted = false, identities = emptyList())

        repository.signIn(AuthSession(TokenPair("access", "refresh", 900), user, isNewUser = true))

        assertEquals(AuthState.SignedIn("user-1", onboardingCompleted = false, needsName = true), repository.state())
    }

    @Test
    fun `saving the name tells the server, then ends the name step`() = runTest {
        val store = InMemoryDataStore<Session?>(stored.copy(onboardingCompleted = false, needsName = true))
        val api = MeApi { request ->
            User("user-1", displayName = request.displayName, onboardingCompleted = false, identities = emptyList())
        }

        assertEquals(NetworkResult.Success(Unit), DefaultSessionRepository(store, api).saveName("Asha"))

        assertEquals(listOf(UpdateMeRequest(displayName = "Asha")), api.sent)
        assertEquals(stored.copy(onboardingCompleted = false, needsName = false), store.value)
    }

    @Test
    fun `finishing onboarding tells the server, then is kept with the session`() = runTest {
        val store = InMemoryDataStore<Session?>(stored.copy(onboardingCompleted = false))
        val api = MeApi { User("user-1", displayName = "Asha", onboardingCompleted = true, identities = emptyList()) }
        val repository = DefaultSessionRepository(store, api)

        repository.authState.test {
            assertEquals(AuthState.SignedIn("user-1", onboardingCompleted = false), awaitItem())

            assertEquals(NetworkResult.Success(Unit), repository.completeOnboarding())

            assertEquals(AuthState.SignedIn("user-1", onboardingCompleted = true), awaitItem())
        }
        assertEquals(listOf(UpdateMeRequest(onboardingCompleted = true)), api.sent)
        assertEquals(stored, store.value)
    }

    @Test
    fun `a change the server did not take leaves the session as it was`() = runTest {
        val store = InMemoryDataStore<Session?>(stored.copy(onboardingCompleted = false))
        val failure = NetworkResult.NetworkError(IOException("offline"))
        val api = object : CatchUApi by unusedApi() {
            override suspend fun updateMe(request: UpdateMeRequest): NetworkResult<User> = failure
        }

        assertEquals(failure, DefaultSessionRepository(store, api).completeOnboarding())

        assertEquals(stored.copy(onboardingCompleted = false), store.value)
    }

    @Test
    fun `an answer that comes after signing out does not bring the session back`() = runTest {
        val store = InMemoryDataStore<Session?>(null)
        val api = MeApi { User("user-1", displayName = "Asha", onboardingCompleted = true, identities = emptyList()) }

        DefaultSessionRepository(store, api).completeOnboarding()

        assertNull(store.value)
    }

    @Test
    fun `sign-out revokes the refresh token while the session still exists`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)
        val revoked = mutableListOf<Pair<String, Session?>>()
        val api = LogoutApi {
            revoked += it.refreshToken to store.value
            NetworkResult.Success(Unit)
        }
        val repository = DefaultSessionRepository(store, api)

        repository.signOut()

        assertEquals(listOf("refresh" to stored), revoked)
        assertNull(store.value)
    }

    @Test
    fun `deleting the account ends the session without calling logout`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)
        var deleted = 0
        val api = object : CatchUApi by unusedApi() {
            override suspend fun deleteMe(): NetworkResult<Unit> {
                deleted++
                return NetworkResult.Success(Unit)
            }
        }
        val repository = DefaultSessionRepository(store, api)

        val result = repository.deleteAccount()

        assertEquals(NetworkResult.Success(Unit), result)
        assertEquals(1, deleted)
        assertNull(store.value)
    }

    @Test
    fun `a failed account deletion keeps the session`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)
        val failure = NetworkResult.NetworkError(IOException("offline"))
        val api = object : CatchUApi by unusedApi() {
            override suspend fun deleteMe(): NetworkResult<Unit> = failure
        }
        val repository = DefaultSessionRepository(store, api)

        val result = repository.deleteAccount()

        assertEquals(failure, result)
        assertEquals(stored, store.value)
    }

    @Test
    fun `sign-out works offline`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)
        val offline = LogoutApi { NetworkResult.NetworkError(IOException("offline")) }
        val repository = DefaultSessionRepository(store, offline)

        repository.signOut()

        assertNull(store.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `sign-out does not wait long for a server that hangs`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)
        val repository = DefaultSessionRepository(store, LogoutApi { awaitCancellation() })

        repository.signOut()

        assertNull(store.value)
        assertEquals(3_000, currentTime)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `sign-out completes even if its screen goes away`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)
        val repository = DefaultSessionRepository(store, LogoutApi { awaitCancellation() })
        val signingOut = launch { repository.signOut() }
        runCurrent()

        signingOut.cancelAndJoin()

        assertNull(store.value)
    }

    private suspend fun SessionRepository.state() = authState.first()

    /** Answers PATCH /v1/me with [answer], and records what was sent. */
    private class MeApi(private val answer: (UpdateMeRequest) -> User) : CatchUApi by unusedApi() {
        val sent = mutableListOf<UpdateMeRequest>()

        override suspend fun updateMe(request: UpdateMeRequest): NetworkResult<User> {
            sent += request
            return NetworkResult.Success(answer(request))
        }
    }

    private class LogoutApi(private val onLogout: suspend (RefreshTokenRequest) -> NetworkResult<Unit>) :
        CatchUApi by unusedApi() {
        override suspend fun logout(request: RefreshTokenRequest) = onLogout(request)
    }
}
