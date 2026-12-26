package com.catchu.app.core.network.model

import kotlinx.serialization.Serializable

@Serializable
data class OtpRequest(val phoneNumber: String)

@Serializable
data class OtpChallenge(val expiresInSeconds: Int, val resendAfterSeconds: Int)

@Serializable
data class VerifyOtpRequest(val phoneNumber: String, val code: String)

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
