package com.catchu.app.feature.auth

import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.feature.auth.phone.PhoneFailure

private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_NOT_FOUND = 404

/** Why no code went out, for the user. */
internal fun PhoneFailure.toSendError(): UiText = UiText.Resource(
    when (this) {
        PhoneFailure.InvalidNumber -> R.string.auth_phone_invalid
        PhoneFailure.TooManyRequests -> R.string.auth_phone_too_many
        PhoneFailure.Offline -> R.string.auth_sign_in_offline
        PhoneFailure.Unavailable -> R.string.auth_phone_unavailable
        PhoneFailure.InvalidCode, PhoneFailure.CodeExpired, PhoneFailure.Failed -> R.string.auth_phone_send_failed
    }
)

/** Why the code was not accepted, for the user. */
internal fun PhoneFailure.toVerifyError(): UiText = UiText.Resource(
    when (this) {
        PhoneFailure.InvalidCode -> R.string.auth_otp_invalid
        PhoneFailure.CodeExpired -> R.string.auth_otp_expired
        PhoneFailure.TooManyRequests -> R.string.auth_phone_too_many
        PhoneFailure.Offline -> R.string.auth_sign_in_offline
        PhoneFailure.Unavailable -> R.string.auth_phone_unavailable
        PhoneFailure.InvalidNumber, PhoneFailure.Failed -> R.string.auth_otp_failed
    }
)

/** A code that was turned down can't be used again, so the boxes empty for the next one. */
internal val PhoneFailure.clearsCode: Boolean
    get() = this == PhoneFailure.InvalidCode || this == PhoneFailure.CodeExpired

/** Why the server did not sign in with a number that Firebase confirmed, for the user. */
internal fun NetworkResult.Failure.toPhoneSignInFailure(): PhoneSignInResult.Failed = when (this) {
    is NetworkResult.HttpError -> when {
        status == HTTP_UNAUTHORIZED ->
            PhoneSignInResult.Failed(UiText.Resource(R.string.auth_phone_rejected), proofRejected = true)
        // A server from before phone sign-in, or one whose Firebase project is not set.
        status == HTTP_NOT_FOUND || problem?.code == ProblemCode.SIGN_IN_NOT_CONFIGURED ->
            PhoneSignInResult.Failed(UiText.Resource(R.string.auth_phone_unavailable))
        else -> PhoneSignInResult.Failed(UiText.Resource(R.string.auth_sign_in_error))
    }
    is NetworkResult.NetworkError -> PhoneSignInResult.Failed(UiText.Resource(R.string.auth_sign_in_offline))
    is NetworkResult.UnexpectedError -> PhoneSignInResult.Failed(UiText.Resource(R.string.auth_sign_in_error))
}
