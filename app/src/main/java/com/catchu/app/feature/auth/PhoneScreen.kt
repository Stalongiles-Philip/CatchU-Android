package com.catchu.app.feature.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.R
import com.catchu.app.core.common.ui.asString
import com.catchu.app.core.designsystem.component.CatchUTopAppBar
import com.catchu.app.core.designsystem.component.PrimaryButton
import com.catchu.app.core.designsystem.theme.CatchUTheme

/** Stateful entry point: the mobile number step. [onCodeSent] moves on to the code. */
@Composable
fun PhoneScreen(
    onCodeSent: (CodeSent) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: PhoneNumberViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState.codeSent?.let { codeSent ->
        LaunchedEffect(codeSent) {
            onCodeSent(codeSent)
            viewModel.onCodeSentHandled()
        }
    }
    PhoneContent(
        uiState = uiState,
        onCountryChange = { viewModel.onCountryChange(it) },
        onNumberChange = { viewModel.onNumberChange(it) },
        onSendCode = { viewModel.onSendCode() },
        onNavigateBack = onNavigateBack
    )
}

/** Stateless UI: renders whatever state it is given. Previews and UI tests use this directly. */
@Composable
fun PhoneContent(
    uiState: PhoneNumberUiState,
    onCountryChange: (CountryCode) -> Unit,
    onNumberChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CatchUTopAppBar(title = stringResource(R.string.auth_phone_title), onNavigateBack = onNavigateBack)
        }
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
                Text(text = stringResource(R.string.auth_phone_heading), style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(R.string.auth_phone_description),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PhoneNumberInput(
                    uiState = uiState,
                    onCountryChange = onCountryChange,
                    onNumberChange = onNumberChange,
                    onSendCode = onSendCode
                )
                uiState.error?.let { SignInError(message = it.asString()) }
                val sendLabel = if (uiState.sending) R.string.auth_phone_sending else R.string.auth_phone_send_code
                PrimaryButton(
                    text = stringResource(sendLabel),
                    onClick = onSendCode,
                    enabled = uiState.isValid,
                    busy = uiState.sending
                )
            }
        }
    }
}

/** The dialling code, then the number. */
@Composable
private fun PhoneNumberInput(
    uiState: PhoneNumberUiState,
    onCountryChange: (CountryCode) -> Unit,
    onNumberChange: (String) -> Unit,
    onSendCode: () -> Unit
) {
    // The user came here to type a number, so the keyboard opens at once.
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        CountryCodePicker(selected = uiState.country, enabled = !uiState.sending, onSelected = onCountryChange)
        OutlinedTextField(
            value = uiState.nationalNumber,
            onValueChange = onNumberChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .semantics { contentType = ContentType.PhoneNumberNational },
            // Read-only rather than disabled while the code is sent: a disabled field loses focus, and
            // after an error the keyboard would be gone.
            readOnly = uiState.sending,
            label = { Text(text = stringResource(R.string.auth_phone_label)) },
            isError = uiState.showInvalid,
            supportingText = if (uiState.showInvalid) {
                { Text(text = stringResource(R.string.auth_phone_invalid)) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSendCode() })
        )
    }
}

@Composable
private fun CountryCodePicker(selected: CountryCode, enabled: Boolean, onSelected: (CountryCode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val description = stringResource(R.string.auth_phone_country, stringResource(selected.label), selected.dialCode)
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            // Level with the number field's outline, which starts below room for its label.
            modifier = Modifier
                .padding(top = 8.dp)
                .heightIn(min = 56.dp)
                .semantics { contentDescription = description },
            shape = MaterialTheme.shapes.extraSmall
        ) {
            Text(text = selected.dialCode, style = MaterialTheme.typography.bodyLarge)
            Icon(painter = painterResource(R.drawable.ic_arrow_drop_down), contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CountryCode.entries.forEach { country ->
                DropdownMenuItem(
                    text = { Text(text = "${stringResource(country.label)} (${country.dialCode})") },
                    onClick = {
                        expanded = false
                        onSelected(country)
                    }
                )
            }
        }
    }
}

@get:StringRes
private val CountryCode.label: Int
    get() = when (this) {
        CountryCode.India -> R.string.country_india
        CountryCode.UnitedArabEmirates -> R.string.country_uae
        CountryCode.UnitedStates -> R.string.country_us_canada
        CountryCode.UnitedKingdom -> R.string.country_uk
        CountryCode.Singapore -> R.string.country_singapore
        CountryCode.Australia -> R.string.country_australia
    }

@Preview
@Composable
private fun PhoneContentPreview() {
    CatchUTheme {
        PhoneContent(
            uiState = PhoneNumberUiState(nationalNumber = "9876543210"),
            onCountryChange = {},
            onNumberChange = {},
            onSendCode = {},
            onNavigateBack = {}
        )
    }
}

@Preview
@Composable
private fun PhoneContentInvalidPreview() {
    CatchUTheme(darkTheme = true) {
        PhoneContent(
            uiState = PhoneNumberUiState(nationalNumber = "1234567890"),
            onCountryChange = {},
            onNumberChange = {},
            onSendCode = {},
            onNavigateBack = {}
        )
    }
}
