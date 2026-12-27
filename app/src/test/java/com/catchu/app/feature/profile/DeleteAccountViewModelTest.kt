package com.catchu.app.feature.profile

import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.CatchUApi
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.session.DefaultSessionRepository
import com.catchu.app.core.session.Session
import com.catchu.app.feature.auth.social.ProviderSignOut
import com.catchu.app.testing.InMemoryDataStore
import com.catchu.app.testing.MainDispatcherRule
import com.catchu.app.testing.unusedApi
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeleteAccountViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val stored = Session("user-1", "access", "refresh", onboardingCompleted = true)
    private val store = InMemoryDataStore<Session?>(stored)
    private var deleteCalls = 0
    private var providerSignOuts = 0
    private var answer: NetworkResult<Unit> = NetworkResult.Success(Unit)

    private val api = object : CatchUApi by unusedApi() {
        override suspend fun deleteMe(): NetworkResult<Unit> {
            deleteCalls++
            return answer
        }
    }

    private val viewModel = DeleteAccountViewModel(
        DefaultSessionRepository(store, api),
        ProviderSignOut { providerSignOuts++ }
    )

    @Test
    fun `deleting clears the session, forgets the providers and stays busy`() = runTest {
        viewModel.onDeleteConfirmed()
        runCurrent()

        assertEquals(1, deleteCalls)
        assertNull(store.value)
        assertEquals(1, providerSignOuts)
        assertEquals(DeleteAccountUiState(isDeleting = true), viewModel.uiState.value)
    }

    @Test
    fun `a second tap while deleting does nothing`() = runTest {
        viewModel.onDeleteConfirmed()
        viewModel.onDeleteConfirmed()
        runCurrent()

        assertEquals(1, deleteCalls)
    }

    @Test
    fun `offline keeps the session and shows the offline message`() = runTest {
        answer = NetworkResult.NetworkError(IOException("offline"))

        viewModel.onDeleteConfirmed()
        runCurrent()

        assertNotNull(store.value)
        assertEquals(0, providerSignOuts)
        assertEquals(
            DeleteAccountUiState(error = UiText.Resource(R.string.delete_account_offline)),
            viewModel.uiState.value
        )
    }

    @Test
    fun `a server error keeps the session and can be retried`() = runTest {
        answer = NetworkResult.HttpError(500, problem = null)
        viewModel.onDeleteConfirmed()
        runCurrent()

        assertNotNull(store.value)
        assertEquals(
            DeleteAccountUiState(error = UiText.Resource(R.string.delete_account_error)),
            viewModel.uiState.value
        )

        answer = NetworkResult.Success(Unit)
        viewModel.onDeleteConfirmed()
        runCurrent()

        assertEquals(2, deleteCalls)
        assertNull(store.value)
    }

    @Test
    fun `dismissing the error clears it`() = runTest {
        answer = NetworkResult.HttpError(500, problem = null)
        viewModel.onDeleteConfirmed()
        runCurrent()

        viewModel.onErrorShown()

        assertEquals(DeleteAccountUiState(), viewModel.uiState.value)
    }
}
