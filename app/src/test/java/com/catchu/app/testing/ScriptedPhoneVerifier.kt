package com.catchu.app.testing

import com.catchu.app.feature.auth.phone.PhoneProof
import com.catchu.app.feature.auth.phone.PhoneVerifier
import com.catchu.app.feature.auth.phone.SendCodeResult
import com.catchu.app.feature.auth.phone.VerifyCodeResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** A [PhoneVerifier] that gives the answers a test sets, and records what it was asked. */
class ScriptedPhoneVerifier : PhoneVerifier {
    var sendAnswer: SendCodeResult = SendCodeResult.CodeSent(resendAfterSeconds = 30)
    var verifyAnswer: VerifyCodeResult = VerifyCodeResult.Verified(PROOF)

    /** Numbers a code was sent to, in order. */
    val sent = mutableListOf<String>()

    /** Number and code of every check, in order. */
    val checked = mutableListOf<Pair<String, String>>()

    /** Emit here when the phone reads the SMS by itself. */
    val autoProofs = MutableSharedFlow<PhoneProof>(extraBufferCapacity = 1)

    override suspend fun sendCode(phoneNumber: String): SendCodeResult {
        sent += phoneNumber
        return sendAnswer
    }

    override suspend fun verifyCode(phoneNumber: String, code: String): VerifyCodeResult {
        checked += phoneNumber to code
        return verifyAnswer
    }

    override fun autoVerified(phoneNumber: String): Flow<PhoneProof> = autoProofs

    companion object {
        val PROOF = PhoneProof("firebase-id-token")
    }
}
