package com.catchu.app.feature.auth

import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.OtpChallenge
import com.catchu.app.core.network.model.OtpRequest
import com.catchu.app.core.network.model.ProblemCode
import com.catchu.app.core.network.model.ProblemDetail
import com.catchu.app.testing.MainDispatcherRule
import com.catchu.app.testing.unusedApi
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneNumberViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val requested = mutableListOf<String>()
    private var answer: NetworkResult<OtpChallenge> = NetworkResult.Success(OtpChallenge(300, resendAfterSeconds = 30))

    private val api = object : CatchUApi by unusedApi() {
        override suspend fun requestOtp(request: OtpRequest): NetworkResult<OtpChallenge> {
            requested += request.phoneNumber
            return answer
        }
    }

    private val viewModel = PhoneNumberViewModel(api)

    @Test
    fun `a valid number asks for a code in E164 and moves on to the code`() = runTest {
        viewModel.onNumberChange("98765 43210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(listOf("+919876543210"), requested)
        assertEquals(CodeSent("+919876543210", resendAfterSeconds = 30), viewModel.uiState.value.codeSent)
        assertFalse(viewModel.uiState.value.sending)
    }

    @Test
    fun `a number that is not a mobile number of the country is not sent`() = runTest {
        viewModel.onNumberChange("1234567890")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(emptyList<String>(), requested)
        assertTrue(viewModel.uiState.value.showInvalid)
    }

    @Test
    fun `a short number is not called invalid while it is still being typed`() {
        viewModel.onNumberChange("98765")

        assertFalse(viewModel.uiState.value.showInvalid)
        assertFalse(viewModel.uiState.value.canSend)
    }

    @Test
    fun `the country decides the dial code and the rules`() = runTest {
        viewModel.onCountryChange(CountryCode.UnitedArabEmirates)
        viewModel.onNumberChange("501234567")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(listOf("+971501234567"), requested)
    }

    @Test
    fun `a second tap while sending does nothing`() = runTest {
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        viewModel.onSendCode()
        runCurrent()

        assertEquals(1, requested.size)
    }

    @Test
    fun `a server without phone sign-in says it is not available yet`() = runTest {
        answer = NetworkResult.HttpError(404, problem = null)
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_phone_unavailable), viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.codeSent)
        assertFalse(viewModel.uiState.value.sending)
    }

    @Test
    fun `asking again too soon says how long to wait`() = runTest {
        answer = NetworkResult.HttpError(
            429,
            ProblemDetail(title = "Wait", status = 429, code = ProblemCode.RATE_LIMITED, retryAfterSeconds = 12)
        )
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(UiText.Plural(R.plurals.auth_phone_wait, 12), viewModel.uiState.value.error)
    }

    @Test
    fun `offline keeps the number and shows the offline message`() = runTest {
        answer = NetworkResult.NetworkError(IOException("offline"))
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_sign_in_offline), viewModel.uiState.value.error)
        assertEquals("9876543210", viewModel.uiState.value.nationalNumber)
    }

    @Test
    fun `typing again clears the error`() = runTest {
        answer = NetworkResult.NetworkError(IOException("offline"))
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        viewModel.onNumberChange("987654321")

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `a pasted number keeps its digits without the dial code`() {
        viewModel.onNumberChange("+91 98765-43210")

        assertEquals("9876543210", viewModel.uiState.value.nationalNumber)
    }

    @Test
    fun `the code sent event is cleared once the screen has moved on`() = runTest {
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        viewModel.onCodeSentHandled()

        assertNull(viewModel.uiState.value.codeSent)
    }
}
