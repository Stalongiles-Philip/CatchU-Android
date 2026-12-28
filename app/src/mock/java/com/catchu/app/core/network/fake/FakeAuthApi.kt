package com.catchu.app.core.network.fake

import com.catchu.app.core.network.AuthApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.FacebookSignInRequest
import com.catchu.app.core.network.model.GoogleSignInRequest
import com.catchu.app.core.network.model.IdentityProvider
import com.catchu.app.core.network.model.PhoneSignInRequest
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.User

private const val ACCESS_TOKEN_LIFETIME_SECONDS = 900
private const val REFRESH_TOKEN_PREFIX = "fake-refresh"

@Suppress("TooManyFunctions") // One per endpoint, plus helpers.
internal class FakeAuthApi(private val backend: FakeBackend) : AuthApi {
    private val activeRefreshTokens = mutableSetOf<String>()
    private val revokedRefreshTokens = mutableSetOf<String>()

    /** Takes the tokens that FakePhoneVerifier hands out, as the real server takes Firebase ID tokens. */
    override suspend fun signInWithPhone(request: PhoneSignInRequest): NetworkResult<AuthSession> = backend.respond {
        if (request.idToken.isBlank()) failValidation("idToken", "is required")
        val phoneNumber = FakeCatchUApi.phoneNumberIn(request.idToken)
            ?: failUnauthorized("Firebase did not confirm this sign-in")
        signInWithPhone(phoneNumber)
    }

    override suspend fun signInWithGoogle(request: GoogleSignInRequest): NetworkResult<AuthSession> =
        backend.respond { signInWithSocial(request.idToken, IdentityProvider.GOOGLE) }

    override suspend fun signInWithFacebook(request: FacebookSignInRequest): NetworkResult<AuthSession> =
        backend.respond { signInWithSocial(request.accessToken, IdentityProvider.FACEBOOK) }

    override suspend fun refreshTokens(request: RefreshTokenRequest): NetworkResult<TokenPair> = backend.respond {
        val token = request.refreshToken
        // Tokens saved before a process restart are unknown here, but must keep working.
        if (!token.startsWith(REFRESH_TOKEN_PREFIX) || token in revokedRefreshTokens) {
            failUnauthorized("Sign in again")
        }
        revoke(token)
        issueTokens()
    }

    override suspend fun logout(request: RefreshTokenRequest): NetworkResult<Unit> =
        backend.respond { revoke(request.refreshToken) }

    override suspend fun logoutAll(): NetworkResult<Unit> =
        backend.respond { activeRefreshTokens.toList().forEach(::revoke) }

    private fun signInWithPhone(phoneNumber: String): AuthSession {
        val state = backend.state
        val isNewUser = phoneNumber != FakeCatchUApi.DEMO_PHONE_NUMBER && phoneNumber != state.phoneNumberOfMe
        if (isNewUser) {
            // As on the real server, the account has no name yet and does not show the number.
            state.me = User(
                id = SeedData.ME_ID,
                onboardingCompleted = false,
                identities = listOf(IdentityProvider.PHONE)
            )
        } else if (phoneNumber != state.phoneNumberOfMe) {
            state.me = SeedData.me
        }
        state.phoneNumberOfMe = phoneNumber
        return AuthSession(issueTokens(), state.me, isNewUser)
    }

    private fun signInWithSocial(token: String, provider: IdentityProvider): AuthSession {
        if (token.isBlank()) failUnauthorized("The token was not accepted")
        val state = backend.state
        if (!state.me.onboardingCompleted) {
            state.me = SeedData.me
            state.phoneNumberOfMe = FakeCatchUApi.DEMO_PHONE_NUMBER
        }
        state.me = state.me.copy(identities = (state.me.identities + provider).distinct())
        return AuthSession(issueTokens(), state.me, isNewUser = false)
    }

    private fun issueTokens(): TokenPair {
        // The timestamp keeps tokens unique across process restarts.
        val id = "${backend.now.toEpochMilli()}-${backend.nextId("token")}"
        val refreshToken = "$REFRESH_TOKEN_PREFIX-$id"
        activeRefreshTokens += refreshToken
        return TokenPair("fake-access-$id", refreshToken, ACCESS_TOKEN_LIFETIME_SECONDS)
    }

    private fun revoke(refreshToken: String) {
        activeRefreshTokens -= refreshToken
        revokedRefreshTokens += refreshToken
    }

    private fun failUnauthorized(title: String): Nothing =
        fail(HttpStatus.UNAUTHORIZED, ProblemCode.UNAUTHORIZED, title)
}
