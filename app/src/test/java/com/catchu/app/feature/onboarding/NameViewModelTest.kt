package com.catchu.app.feature.onboarding

import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.network.model.IdentityProvider
import com.catchu.app.core.network.model.UpdateMeRequest
import com.catchu.app.core.network.model.User
import com.catchu.app.core.session.DefaultSessionRepository
import com.catchu.app.core.session.Session
import com.catchu.app.testing.InMemoryDataStore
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
class NameViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val store = InMemoryDataStore<Session?>(
        Session("user-1", "access", "refresh", onboardingCompleted = false, needsName = true)
    )
    private val sent = mutableListOf<String?>()
    private var answer: ((UpdateMeRequest) -> NetworkResult<User>) = { request ->
        NetworkResult.Success(
            User(
                "user-1",
                displayName = request.displayName,
                onboardingCompleted = false,
                identities = listOf(IdentityProvider.PHONE)
            )
        )
    }
    private val api = object : CatchUApi by unusedApi() {
        override suspend fun updateMe(request: UpdateMeRequest): NetworkResult<User> {
            sent += request.displayName
            return answer(request)
        }
    }
    private val viewModel = NameViewModel(DefaultSessionRepository(store, api))

    @Test
    fun `saving sends the name without the spaces around it and ends the name step`() = runTest {
        viewModel.onNameChange("  Asha Rao ")
        viewModel.onSave()
        runCurrent()

        assertEquals(listOf<String?>("Asha Rao"), sent)
        assertEquals(false, store.value?.needsName)
        assertTrue("Busy until the app moves on", viewModel.uiState.value.saving)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `there is nothing to save without a name`() = runTest {
        viewModel.onNameChange("   ")
        viewModel.onSave()
        runCurrent()

        assertEquals(emptyList<String?>(), sent)
        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun `a name stops at 25 characters, counting an emoji as one`() {
        viewModel.onNameChange("😀".repeat(30))

        assertEquals(25, viewModel.uiState.value.length)
        assertEquals("😀".repeat(25), viewModel.uiState.value.name)
    }

    @Test
    fun `a name stays on one line`() {
        viewModel.onNameChange("Asha\nRao\t")

        assertEquals("AshaRao", viewModel.uiState.value.name)
    }

    @Test
    fun `a double tap saves once`() = runTest {
        viewModel.onNameChange("Asha")
        viewModel.onSave()
        viewModel.onSave()
        runCurrent()

        assertEquals(1, sent.size)
    }

    @Test
    fun `offline keeps the name and says so`() = runTest {
        answer = { NetworkResult.NetworkError(IOException("offline")) }
        viewModel.onNameChange("Asha")
        viewModel.onSave()
        runCurrent()

        assertEquals(UiText.Resource(R.string.onboarding_offline), viewModel.uiState.value.error)
        assertEquals("Asha", viewModel.uiState.value.name)
        assertFalse(viewModel.uiState.value.saving)
        assertEquals(true, store.value?.needsName)
    }

    @Test
    fun `a name the server refuses says what it takes`() = runTest {
        answer = { NetworkResult.HttpError(400, problem = null) }
        viewModel.onNameChange("Asha")
        viewModel.onSave()
        runCurrent()

        assertEquals(UiText.Resource(R.string.onboarding_name_invalid), viewModel.uiState.value.error)
    }

    @Test
    fun `typing again clears the error`() = runTest {
        answer = { NetworkResult.NetworkError(IOException("offline")) }
        viewModel.onNameChange("Asha")
        viewModel.onSave()
        runCurrent()

        viewModel.onNameChange("Asha R")

        assertNull(viewModel.uiState.value.error)
    }
}
