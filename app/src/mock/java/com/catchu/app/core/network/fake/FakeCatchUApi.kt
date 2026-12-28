package com.catchu.app.core.network.fake

import com.catchu.app.core.network.AuthApi
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.CitiesApi
import com.catchu.app.core.network.ContactsApi
import com.catchu.app.core.network.FriendsApi
import com.catchu.app.core.network.MeApi
import com.catchu.app.core.network.MeetingsApi
import com.catchu.app.core.network.NotificationsApi
import java.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * In-memory backend that follows docs/api/openapi.yaml, with seeded users, friends and meetings.
 *
 * - Sign in with [DEMO_PHONE_NUMBER], Google or Facebook to get the seeded, onboarded account.
 *   Any other number creates a new account that still needs onboarding.
 * - Phone sign-in takes the token that FakePhoneVerifier hands out for the code 123456: see [phoneIdToken].
 * - State lasts as long as the process. After a restart the seeded account is signed in again.
 *
 * [latency] delays every answer so loading states are visible.
 */
class FakeCatchUApi private constructor(backend: FakeBackend) :
    CatchUApi,
    AuthApi by FakeAuthApi(backend),
    MeApi by FakeMeApi(backend),
    CitiesApi by FakeCitiesApi(backend),
    ContactsApi by FakeContactsApi(backend),
    FriendsApi by FakeFriendsApi(backend),
    MeetingsApi by FakeMeetingsApi(backend),
    NotificationsApi by FakeNotificationsApi(backend) {

    constructor(clock: Clock = Clock.systemUTC(), latency: Duration = 400.milliseconds) :
        this(FakeBackend(clock, latency))

    companion object {
        const val DEMO_PHONE_NUMBER = "+919876543210"

        private const val PHONE_ID_TOKEN_PREFIX = "fake-firebase-id-token:"
        private val E164 = Regex("""^\+[1-9][0-9]{6,14}$""")

        fun isPhoneNumber(text: String): Boolean = E164.matches(text)

        /** What this fake takes in place of the Firebase ID token for [phoneNumber]. */
        fun phoneIdToken(phoneNumber: String): String = PHONE_ID_TOKEN_PREFIX + phoneNumber

        /** The number in a token from [phoneIdToken], or null for any other token. */
        internal fun phoneNumberIn(idToken: String): String? = idToken
            .takeIf { it.startsWith(PHONE_ID_TOKEN_PREFIX) }
            ?.removePrefix(PHONE_ID_TOKEN_PREFIX)
            ?.takeIf(::isPhoneNumber)
    }
}
