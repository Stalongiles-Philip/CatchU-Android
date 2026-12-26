package com.catchu.app.feature.auth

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

/** Placeholder until Day 5 adds the 6-digit code input, resend countdown and verification. */
@Composable
fun OtpScreen(phoneNumber: String, onVerified: () -> Unit, onNavigateBack: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = { CatchUTopAppBar(title = stringResource(R.string.auth_otp_title), onNavigateBack = onNavigateBack) }
    ) { innerPadding ->
        PlaceholderContent(
            title = stringResource(R.string.auth_otp_title),
            description = stringResource(R.string.auth_otp_description, phoneNumber),
            modifier = Modifier.padding(innerPadding)
        ) {
            Button(onClick = onVerified) { Text(text = stringResource(R.string.auth_otp_verify)) }
        }
    }
}

@Preview
@Composable
private fun OtpScreenPreview() {
    CatchUTheme { OtpScreen(phoneNumber = "+91 98765 43210", onVerified = {}, onNavigateBack = {}) }
}
