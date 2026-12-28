package com.catchu.app.core.session

import androidx.datastore.core.DataStore
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.network.model.UpdateMeRequest
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private val LOGOUT_TIMEOUT = 3.seconds

/**
 * Who is signed in. The single source of truth: screens change the session here, and the app moves
 * between sign-in and the rest in response to [authState].
 *
 * Every member can throw [java.io.IOException] if the device's storage fails.
 */
interface SessionRepository {
    /** Also changes to [AuthState.SignedOut] when the server ends the session. */
    val authState: Flow<AuthState>

    /** Call with the answer of any sign-in endpoint. */
    suspend fun signIn(authSession: AuthSession)

    /**
     * Saves the name the user chose, on the server and then in the session, which moves the app on to
     * onboarding. On any failure nothing changes, and the user can try again.
     */
    suspend fun saveName(name: String): NetworkResult<Unit>

    /**
     * Tells the server that the user finished onboarding, then remembers it, so the app opens at the
     * main screens from now on, after the next sign-in too. On any failure nothing changes, and the user
     * can try again.
     */
    suspend fun completeOnboarding(): NetworkResult<Unit>

    /** Always signs out on this device, even when the server cannot be reached. */
    suspend fun signOut()

    /**
     * Asks the server to delete the account and, only if it did, ends the session on this device.
     * On any failure the user stays signed in and can try again.
     */
    suspend fun deleteAccount(): NetworkResult<Unit>
}

class DefaultSessionRepository @Inject constructor(
    private val sessionStore: DataStore<Session?>,
    private val api: CatchUApi
) : SessionRepository {
    override val authState: Flow<AuthState> = sessionStore.data
        .map { session ->
            if (session == null) {
                AuthState.SignedOut
            } else {
                AuthState.SignedIn(session.userId, session.onboardingCompleted, session.needsName)
            }
        }
        // A token refresh changes the session, but not who is signed in.
        .distinctUntilChanged()

    override suspend fun signIn(authSession: AuthSession) {
        sessionStore.updateData {
            Session(
                userId = authSession.user.id,
                accessToken = authSession.tokens.accessToken,
                refreshToken = authSession.tokens.refreshToken,
                onboardingCompleted = authSession.user.onboardingCompleted,
                needsName = authSession.user.displayName == null
            )
        }
    }

    override suspend fun saveName(name: String): NetworkResult<Unit> = updateMe(UpdateMeRequest(displayName = name))

    override suspend fun completeOnboarding(): NetworkResult<Unit> =
        updateMe(UpdateMeRequest(onboardingCompleted = true))

    /** Sends the change, then brings the session in line with the account the server returns. */
    private suspend fun updateMe(request: UpdateMeRequest): NetworkResult<Unit> =
        when (val result = api.updateMe(request)) {
            is NetworkResult.Success -> {
                val user = result.data
                sessionStore.updateData { session ->
                    // Not if the user signed out, or someone else signed in, in the meantime.
                    if (session?.userId != user.id) {
                        session
                    } else {
                        session.copy(
                            onboardingCompleted = user.onboardingCompleted,
                            needsName = user.displayName == null
                        )
                    }
                }
                NetworkResult.Success(Unit)
            }
            is NetworkResult.Failure -> result
        }

    override suspend fun signOut() {
        val session = sessionStore.data.first() ?: return
        try {
            // Before deleting the session, because this call needs its access token. The result does not matter.
            withTimeoutOrNull(LOGOUT_TIMEOUT) { api.logout(RefreshTokenRequest(session.refreshToken)) }
        } finally {
            withContext(NonCancellable) { sessionStore.updateData { null } }
        }
    }

    override suspend fun deleteAccount(): NetworkResult<Unit> {
        val result = api.deleteMe()
        // The tokens died with the account, so there is nothing to revoke: just forget them.
        if (result is NetworkResult.Success) withContext(NonCancellable) { sessionStore.updateData { null } }
        return result
    }
}
