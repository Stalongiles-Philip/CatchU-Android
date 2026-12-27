package com.catchu.app.core.network

import androidx.datastore.core.DataStore
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.session.Session
import java.io.IOException
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Called by OkHttp when the server answers 401: refreshes the tokens and repeats the request.
 *
 * Refresh tokens are single-use, and using one twice ends the session. So when several requests are
 * rejected at once, the first one refreshes and the others wait and use its result.
 *
 * If the server rejects the refresh token, the session is deleted and the user is signed out. If the
 * refresh fails for any other reason (offline, server error), the session is kept and the call fails
 * with a [NetworkResult.NetworkError], because trying again later can work.
 */
class TokenAuthenticator(private val sessionStore: DataStore<Session?>, private val refreshApi: AuthApi) :
    Authenticator {
    private val mutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        val rejected = response.request.tag(Session::class.java)
        val isRetry = response.priorResponse?.code == HTTP_UNAUTHORIZED
        // Nothing to refresh, or a fresh token was rejected too. Null gives the 401 to the caller.
        if (rejected == null || isRetry) return null
        return runBlocking { replacementFor(rejected) }?.let { response.request.authorizedBy(it) }
    }

    private suspend fun replacementFor(rejected: Session): Session? = mutex.withLock {
        val current = sessionStore.data.first()
        when {
            // Signed out, or someone else signed in, since the request was sent.
            current?.userId != rejected.userId -> null
            current.accessToken != rejected.accessToken -> current
            else -> refresh(current)
        }
    }

    private suspend fun refresh(session: Session): Session? =
        when (val result = refreshApi.refreshTokens(RefreshTokenRequest(session.refreshToken))) {
            is NetworkResult.Success -> replace(session) {
                it.copy(accessToken = result.data.accessToken, refreshToken = result.data.refreshToken)
            }
            is NetworkResult.HttpError -> {
                if (result.status != HTTP_UNAUTHORIZED) throw IOException("Token refresh: HTTP ${result.status}")
                replace(session) { null }
            }
            is NetworkResult.NetworkError -> throw result.cause
            is NetworkResult.UnexpectedError -> throw IOException("Token refresh: unreadable answer", result.cause)
        }

    /**
     * Applies [transform] to the stored session if it still holds the refresh token that was used. Does
     * nothing if the user signed out or someone else signed in during the refresh, so that session stays.
     * Other changes made meanwhile, such as finishing onboarding, are kept, and so are the new tokens:
     * the old refresh token is spent.
     */
    private suspend fun replace(session: Session, transform: (Session) -> Session?): Session? =
        sessionStore.updateData { current ->
            val sameTokens = current != null &&
                current.userId == session.userId &&
                current.refreshToken == session.refreshToken
            if (sameTokens) transform(current) else current
        }?.takeIf { it.userId == session.userId }
}
