package com.catchu.app.feature.auth

import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.ProblemCode

private const val HTTP_NOT_FOUND = 404

/** Used when the server asks the app to wait but does not say for how long. */
private const val DEFAULT_WAIT_SECONDS = 30

/** A server without phone sign-in has no OTP endpoints: today's backend, until plan decision 1. */
private val NetworkResult.HttpError.phoneSignInMissing: Boolean get() = status == HTTP_NOT_FOUND

/** How long the server wants the app to wait before asking for another code, if it said. */
internal fun NetworkResult.Failure.retryAfterSeconds(): Int? =
    (this as? NetworkResult.HttpError)?.problem?.takeIf { it.code == ProblemCode.RATE_LIMITED }
        ?.let { it.retryAfterSeconds ?: DEFAULT_WAIT_SECONDS }

/** Why no code could be sent, for the user. */
internal fun NetworkResult.Failure.toCodeRequestError(): UiText = when (this) {
    is NetworkResult.HttpError -> when {
        phoneSignInMissing -> UiText.Resource(R.string.auth_phone_unavailable)
        problem?.code == ProblemCode.RATE_LIMITED ->
            UiText.Plural(R.plurals.auth_phone_wait, retryAfterSeconds() ?: DEFAULT_WAIT_SECONDS)
        problem?.code == ProblemCode.VALIDATION_FAILED -> UiText.Resource(R.string.auth_phone_invalid)
        else -> UiText.Resource(R.string.auth_phone_send_failed)
    }
    is NetworkResult.NetworkError -> UiText.Resource(R.string.auth_sign_in_offline)
    is NetworkResult.UnexpectedError -> UiText.Resource(R.string.auth_phone_send_failed)
}

/** Why the code was not accepted, for the user. */
internal fun NetworkResult.Failure.toVerifyError(): UiText = when (this) {
    is NetworkResult.HttpError -> UiText.Resource(
        when {
            phoneSignInMissing -> R.string.auth_phone_unavailable
            problem?.code == ProblemCode.OTP_INVALID -> R.string.auth_otp_invalid
            problem?.code == ProblemCode.OTP_EXPIRED -> R.string.auth_otp_expired
            problem?.code == ProblemCode.OTP_ATTEMPTS_EXCEEDED -> R.string.auth_otp_attempts_exceeded
            else -> R.string.auth_otp_failed
        }
    )
    is NetworkResult.NetworkError -> UiText.Resource(R.string.auth_sign_in_offline)
    is NetworkResult.UnexpectedError -> UiText.Resource(R.string.auth_otp_failed)
}
