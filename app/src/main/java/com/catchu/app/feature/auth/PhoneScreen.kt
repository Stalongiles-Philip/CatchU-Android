package com.catchu.app.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.catchu.app.R
import com.catchu.app.core.designsystem.component.CatchUTopAppBar
import com.catchu.app.core.designsystem.theme.CatchUTheme

/**
 * Stateful entry point. The number lives here (and survives rotation via rememberSaveable);
 * [PhoneContent] only displays it. Day 5 moves this state into a ViewModel with validation.
 */
@Composable
fun PhoneScreen(onSendCode: (phoneNumber: String) -> Unit, onOtherSignInOptions: () -> Unit) {
    var phoneNumber by rememberSaveable { mutableStateOf("") }
    PhoneContent(
        phoneNumber = phoneNumber,
        onPhoneNumberChange = { phoneNumber = it },
        onSendCode = { onSendCode(phoneNumber.trim()) },
        onOtherSignInOptions = onOtherSignInOptions
    )
}

@Composable
fun PhoneContent(
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onOtherSignInOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { CatchUTopAppBar(title = stringResource(R.string.auth_phone_title)) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.auth_phone_heading),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = stringResource(R.string.auth_phone_description),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = onPhoneNumberChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.auth_phone_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done)
            )
            Button(
                onClick = onSendCode,
                enabled = phoneNumber.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(R.string.auth_phone_send_code))
            }
            TextButton(onClick = onOtherSignInOptions) {
                Text(text = stringResource(R.string.auth_phone_other_options))
            }
        }
    }
}

@Preview
@Composable
private fun PhoneContentPreview() {
    CatchUTheme {
        PhoneContent(phoneNumber = "+91 98765 43210", onPhoneNumberChange = {
        }, onSendCode = {}, onOtherSignInOptions = {})
    }
}
