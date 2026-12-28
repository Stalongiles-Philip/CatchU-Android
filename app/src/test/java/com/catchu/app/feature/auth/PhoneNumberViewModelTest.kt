package com.catchu.app.feature.auth

import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.AuthSession
import com.catchu.app.core.network.model.IdentityProvider
import com.catchu.app.core.network.model.PhoneSignInRequest
import com.catchu.app.core.network.model.TokenPair
import com.catchu.app.core.network.model.User
import com.catchu.app.core.session.DefaultSessionRepository
import com.catchu.app.core.session.Session
import com.catchu.app.feature.auth.phone.PhoneFailure
import com.catchu.app.feature.auth.phone.SendCodeResult
import com.catchu.app.testing.InMemoryDataStore
import com.catchu.app.testing.MainDispatcherRule
import com.catchu.app.testing.ScriptedPhoneVerifier
import com.catchu.app.testing.unusedApi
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

    private val store = InMemoryDataStore<Session?>(null)
    private val verifier = ScriptedPhoneVerifier()
    private val signIns = mutableListOf<String>()
    private var signInAnswer: NetworkResult<AuthSession> = NetworkResult.Success(authSession)

    private val api = object : CatchUApi by unusedApi() {
        override suspend fun signInWithPhone(request: PhoneSignInRequest): NetworkResult<AuthSession> {
            signIns += request.idToken
            return signInAnswer
        }
    }

    private val viewModel = PhoneNumberViewModel(verifier, PhoneSignIn(api, DefaultSessionRepository(store, api)))

    @Test
    fun `a valid number asks for a code in E164 and moves on to the code`() = runTest {
        viewModel.onNumberChange("98765 43210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(listOf("+919876543210"), verifier.sent)
        assertEquals(CodeSent("+919876543210", resendAfterSeconds = 30), viewModel.uiState.value.codeSent)
        assertFalse(viewModel.uiState.value.sending)
    }

    @Test
    fun `a number that is not a mobile number of the country is not sent`() = runTest {
        viewModel.onNumberChange("1234567890")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(emptyList<String>(), verifier.sent)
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

        assertEquals(listOf("+971501234567"), verifier.sent)
    }

    @Test
    fun `a second tap while sending does nothing`() = runTest {
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        viewModel.onSendCode()
        runCurrent()

        assertEquals(1, verifier.sent.size)
    }

    @Test
    fun `a build without phone sign-in says it is not available`() = runTest {
        verifier.sendAnswer = SendCodeResult.Failed(PhoneFailure.Unavailable)
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_phone_unavailable), viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.codeSent)
        assertFalse(viewModel.uiState.value.sending)
    }

    @Test
    fun `asking too often says to wait`() = runTest {
        verifier.sendAnswer = SendCodeResult.Failed(PhoneFailure.TooManyRequests)
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_phone_too_many), viewModel.uiState.value.error)
    }

    @Test
    fun `a number Firebase can't text is called invalid`() = runTest {
        verifier.sendAnswer = SendCodeResult.Failed(PhoneFailure.InvalidNumber)
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_phone_invalid), viewModel.uiState.value.error)
    }

    @Test
    fun `offline keeps the number and shows the offline message`() = runTest {
        verifier.sendAnswer = SendCodeResult.Failed(PhoneFailure.Offline)
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_sign_in_offline), viewModel.uiState.value.error)
        assertEquals("9876543210", viewModel.uiState.value.nationalNumber)
    }

    @Test
    fun `a number the phone confirms at once signs in without a code`() = runTest {
        verifier.sendAnswer = SendCodeResult.Verified(ScriptedPhoneVerifier.PROOF)
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(listOf(ScriptedPhoneVerifier.PROOF.idToken), signIns)
        assertEquals("access", store.value?.accessToken)
        assertNull(viewModel.uiState.value.codeSent)
        assertTrue(viewModel.uiState.value.sending)
    }

    @Test
    fun `a confirmed number the server turns down says so`() = runTest {
        verifier.sendAnswer = SendCodeResult.Verified(ScriptedPhoneVerifier.PROOF)
        signInAnswer = NetworkResult.HttpError(401, problem = null)
        viewModel.onNumberChange("9876543210")
        viewModel.onSendCode()
        runCurrent()

        assertEquals(UiText.Resource(R.string.auth_phone_rejected), viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.sending)
        assertNull(store.value)
    }

    @Test
    fun `typing again clears the error`() = runTest {
        verifier.sendAnswer = SendCodeResult.Failed(PhoneFailure.Offline)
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

    private companion object {
        val authSession = AuthSession(
            TokenPair("access", "refresh", 900),
            User("user-1", onboardingCompleted = false, identities = listOf(IdentityProvider.PHONE)),
            isNewUser = true
        )
    }
}
