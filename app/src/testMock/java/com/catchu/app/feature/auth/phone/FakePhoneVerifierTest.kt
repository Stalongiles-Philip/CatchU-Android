package com.catchu.app.feature.auth.phone

import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.fake.FakeCatchUApi
import com.catchu.app.core.network.model.PhoneSignInRequest
import kotlin.time.Duration
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakePhoneVerifierTest {
    private val verifier = FakePhoneVerifier(latency = Duration.ZERO)

    @Test
    fun `the code 123456 gives a proof the fake server signs in with`() = runTest {
        assertEquals(SendCodeResult.CodeSent(30), verifier.sendCode(NUMBER))

        val proof = (verifier.verifyCode(NUMBER, FakePhoneVerifier.CODE) as VerifyCodeResult.Verified).proof

        val session = FakeCatchUApi(latency = Duration.ZERO).signInWithPhone(PhoneSignInRequest(proof.idToken))
        assertTrue(session.toString(), session is NetworkResult.Success)
    }

    @Test
    fun `a code works once`() = runTest {
        verifier.sendCode(NUMBER)
        verifier.verifyCode(NUMBER, FakePhoneVerifier.CODE)

        assertEquals(
            VerifyCodeResult.Failed(PhoneFailure.CodeExpired),
            verifier.verifyCode(NUMBER, FakePhoneVerifier.CODE)
        )
    }

    @Test
    fun `five wrong codes make the user wait, as Firebase does`() = runTest {
        verifier.sendCode(NUMBER)
        repeat(5) {
            assertEquals(VerifyCodeResult.Failed(PhoneFailure.InvalidCode), verifier.verifyCode(NUMBER, "000000"))
        }

        assertEquals(
            VerifyCodeResult.Failed(PhoneFailure.TooManyRequests),
            verifier.verifyCode(NUMBER, FakePhoneVerifier.CODE)
        )
    }

    @Test
    fun `a new code starts the count again`() = runTest {
        verifier.sendCode(NUMBER)
        repeat(5) { verifier.verifyCode(NUMBER, "000000") }

        verifier.sendCode(NUMBER)

        assertTrue(verifier.verifyCode(NUMBER, FakePhoneVerifier.CODE) is VerifyCodeResult.Verified)
    }

    @Test
    fun `numbers that are not E164 get no code, and unsent codes are not checked`() = runTest {
        assertEquals(SendCodeResult.Failed(PhoneFailure.InvalidNumber), verifier.sendCode("98765"))
        assertEquals(
            VerifyCodeResult.Failed(PhoneFailure.CodeExpired),
            verifier.verifyCode(NUMBER, FakePhoneVerifier.CODE)
        )
        assertEquals(emptyList<PhoneProof>(), verifier.autoVerified(NUMBER).toList())
    }

    private companion object {
        const val NUMBER = "+14155550123"
    }
}
