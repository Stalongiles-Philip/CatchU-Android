package com.catchu.app.core.network.model

import kotlinx.serialization.Serializable

/** [idToken] is the Firebase ID token that phone sign-in ends with. */
@Serializable
data class PhoneSignInRequest(val idToken: String)

@Serializable
data class GoogleSignInRequest(val idToken: String)

@Serializable
data class FacebookSignInRequest(val accessToken: String)

@Serializable
data class RefreshTokenRequest(val refreshToken: String)

@Serializable
data class TokenPair(val accessToken: String, val refreshToken: String, val expiresInSeconds: Int)

@Serializable
data class AuthSession(val tokens: TokenPair, val user: User, val isNewUser: Boolean)
