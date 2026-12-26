package com.catchu.app.feature.onboarding

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.catchu.app.R
import com.catchu.app.core.designsystem.component.CatchUTopAppBar
import com.catchu.app.core.designsystem.component.PlaceholderContent
import com.catchu.app.core.designsystem.theme.CatchUTheme

/** Placeholder until Day 8 adds name, city search and avatar upload. */
@Composable
fun OnboardingScreen(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = { CatchUTopAppBar(title = stringResource(R.string.onboarding_title)) }
    ) { innerPadding ->
        PlaceholderContent(
            title = stringResource(R.string.onboarding_heading),
            description = stringResource(R.string.onboarding_description),
            modifier = Modifier.padding(innerPadding)
        ) {
            Button(onClick = onFinished) { Text(text = stringResource(R.string.onboarding_finish)) }
        }
    }
}

@Preview
@Composable
private fun OnboardingScreenPreview() {
    CatchUTheme { OnboardingScreen(onFinished = {}) }
}
