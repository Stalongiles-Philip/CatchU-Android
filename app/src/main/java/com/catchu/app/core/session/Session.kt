package com.catchu.app.core.session

import kotlinx.serialization.Serializable

/** What the app remembers about the signed-in user between launches. Stored encrypted; see [SessionModule]. */
@Serializable
data class Session(
    val userId: String,
    val accessToken: String,
    val refreshToken: String,
    val onboardingCompleted: Boolean
) {
    /** Leaves the tokens out, so they cannot end up in logs or crash reports. */
    override fun toString(): String = "Session(userId=$userId, onboardingCompleted=$onboardingCompleted)"
}

sealed interface AuthState {
    data object SignedOut : AuthState

    data class SignedIn(val userId: String, val onboardingCompleted: Boolean) : AuthState
}
