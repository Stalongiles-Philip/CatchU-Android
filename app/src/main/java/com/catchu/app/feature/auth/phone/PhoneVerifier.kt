package com.catchu.app.feature.auth.phone

import kotlinx.coroutines.flow.Flow

/**
 * Texts sign-in codes and checks them (plan decision 1). The `prod` flavor uses Firebase Authentication and the
 * `mock` flavor a fake that always accepts 123456. Either way the result is a [PhoneProof] for the backend's
 * `POST /v1/auth/phone`.
 *
 * Numbers are E.164, for example +919876543210.
 */
interface PhoneVerifier {
    /** Texts a code to [phoneNumber]. Asking again for the same number sends another code. */
    suspend fun sendCode(phoneNumber: String): SendCodeResult

    /** Checks the [code] that went to [phoneNumber]. */
    suspend fun verifyCode(phoneNumber: String, code: String): VerifyCodeResult

    /**
     * Emits once if the phone confirms [phoneNumber] by itself after the code went out, for example by reading the
     * SMS.
     */
    fun autoVerified(phoneNumber: String): Flow<PhoneProof>
}

/** What the backend accepts as proof that the user owns the number: a Firebase ID token in `prod`. */
@JvmInline
value class PhoneProof(val idToken: String) {
    override fun toString() = "PhoneProof(…)"
}

sealed interface SendCodeResult {
    /** Another code may be asked for after [resendAfterSeconds]. */
    data class CodeSent(val resendAfterSeconds: Int) : SendCodeResult

    /** The phone confirmed the number at once, without a code. */
    data class Verified(val proof: PhoneProof) : SendCodeResult

    data class Failed(val reason: PhoneFailure) : SendCodeResult
}

sealed interface VerifyCodeResult {
    data class Verified(val proof: PhoneProof) : VerifyCodeResult

    data class Failed(val reason: PhoneFailure) : VerifyCodeResult
}

enum class PhoneFailure {
    /** Not a number that can get an SMS. */
    InvalidNumber,

    /** The code is wrong. */
    InvalidCode,

    /** The code is too old, or none was sent to this number. */
    CodeExpired,

    /** Too many codes or wrong attempts for now, from this number or device. */
    TooManyRequests,

    Offline,

    /** Phone sign-in is not set up in this build or project. */
    Unavailable,

    /** Anything else. */
    Failed
}
