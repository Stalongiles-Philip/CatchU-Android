package com.catchu.app.core.network.fake

import com.catchu.app.core.network.AuthApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.FacebookSignInRequest
import com.catchu.app.core.network.model.GoogleSignInRequest
import com.catchu.app.core.network.model.IdentityProvider
import com.catchu.app.core.network.model.OtpChallenge
import com.catchu.app.core.network.model.OtpRequest
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.RefreshTokenRequest
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.User
import com.catchu.app.core.network.model.VerifyOtpRequest
import java.time.Duration
import java.time.Instant

private const val OTP_LIFETIME_SECONDS = 300
private const val OTP_RESEND_SECONDS = 30
private const val OTP_MAX_ATTEMPTS = 5
private const val ACCESS_TOKEN_LIFETIME_SECONDS = 900
private const val REFRESH_TOKEN_PREFIX = "fake-refresh"
private val E164 = Regex("""^\+[1-9][0-9]{6,14}$""")

@Suppress("TooManyFunctions") // One per endpoint, plus helpers.
internal class FakeAuthApi(private val backend: FakeBackend) : AuthApi {
    private data class PendingOtp(val sentAt: Instant, val failedAttempts: Int = 0)

    private val pendingOtps = mutableMapOf<String, PendingOtp>()
    private val activeRefreshTokens = mutableSetOf<String>()
    private val revokedRefreshTokens = mutableSetOf<String>()

    override suspend fun requestOtp(request: OtpRequest): NetworkResult<OtpChallenge> = backend.respond {
        if (!E164.matches(request.phoneNumber)) failValidation("phoneNumber", "must be a valid E.164 number")
        val secondsSinceLast = pendingOtps[request.phoneNumber]?.let { secondsSince(it.sentAt) }
        if (secondsSinceLast != null && secondsSinceLast < OTP_RESEND_SECONDS) {
            fail(
                HttpStatus.TOO_MANY_REQUESTS,
                ProblemCode.RATE_LIMITED,
                "Wait before requesting another code",
                retryAfterSeconds = (OTP_RESEND_SECONDS - secondsSinceLast).toInt()
            )
        }
        pendingOtps[request.phoneNumber] = PendingOtp(sentAt = backend.now)
        OtpChallenge(expiresInSeconds = OTP_LIFETIME_SECONDS, resendAfterSeconds = OTP_RESEND_SECONDS)
    }

    override suspend fun verifyOtp(request: VerifyOtpRequest): NetworkResult<AuthSession> = backend.respond {
        val otp = pendingOtps[request.phoneNumber]
        if (otp == null || secondsSince(otp.sentAt) >= OTP_LIFETIME_SECONDS) {
            fail(HttpStatus.BAD_REQUEST, ProblemCode.OTP_EXPIRED, "This code has expired")
        }
        if (otp.failedAttempts >= OTP_MAX_ATTEMPTS) {
            fail(HttpStatus.TOO_MANY_REQUESTS, ProblemCode.OTP_ATTEMPTS_EXCEEDED, "Too many wrong codes")
        }
        if (request.code != FakeCatchUApi.OTP_CODE) {
            pendingOtps[request.phoneNumber] = otp.copy(failedAttempts = otp.failedAttempts + 1)
            fail(HttpStatus.BAD_REQUEST, ProblemCode.OTP_INVALID, "That code is not correct")
        }
        pendingOtps.remove(request.phoneNumber)
        signInWithPhone(request.phoneNumber)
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
        val isNewUser = phoneNumber != FakeCatchUApi.DEMO_PHONE_NUMBER && phoneNumber != state.me.phoneNumber
        if (isNewUser) {
            state.me = User(
                id = SeedData.ME_ID,
                phoneNumber = phoneNumber,
                onboardingCompleted = false,
                identities = listOf(IdentityProvider.PHONE)
            )
        } else if (phoneNumber != state.me.phoneNumber) {
            state.me = SeedData.me
        }
        return AuthSession(issueTokens(), state.me, isNewUser)
    }

    private fun signInWithSocial(token: String, provider: IdentityProvider): AuthSession {
        if (token.isBlank()) failUnauthorized("The token was not accepted")
        val state = backend.state
        if (!state.me.onboardingCompleted) state.me = SeedData.me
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

    private fun secondsSince(instant: Instant): Long = Duration.between(instant, backend.now).seconds

    private fun failUnauthorized(title: String): Nothing =
        fail(HttpStatus.UNAUTHORIZED, ProblemCode.UNAUTHORIZED, title)
}
