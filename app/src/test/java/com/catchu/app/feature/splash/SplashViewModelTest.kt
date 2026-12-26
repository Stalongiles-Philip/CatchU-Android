package com.catchu.app.feature.splash

import app.cash.turbine.test
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiState
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.testing.MainDispatcherRule
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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

    @Test
    fun `default resolver starts at sign-in`() = runTest {
        val viewModel = SplashViewModel(DefaultStartDestinationResolver())

        viewModel.uiState.test {
            assertEquals(UiState.Loading, awaitItem())
            assertEquals(UiState.Success(StartDestination.Auth), awaitItem())
        }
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
