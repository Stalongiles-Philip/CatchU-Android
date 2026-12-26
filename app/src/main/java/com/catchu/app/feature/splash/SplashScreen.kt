package com.catchu.app.feature.splash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiState
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.common.ui.asString
import com.catchu.app.core.designsystem.component.ErrorContent
import com.catchu.app.core.designsystem.component.LoadingContent
import com.catchu.app.core.designsystem.theme.CatchUTheme

/** Stateful entry point: owns the ViewModel and reports where to go next. */
@Composable
fun SplashScreen(onStartDestinationResolved: (StartDestination) -> Unit, viewModel: SplashViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState
    if (state is UiState.Success) {
        LaunchedEffect(state.data) { onStartDestinationResolved(state.data) }
    }
    SplashContent(uiState = state, onRetry = viewModel::onRetry)
}

/** Stateless UI: renders whatever state it is given. Previews and UI tests use this directly. */
@Composable
fun SplashContent(uiState: UiState<StartDestination>, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            when (uiState) {
                is UiState.Error -> ErrorContent(message = uiState.message.asString(), onRetry = onRetry)
                UiState.Loading, is UiState.Success -> LoadingContent()
            }
        }
    }
}

@Preview
@Composable
private fun SplashLoadingPreview() {
    CatchUTheme { SplashContent(uiState = UiState.Loading, onRetry = {}) }
}

@Preview
@Composable
private fun SplashErrorPreview() {
    CatchUTheme(darkTheme = true) {
        SplashContent(uiState = UiState.Error(UiText.Resource(R.string.splash_error)), onRetry = {})
    }
}
