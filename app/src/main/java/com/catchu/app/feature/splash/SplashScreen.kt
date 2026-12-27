package com.catchu.app.feature.splash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiState
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.common.ui.asString
import com.catchu.app.core.designsystem.component.CatchULogo
import com.catchu.app.core.designsystem.component.CitySkyline
import com.catchu.app.core.designsystem.component.ErrorContent
import com.catchu.app.core.designsystem.component.OnSky
import com.catchu.app.core.designsystem.theme.CatchUTheme

/** The logo sits a little above the middle, leaving the lower part to the skyline and the slogan. */
private const val LOGO_TOP_FRACTION = 0.22f

/** Stateful entry point: owns the ViewModel and reports where to go next. */
@Composable
fun SplashScreen(onStartDestinationResolved: (StartDestination) -> Unit, viewModel: SplashViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState
    if (state is UiState.Success) {
        LaunchedEffect(state.data) { onStartDestinationResolved(state.data) }
    }
    SplashContent(uiState = state, onRetry = { viewModel.onRetry() })
}

/** Stateless UI: renders whatever state it is given. Previews and UI tests use this directly. */
@Composable
fun SplashContent(uiState: UiState<StartDestination>, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        CitySkyline(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.fillMaxHeight(LOGO_TOP_FRACTION))
            CatchULogo(size = 96.dp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = OnSky
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = OnSky.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            when (uiState) {
                is UiState.Error -> Surface(shape = MaterialTheme.shapes.large) {
                    ErrorContent(message = uiState.message.asString(), onRetry = onRetry)
                }
                UiState.Loading, is UiState.Success -> CircularProgressIndicator(color = OnSky)
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.app_slogan),
                modifier = Modifier.fillMaxWidth().padding(bottom = 96.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontStyle = FontStyle.Italic,
                color = OnSky,
                textAlign = TextAlign.Start
            )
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
