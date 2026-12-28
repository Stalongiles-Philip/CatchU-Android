package com.catchu.app.feature.splash

import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.session.AuthState
import com.catchu.app.core.session.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class StartDestinationTest {
    @Test
    fun `opens where the stored session left off`() = runTest {
        assertEquals(StartDestination.Auth, resolve(AuthState.SignedOut))
        assertEquals(StartDestination.Onboarding, resolve(AuthState.SignedIn("user-1", onboardingCompleted = false)))
        assertEquals(StartDestination.Main, resolve(AuthState.SignedIn("user-1", onboardingCompleted = true)))
    }

    @Test
    fun `an account without a name opens at the name step`() = runTest {
        assertEquals(
            StartDestination.Name,
            resolve(AuthState.SignedIn("user-1", onboardingCompleted = false, needsName = true))
        )
    }

    private suspend fun resolve(state: AuthState) = SessionStartDestinationResolver(FixedSession(state)).resolve()

    private class FixedSession(state: AuthState) : SessionRepository {
        override val authState: Flow<AuthState> = flowOf(state)

        override suspend fun signIn(authSession: AuthSession) = error("not used")

        override suspend fun saveName(name: String) = error("not used")

        override suspend fun completeOnboarding() = error("not used")

        override suspend fun signOut() = error("not used")

        override suspend fun deleteAccount() = error("not used")
    }
}
