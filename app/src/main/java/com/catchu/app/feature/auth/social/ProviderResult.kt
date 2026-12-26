package com.catchu.app.feature.auth.social

/** What a sign-in provider's own screen returned, before CatchU's server has seen it. */
sealed interface ProviderResult {
    /** A Google ID token or a Facebook access token, for the server to verify. */
    data class Token(val value: String) : ProviderResult {
        override fun toString() = "Token(██)"
    }

    /** The user closed the provider's screen. Not an error. */
    data object Cancelled : ProviderResult

    /** This build has no client ID or app ID for the provider. See docs/setup/social-sign-in.md. */
    data object NotConfigured : ProviderResult

    data class Failed(val cause: Throwable) : ProviderResult
}
