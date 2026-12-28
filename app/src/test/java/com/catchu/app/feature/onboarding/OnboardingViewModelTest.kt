package com.catchu.app.feature.onboarding

import androidx.datastore.core.DataStore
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
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val store = CountingStore(Session("user-1", "access", "refresh", onboardingCompleted = false))
    private val sent = mutableListOf<UpdateMeRequest>()
    private var answer: NetworkResult<User> = NetworkResult.Success(
        User("user-1", displayName = "Asha", onboardingCompleted = true, identities = listOf(IdentityProvider.PHONE))
    )
    private val api = object : CatchUApi by unusedApi() {
        override suspend fun updateMe(request: UpdateMeRequest): NetworkResult<User> {
            sent += request
            return answer
        }
    }
    private val viewModel = OnboardingViewModel(DefaultSessionRepository(store, api))

    @Test
    fun `starts at Available, with an evening ready for Custom`() {
        val state = viewModel.uiState.value

        assertEquals(Availability.Available, state.availability)
        assertEquals(TimeRange(LocalTime.of(18, 0), LocalTime.of(21, 0)), state.customRange)
        assertTrue(state.canContinue)
        assertFalse(state.finishing)
    }

    @Test
    fun `keeps the chosen availability and hours`() {
        val overnight = TimeRange(LocalTime.of(22, 0), LocalTime.of(1, 30))

        viewModel.onAvailabilityChange(Availability.Custom)
        viewModel.onCustomRangeChange(overnight)

        assertEquals(Availability.Custom, viewModel.uiState.value.availability)
        assertEquals(overnight, viewModel.uiState.value.customRange)
        assertTrue("A range past midnight is fine", viewModel.uiState.value.canContinue)
    }

    @Test
    fun `custom hours need some length`() {
        viewModel.onAvailabilityChange(Availability.Custom)
        viewModel.onCustomRangeChange(TimeRange(LocalTime.NOON, LocalTime.NOON))
        assertFalse(viewModel.uiState.value.canContinue)

        viewModel.onAvailabilityChange(Availability.Busy)
        assertTrue("Only Custom uses the hours", viewModel.uiState.value.canContinue)
    }

    @Test
    fun `finishing tells the server, saves it and stays busy until the app moves on`() = runTest {
        viewModel.onFinish()
        assertTrue(viewModel.uiState.value.finishing)

        advanceUntilIdle()

        assertEquals(listOf(UpdateMeRequest(onboardingCompleted = true)), sent)
        assertEquals(true, store.value?.onboardingCompleted)
        assertTrue(viewModel.uiState.value.finishing)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `a double tap saves once`() = runTest {
        viewModel.onFinish()
        viewModel.onFinish()
        advanceUntilIdle()

        assertEquals(1, sent.size)
        assertEquals(1, store.updates)
    }

    @Test
    fun `offline shows an error and changes nothing, so the user can try again`() = runTest {
        answer = NetworkResult.NetworkError(IOException("offline"))
        viewModel.onFinish()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.finishing)
        assertEquals(UiText.Resource(R.string.onboarding_offline), viewModel.uiState.value.error)
        assertEquals(false, store.value?.onboardingCompleted)
        assertEquals(0, store.updates)
    }

    @Test
    fun `a server that refuses shows an error`() = runTest {
        answer = NetworkResult.HttpError(400, problem = null)
        viewModel.onFinish()
        advanceUntilIdle()

        assertEquals(UiText.Resource(R.string.onboarding_finish_error), viewModel.uiState.value.error)
        assertEquals(false, store.value?.onboardingCompleted)
    }

    @Test
    fun `a storage failure shows an error, and the user can try again`() = runTest {
        store.failure = IOException("disk full")
        viewModel.onFinish()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.finishing)
        assertEquals(UiText.Resource(R.string.onboarding_finish_error), viewModel.uiState.value.error)
        assertEquals(false, store.value?.onboardingCompleted)

        store.failure = null
        viewModel.onFinish()
        assertNull("The old error goes away", viewModel.uiState.value.error)
        advanceUntilIdle()

        assertEquals(true, store.value?.onboardingCompleted)
    }

    /** Counts the writes, and fails them with [failure] when it is set. */
    private class CountingStore(initial: Session?) : DataStore<Session?> {
        private val delegate = InMemoryDataStore(initial)
        var updates = 0
        var failure: IOException? = null
        val value: Session? get() = delegate.value

        override val data: Flow<Session?> = delegate.data

        override suspend fun updateData(transform: suspend (t: Session?) -> Session?): Session? {
            failure?.let { throw it }
            updates++
            return delegate.updateData(transform)
        }
    }
}
