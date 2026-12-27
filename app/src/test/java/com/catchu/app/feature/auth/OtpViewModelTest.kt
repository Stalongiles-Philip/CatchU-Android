package com.catchu.app.feature.auth

import androidx.datastore.core.DataStore
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.OtpChallenge
import com.catchu.app.core.network.model.OtpRequest
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.ProblemDetail
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.User
import com.catchu.app.core.network.model.VerifyOtpRequest
import com.catchu.app.core.session.DefaultSessionRepository
import com.catchu.app.core.session.Session
import com.catchu.app.testing.InMemoryDataStore
import com.catchu.app.testing.MainDispatcherRule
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
    private val verified = mutableListOf<VerifyOtpRequest>()
    private val requested = mutableListOf<String>()
    private var verifyAnswer: NetworkResult<AuthSession> = NetworkResult.Success(authSession)
    private var requestAnswer: NetworkResult<OtpChallenge> =
        NetworkResult.Success(OtpChallenge(expiresInSeconds = 300, resendAfterSeconds = 30))

    private val api = object : CatchUApi by unusedApi() {
        override suspend fun verifyOtp(request: VerifyOtpRequest): NetworkResult<AuthSession> {
            verified += request
            return verifyAnswer
        }

        override suspend fun requestOtp(request: OtpRequest): NetworkResult<OtpChallenge> {
            requested += request.phoneNumber
            return requestAnswer
        }
    }

    /** Built inside each test: the countdown starts at once, so the test dispatcher must already be in place. */
    private fun viewModel(resendAfterSeconds: Int = 30, sessionStore: DataStore<Session?> = store) =
        OtpViewModel(PHONE, resendAfterSeconds, api, DefaultSessionRepository(sessionStore, api))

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

        assertEquals(emptyList<String>(), requested)
    }

    @Test
    fun `resending asks for a new code, empties the boxes and starts the countdown again`() = runTest {
        val viewModel = viewModel(resendAfterSeconds = 0)
        viewModel.onCodeChange("12")

        viewModel.onResend()
        runCurrent()

        assertEquals(listOf(PHONE), requested)
        assertEquals(30, viewModel.uiState.value.secondsUntilResend)
        assertEquals("", viewModel.uiState.value.code)
        assertFalse(viewModel.uiState.value.resending)
    }

    @Test
    fun `asking again too soon waits as long as the server says`() = runTest {
        requestAnswer = NetworkResult.HttpError(
            429,
            ProblemDetail(title = "Wait", status = 429, code = ProblemCode.RATE_LIMITED, retryAfterSeconds = 12)
        )
        val viewModel = viewModel(resendAfterSeconds = 0)

        viewModel.onResend()
        runCurrent()

        assertEquals(UiText.Plural(R.plurals.auth_phone_wait, 12), viewModel.uiState.value.error)
        assertEquals(12, viewModel.uiState.value.secondsUntilResend)
        assertFalse(viewModel.uiState.value.resending)
    }

    @Test
    fun `the right code saves the session and stays busy until the app moves on`() = runTest {
        val viewModel = viewModel()
        viewModel.onCodeChange("123456")

        viewModel.onVerify()
        runCurrent()

        assertEquals(listOf(VerifyOtpRequest(PHONE, "123456")), verified)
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

        assertEquals(1, verified.size)
    }

    @Test
    fun `the code is not checked until all six digits are in`() = runTest {
        val viewModel = viewModel()
        viewModel.onCodeChange("12345")

        viewModel.onVerify()
        runCurrent()

        assertEquals(emptyList<VerifyOtpRequest>(), verified)
        assertFalse(viewModel.uiState.value.canVerify)
    }

    @Test
    fun `a wrong code empties the boxes and says so`() = runTest {
        verifyAnswer = NetworkResult.HttpError(
            400,
            ProblemDetail(title = "Wrong code", status = 400, code = ProblemCode.OTP_INVALID)
        )
        val viewModel = viewModel()
        viewModel.onCodeChange("654321")

        viewModel.onVerify()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_otp_invalid), viewModel.uiState.value.error)
        assertEquals("", viewModel.uiState.value.code)
        assertFalse(viewModel.uiState.value.verifying)
        assertNull(store.value)
    }

    @Test
    fun `offline keeps the code, so it can be checked again`() = runTest {
        verifyAnswer = NetworkResult.NetworkError(IOException("offline"))
        val viewModel = viewModel()
        viewModel.onCodeChange("123456")

        viewModel.onVerify()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_sign_in_offline), viewModel.uiState.value.error)
        assertEquals("123456", viewModel.uiState.value.code)
        assertTrue(viewModel.uiState.value.canVerify)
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
    fun `only digits are kept, six at most`() = runTest {
        val viewModel = viewModel()

        viewModel.onCodeChange("12-34 5678")

        assertEquals("123456", viewModel.uiState.value.code)
    }

    private companion object {
        const val PHONE = "+919876543210"

        val authSession = AuthSession(
            TokenPair("access", "refresh", 900),
            User("user-1", phoneNumber = PHONE, onboardingCompleted = false, identities = emptyList()),
            isNewUser = true
        )
    }
}
