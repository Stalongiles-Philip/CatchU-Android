package com.catchu.app.feature.auth

import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.PhoneSignInRequest
import com.catchu.app.core.session.SessionRepository
import com.catchu.app.feature.auth.phone.PhoneProof
import java.io.IOException
import javax.inject.Inject

sealed interface PhoneSignInResult {
    /** The session is saved: the app leaves the sign-in screens by itself. */
    data object SignedIn : PhoneSignInResult

    /**
     * [proofRejected] is true when the server turned the proof down, so only a new code helps. Otherwise the same
     * proof can be sent again: a code works only once, so the screens keep the proof rather than the code.
     */
    data class Failed(val error: UiText, val proofRejected: Boolean = false) : PhoneSignInResult
}

/**
 * The last step of phone sign-in, once the number is confirmed: trades the proof for a CatchU session and saves it.
 */
class PhoneSignIn @Inject constructor(private val api: CatchUApi, private val sessionRepository: SessionRepository) {
    suspend fun signIn(proof: PhoneProof): PhoneSignInResult {
        val session = when (val result = api.signInWithPhone(PhoneSignInRequest(proof.idToken))) {
            is NetworkResult.Success -> result.data
            is NetworkResult.Failure -> return result.toPhoneSignInFailure()
        }
        return try {
            sessionRepository.signIn(session)
            PhoneSignInResult.SignedIn
        } catch (_: IOException) {
            // The session could not be saved.
            PhoneSignInResult.Failed(UiText.Resource(R.string.auth_sign_in_error))
        }
    }
}
