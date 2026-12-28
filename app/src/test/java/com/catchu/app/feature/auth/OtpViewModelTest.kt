package com.catchu.app.feature.auth

import androidx.datastore.core.DataStore
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.IdentityProvider
import com.catchu.app.core.network.model.PhoneSignInRequest
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.ProblemDetail
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.User
import com.catchu.app.core.session.DefaultSessionRepository
import com.catchu.app.core.session.Session
import com.catchu.app.feature.auth.phone.PhoneFailure
import com.catchu.app.feature.auth.phone.PhoneProof
import com.catchu.app.feature.auth.phone.SendCodeResult
import com.catchu.app.feature.auth.phone.VerifyCodeResult
import com.catchu.app.testing.InMemoryDataStore
import com.catchu.app.testing.MainDispatcherRule
import com.catchu.app.testing.ScriptedPhoneVerifier
import com.catchu.app.testing.unusedApi
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OtpViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val store = InMemoryDataStore<Session?>(null)
    private val verifier = ScriptedPhoneVerifier()

    /** The ID tokens the server was sent, in order. */
    private val signIns = mutableListOf<String>()
    private var signInAnswer: NetworkResult<AuthSession> = NetworkResult.Success(authSession)

    private val api = object : CatchUApi by unusedApi() {
        override suspend fun signInWithPhone(request: PhoneSignInRequest): NetworkResult<AuthSession> {
            signIns += request.idToken
            return signInAnswer
        }
    }

    /** Built inside each test: the countdown starts at once, so the test dispatcher must already be in place. */
    private fun viewModel(resendAfterSeconds: Int = 30, sessionStore: DataStore<Session?> = store) =
        OtpViewModel(PHONE, resendAfterSeconds, verifier, PhoneSignIn(api, DefaultSessionRepository(sessionStore, api)))

    @Test
    fun `the countdown runs down, and then a new code can be asked for`() = runTest {
        val viewModel = viewModel(resendAfterSeconds = 3)
        assertEquals(3, viewModel.uiState.value.secondsUntilResend)
        assertFalse(viewModel.uiState.value.canResend)

        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(2, viewModel.uiState.value.secondsUntilResend)

        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.secondsUntilResend)
        assertTrue(viewModel.uiState.value.canResend)
    }

    @Test
    fun `a new code cannot be asked for while the countdown runs`() = runTest {
        val viewModel = viewModel(resendAfterSeconds = 30)

        viewModel.onResend()
        runCurrent()

        assertEquals(emptyList<String>(), verifier.sent)
    }

    @Test
    fun `resending asks for a new code, empties the boxes and starts the countdown again`() = runTest {
        val viewModel = viewModel(resendAfterSeconds = 0)
        viewModel.onCodeChange("12")

        viewModel.onResend()
        runCurrent()

        assertEquals(listOf(PHONE), verifier.sent)
        assertEquals(30, viewModel.uiState.value.secondsUntilResend)
        assertEquals("", viewModel.uiState.value.code)
        assertFalse(viewModel.uiState.value.resending)
    }

    @Test
    fun `asking for codes too often says to wait`() = runTest {
        verifier.sendAnswer = SendCodeResult.Failed(PhoneFailure.TooManyRequests)
        val viewModel = viewModel(resendAfterSeconds = 0)

        viewModel.onResend()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_phone_too_many), viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.resending)
    }

    @Test
    fun `the right code signs in with the proof and stays busy until the app moves on`() = runTest {
        val viewModel = viewModel()
        viewModel.onCodeChange("123456")

        viewModel.onVerify()
        runCurrent()

        assertEquals(listOf(PHONE to "123456"), verifier.checked)
        assertEquals(listOf(ScriptedPhoneVerifier.PROOF.idToken), signIns)
        assertEquals("access", store.value?.accessToken)
        assertTrue(viewModel.uiState.value.verifying)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `a second tap while the code is checked does nothing`() = runTest {
        val viewModel = viewModel()
        viewModel.onCodeChange("123456")

        viewModel.onVerify()
        viewModel.onVerify()
        runCurrent()

        assertEquals(1, verifier.checked.size)
        assertEquals(1, signIns.size)
    }

    @Test
    fun `the code is not checked until all six digits are in`() = runTest {
        val viewModel = viewModel()
        viewModel.onCodeChange("12345")

        viewModel.onVerify()
        runCurrent()

        assertEquals(emptyList<Pair<String, String>>(), verifier.checked)
        assertFalse(viewModel.uiState.value.canVerify)
    }

    @Test
    fun `a wrong code empties the boxes and says so`() = runTest {
        verifier.verifyAnswer = VerifyCodeResult.Failed(PhoneFailure.InvalidCode)
        val viewModel = viewModel()
        viewModel.onCodeChange("654321")

        viewModel.onVerify()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_otp_invalid), viewModel.uiState.value.error)
        assertEquals("", viewModel.uiState.value.code)
        assertFalse(viewModel.uiState.value.verifying)
        assertEquals(emptyList<String>(), signIns)
        assertNull(store.value)
    }

    @Test
    fun `an expired code empties the boxes and points to Resend`() = runTest {
        verifier.verifyAnswer = VerifyCodeResult.Failed(PhoneFailure.CodeExpired)
        val viewModel = viewModel()
        viewModel.onCodeChange("123456")

        viewModel.onVerify()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_otp_expired), viewModel.uiState.value.error)
        assertEquals("", viewModel.uiState.value.code)
    }

    @Test
    fun `offline keeps the code, so it can be checked again`() = runTest {
        verifier.verifyAnswer = VerifyCodeResult.Failed(PhoneFailure.Offline)
        val viewModel = viewModel()
        viewModel.onCodeChange("123456")

        viewModel.onVerify()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_sign_in_offline), viewModel.uiState.value.error)
        assertEquals("123456", viewModel.uiState.value.code)
        assertTrue(viewModel.uiState.value.canVerify)
    }

    @Test
    fun `when only the server could not be reached, trying again sends the same proof without the code`() = runTest {
        signInAnswer = NetworkResult.NetworkError(IOException("offline"))
        val viewModel = viewModel()
        viewModel.onCodeChange("123456")
        viewModel.onVerify()
        runCurrent()
        assertEquals(UiText.Resource(R.string.auth_sign_in_offline), viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.numberConfirmed)

        signInAnswer = NetworkResult.Success(authSession)
        viewModel.onVerify()
        runCurrent()

        // Firebase takes a code once: it is not asked again.
        assertEquals(1, verifier.checked.size)
        assertEquals(List(2) { ScriptedPhoneVerifier.PROOF.idToken }, signIns)
        assertEquals("access", store.value?.accessToken)
    }

    @Test
    fun `a proof the server turns down is dropped, so the next try needs a code again`() = runTest {
        signInAnswer = NetworkResult.HttpError(
            401,
            ProblemDetail(title = "No", status = 401, code = ProblemCode.UNAUTHORIZED)
        )
        val viewModel = viewModel()
        viewModel.onCodeChange("123456")

        viewModel.onVerify()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_phone_rejected), viewModel.uiState.value.error)
        assertEquals("", viewModel.uiState.value.code)
        assertFalse(viewModel.uiState.value.numberConfirmed)
        assertFalse(viewModel.uiState.value.canVerify)
    }

    @Test
    fun `a server without phone sign-in says it is not available`() = runTest {
        signInAnswer = NetworkResult.HttpError(
            503,
            ProblemDetail(title = "Off", status = 503, code = ProblemCode.SIGN_IN_NOT_CONFIGURED)
        )
        val viewModel = viewModel()
        viewModel.onCodeChange("123456")

        viewModel.onVerify()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_phone_unavailable), viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.verifying)
    }

    @Test
    fun `a session that cannot be stored says so and lets the user try again`() = runTest {
        val brokenStore = object : DataStore<Session?> {
            override val data: Flow<Session?> = flowOf(null)

            override suspend fun updateData(transform: suspend (t: Session?) -> Session?): Session? =
                throw IOException("disk full")
        }
        val viewModel = viewModel(sessionStore = brokenStore)
        viewModel.onCodeChange("123456")

        viewModel.onVerify()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_sign_in_error), viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.canVerify)
    }

    @Test
    fun `a phone that reads the SMS by itself signs in without typing`() = runTest {
        val viewModel = viewModel()
        runCurrent()

        verifier.autoProofs.emit(PhoneProof("read-from-sms"))
        runCurrent()

        assertEquals(emptyList<Pair<String, String>>(), verifier.checked)
        assertEquals(listOf("read-from-sms"), signIns)
        assertTrue(viewModel.uiState.value.verifying)
    }

    @Test
    fun `only digits are kept, six at most`() = runTest {
        val viewModel = viewModel()

        viewModel.onCodeChange("12-34 5678")

        assertEquals("123456", viewModel.uiState.value.code)
    }

    private companion object {
        const val PHONE = "+919876543210"

        val authSession = AuthSession(
            TokenPair("access", "refresh", 900),
            User("user-1", onboardingCompleted = false, identities = listOf(IdentityProvider.PHONE)),
            isNewUser = true
        )
    }
}
