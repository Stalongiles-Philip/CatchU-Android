package com.catchu.app.feature.splash

import app.cash.turbine.test
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiState
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.testing.MainDispatcherRule
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SplashViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `emits Loading then the resolved start destination`() = runTest {
        val viewModel = SplashViewModel { StartDestination.Main }

        viewModel.uiState.test {
            assertEquals(UiState.Loading, awaitItem())
            assertEquals(UiState.Success(StartDestination.Main), awaitItem())
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `shows the brand for a moment on launch`() = runTest {
        val viewModel = SplashViewModel { StartDestination.Main }

        advanceTimeBy(MIN_SPLASH_DURATION - 1.milliseconds)
        assertEquals(UiState.Loading, viewModel.uiState.value)
        advanceTimeBy(2.milliseconds)
        assertEquals(UiState.Success(StartDestination.Main), viewModel.uiState.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `shows an error at once, and does not wait again on retry`() = runTest {
        var attempts = 0
        val viewModel = SplashViewModel {
            attempts++
            if (attempts == 1) throw IOException("storage unavailable")
            StartDestination.Main
        }
        runCurrent()
        assertTrue(viewModel.uiState.value is UiState.Error)

        viewModel.onRetry()
        runCurrent()

        assertEquals(UiState.Success(StartDestination.Main), viewModel.uiState.value)
        assertEquals(0, currentTime)
    }

    @Test
    fun `shows an error when resolving fails, and recovers on retry`() = runTest {
        val failure = IOException("storage unavailable")
        var attempts = 0
        val viewModel = SplashViewModel {
            attempts++
            if (attempts == 1) throw failure
            StartDestination.Onboarding
        }

        viewModel.uiState.test {
            assertEquals(UiState.Loading, awaitItem())
            assertEquals(UiState.Error(UiText.Resource(R.string.splash_error), cause = failure), awaitItem())

            viewModel.onRetry()

            assertEquals(UiState.Loading, awaitItem())
            assertEquals(UiState.Success(StartDestination.Onboarding), awaitItem())
        }
        assertEquals(2, attempts)
    }
}
