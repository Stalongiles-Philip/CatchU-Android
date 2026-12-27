package com.catchu.app.core.session

import app.cash.turbine.test
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.User
import com.catchu.app.testing.InMemoryDataStore
import com.catchu.app.testing.unusedApi
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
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

            val user = User("user-1", onboardingCompleted = false, identities = emptyList())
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
    fun `sign-out revokes the refresh token while the session still exists`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)
        val revoked = mutableListOf<Pair<String, Session?>>()
        val api = LogoutApi {
            revoked += it.refreshToken to store.value
            NetworkResult.Success(Unit)
        }

        DefaultSessionRepository(store, api).signOut()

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

        val result = DefaultSessionRepository(store, api).deleteAccount()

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

        val result = DefaultSessionRepository(store, api).deleteAccount()

        assertEquals(failure, result)
        assertEquals(stored, store.value)
    }

    @Test
    fun `sign-out works offline`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)

        DefaultSessionRepository(store, LogoutApi { NetworkResult.NetworkError(IOException("offline")) }).signOut()

        assertNull(store.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `sign-out does not wait long for a server that hangs`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)

        DefaultSessionRepository(store, LogoutApi { awaitCancellation() }).signOut()

        assertNull(store.value)
        assertEquals(3_000, currentTime)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `sign-out completes even if its screen goes away`() = runTest {
        val store = InMemoryDataStore<Session?>(stored)
        val signOut = launch { DefaultSessionRepository(store, LogoutApi { awaitCancellation() }).signOut() }
        runCurrent()

        signOut.cancelAndJoin()

        assertNull(store.value)
    }

    private class LogoutApi(private val onLogout: suspend (RefreshTokenRequest) -> NetworkResult<Unit>) :
        CatchUApi by unusedApi() {
        override suspend fun logout(request: RefreshTokenRequest) = onLogout(request)
    }
}
