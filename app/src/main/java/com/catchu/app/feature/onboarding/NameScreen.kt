package com.catchu.app.feature.onboarding

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.common.ui.asString
import com.catchu.app.core.designsystem.component.FlowScaffold
import com.catchu.app.core.designsystem.component.PrimaryButton
import com.catchu.app.core.designsystem.theme.CatchUTheme

/** Stateful entry point: the name step, before onboarding, for accounts without a name. */
@Composable
fun NameScreen(viewModel: NameViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    NameContent(
        uiState = uiState,
        onNameChange = { viewModel.onNameChange(it) },
        onSave = { viewModel.onSave() }
    )
}

/** Stateless UI. Previews and UI tests use this directly. */
@Composable
fun NameContent(
    uiState: NameUiState,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    FlowScaffold(
        // Continue sits above the keyboard, not under it.
        modifier = modifier.imePadding(),
        bottomBar = {
            PrimaryButton(
                text = stringResource(R.string.onboarding_name_continue),
                onClick = onSave,
                enabled = uiState.length > 0,
                busy = uiState.saving
            )
        }
    ) {
        StepIcon(icon = R.drawable.ic_profile)
        Spacer(modifier = Modifier.height(24.dp))
        StepHeader(heading = R.string.onboarding_name_heading, description = R.string.onboarding_name_description)
        Spacer(modifier = Modifier.height(32.dp))
        // The user came here to type their name, so the keyboard opens at once.
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
        OutlinedTextField(
            value = uiState.name,
            onValueChange = onNameChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentType = ContentType.PersonFullName },
            // Read-only rather than disabled while saving: a disabled field loses focus, and after an
            // error the keyboard would be gone.
            readOnly = uiState.saving,
            label = { Text(text = stringResource(R.string.onboarding_name_label)) },
            supportingText = {
                Text(text = stringResource(R.string.onboarding_name_count, uiState.length, MAX_NAME_LENGTH))
            },
            isError = uiState.error != null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onSave() })
        )
        uiState.error?.let {
            Spacer(modifier = Modifier.height(16.dp))
            StepError(message = it.asString())
        }
    }
}

@Preview
@Composable
private fun NamePreview() {
    CatchUTheme { NameContent(uiState = NameUiState(name = "Asha"), onNameChange = {}, onSave = {}) }
}

@Preview
@Composable
private fun NameErrorDarkPreview() {
    CatchUTheme(darkTheme = true) {
        NameContent(
            uiState = NameUiState(name = "Asha", error = UiText.Resource(R.string.onboarding_name_error)),
            onNameChange = {},
            onSave = {}
        )
    }
}
