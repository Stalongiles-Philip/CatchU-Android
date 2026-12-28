package com.catchu.app.feature.auth.phone

import com.catchu.app.core.network.fake.FakeCatchUApi
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Wrong codes allowed for one sent code, before the fake asks the user to wait, as Firebase does. */
private const val MAX_WRONG_CODES = 5

/** Matches the code screen's design: Firebase sets no fixed wait. */
private const val RESEND_AFTER_SECONDS = 30

/**
 * `mock` flavor: stands in for Firebase. No SMS goes out, and the code is always [CODE]. The proof it hands out is
 * a token that only [FakeCatchUApi] accepts.
 *
 * [latency] delays every answer so loading states are visible.
 */
class FakePhoneVerifier(private val latency: Duration) : PhoneVerifier {
    private val mutex = Mutex()

    /** Wrong tries so far, for each number a code went to. */
    private val wrongCodes = mutableMapOf<String, Int>()

    override suspend fun sendCode(phoneNumber: String): SendCodeResult = answer {
        if (!FakeCatchUApi.isPhoneNumber(phoneNumber)) return@answer SendCodeResult.Failed(PhoneFailure.InvalidNumber)
        wrongCodes[phoneNumber] = 0
        SendCodeResult.CodeSent(RESEND_AFTER_SECONDS)
    }

    override suspend fun verifyCode(phoneNumber: String, code: String): VerifyCodeResult = answer {
        val wrong = wrongCodes[phoneNumber]
        when {
            wrong == null -> VerifyCodeResult.Failed(PhoneFailure.CodeExpired)
            wrong >= MAX_WRONG_CODES -> VerifyCodeResult.Failed(PhoneFailure.TooManyRequests)
            code != CODE -> {
                wrongCodes[phoneNumber] = wrong + 1
                VerifyCodeResult.Failed(PhoneFailure.InvalidCode)
            }
            else -> {
                // A code works once.
                wrongCodes.remove(phoneNumber)
                VerifyCodeResult.Verified(PhoneProof(FakeCatchUApi.phoneIdToken(phoneNumber)))
            }
        }
    }

    /** The fake never reads an SMS by itself. */
    override fun autoVerified(phoneNumber: String): Flow<PhoneProof> = emptyFlow()

    private suspend fun <T> answer(block: () -> T): T {
        delay(latency)
        return mutex.withLock { block() }
    }

    companion object {
        /** The only code the mock build accepts. */
        const val CODE = "123456"
    }
}
