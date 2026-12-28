package com.catchu.app.feature.auth

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.common.ui.asString
import com.catchu.app.core.designsystem.component.CatchUTopAppBar
import com.catchu.app.core.designsystem.component.PrimaryButton
import com.catchu.app.core.designsystem.theme.CatchUTheme
import java.util.Locale

private const val SECONDS_PER_MINUTE = 60

/** Stateful entry point: the code step, for the [phoneNumber] (E.164) the code went to. */
@Composable
fun OtpScreen(
    phoneNumber: String,
    resendAfterSeconds: Int,
    onNavigateBack: () -> Unit,
    viewModel: OtpViewModel = hiltViewModel<OtpViewModel, OtpViewModel.Factory> {
        it.create(phoneNumber, resendAfterSeconds)
    }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    OtpContent(
        uiState = uiState,
        onCodeChange = { viewModel.onCodeChange(it) },
        onVerify = { viewModel.onVerify() },
        onResend = { viewModel.onResend() },
        onNavigateBack = onNavigateBack
    )
}

/** Stateless UI: renders whatever state it is given. Previews and UI tests use this directly. */
@Composable
fun OtpContent(
    uiState: OtpUiState,
    onCodeChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { CatchUTopAppBar(title = stringResource(R.string.auth_otp_title), onNavigateBack = onNavigateBack) }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PhoneTile()
                Text(
                    text = stringResource(R.string.auth_otp_heading),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.auth_otp_description, formatPhoneNumber(uiState.phoneNumber)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OtpInput(
                    code = uiState.code,
                    onCodeChange = onCodeChange,
                    readOnly = uiState.verifying,
                    isError = uiState.error != null,
                    onDone = onVerify
                )
                ResendCode(uiState = uiState, onResend = onResend)
                val demoHint = stringResource(R.string.auth_otp_demo_hint)
                if (demoHint.isNotEmpty()) {
                    Text(
                        text = demoHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                uiState.error?.let { SignInError(message = it.asString()) }
                PrimaryButton(
                    text = stringResource(R.string.auth_otp_verify),
                    onClick = onVerify,
                    enabled = uiState.code.length == OTP_LENGTH || uiState.numberConfirmed,
                    busy = uiState.verifying
                )
            }
        }
    }
}

/**
 * Six boxes drawn over one text field, so pasting a code and the keyboard's code suggestion both work,
 * and screen readers hear one field.
 */
@Composable
private fun OtpInput(
    code: String,
    onCodeChange: (String) -> Unit,
    readOnly: Boolean,
    isError: Boolean,
    onDone: () -> Unit
) {
    // The code is all there is to do here, so the keyboard opens at once.
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    BasicTextField(
        value = code,
        onValueChange = onCodeChange,
        // Lets the keyboard offer the code from the SMS.
        modifier = Modifier.focusRequester(focusRequester).semantics { contentType = ContentType.SmsOtpCode },
        // Read-only rather than disabled while the code is checked: a disabled field loses focus, and
        // after a wrong code the keyboard would be gone.
        readOnly = readOnly,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(OTP_LENGTH) { index ->
                    val isNext = index == code.length
                    val borderColor = when {
                        isError -> MaterialTheme.colorScheme.error
                        isNext -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 46.dp, height = 56.dp)
                            .border(if (isNext) 2.dp else 1.dp, borderColor, MaterialTheme.shapes.medium),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = code.getOrNull(index)?.toString().orEmpty(),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                }
            }
        }
    )
}

/** "Resend OTP in 00:24", then a button once the wait is over. */
@Composable
private fun ResendCode(uiState: OtpUiState, onResend: () -> Unit) {
    Box(modifier = Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        if (uiState.secondsUntilResend > 0) {
            Text(
                text = stringResource(R.string.auth_otp_resend_in, formatCountdown(uiState.secondsUntilResend)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            TextButton(onClick = onResend, enabled = uiState.canResend) {
                Text(text = stringResource(R.string.auth_otp_resend))
            }
        }
    }
}

private fun formatCountdown(seconds: Int): String =
    String.format(Locale.ROOT, "%02d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE)

@Preview
@Composable
private fun OtpContentPreview() {
    CatchUTheme {
        OtpContent(
            uiState = OtpUiState(phoneNumber = "+919876543210", code = "4297", secondsUntilResend = 24),
            onCodeChange = {},
            onVerify = {},
            onResend = {},
            onNavigateBack = {}
        )
    }
}

@Preview
@Composable
private fun OtpContentErrorPreview() {
    CatchUTheme(darkTheme = true) {
        OtpContent(
            uiState = OtpUiState(
                phoneNumber = "+919876543210",
                error = UiText.Resource(R.string.auth_otp_invalid)
            ),
            onCodeChange = {},
            onVerify = {},
            onResend = {},
            onNavigateBack = {}
        )
    }
}
