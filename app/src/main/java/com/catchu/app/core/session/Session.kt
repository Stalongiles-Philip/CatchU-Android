package com.catchu.app.core.session

import kotlinx.serialization.Serializable

/**
 * What the app remembers about the signed-in user between launches. Stored encrypted; see [SessionModule].
 *
 * [needsName] is true while the account has no name: phone sign-in gives none (plan decision 2). Sessions saved
 * before it existed read as false.
 */
@Serializable
data class Session(
    val userId: String,
    val accessToken: String,
    val refreshToken: String,
    val onboardingCompleted: Boolean,
    val needsName: Boolean = false
) {
    /** Leaves the tokens out, so they cannot end up in logs or crash reports. */
    override fun toString(): String =
        "Session(userId=$userId, onboardingCompleted=$onboardingCompleted, needsName=$needsName)"
}

sealed interface AuthState {
    data object SignedOut : AuthState

    data class SignedIn(val userId: String, val onboardingCompleted: Boolean, val needsName: Boolean = false) :
        AuthState
}
