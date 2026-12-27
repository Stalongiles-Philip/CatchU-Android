package com.catchu.app.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.common.ui.asString
import com.catchu.app.core.designsystem.component.CatchUTopAppBar
import com.catchu.app.core.designsystem.theme.CatchUTheme

@Composable
fun DeleteAccountScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DeleteAccountViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DeleteAccountContent(
        uiState = uiState,
        onDelete = { viewModel.onDeleteConfirmed() },
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun DeleteAccountContent(
    uiState: DeleteAccountUiState,
    onDelete: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirming by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            CatchUTopAppBar(
                title = stringResource(R.string.delete_account_title),
                onNavigateBack = onNavigateBack.takeUnless { uiState.isDeleting }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Explanation()
            uiState.error?.let { error ->
                Text(
                    text = error.asString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            DeleteButton(isDeleting = uiState.isDeleting, onClick = { confirming = true })
        }
    }

    if (confirming) {
        ConfirmDeleteDialog(
            onConfirm = {
                confirming = false
                onDelete()
            },
            onDismiss = { confirming = false }
        )
    }
}

@Composable
private fun Explanation() {
    Text(text = stringResource(R.string.delete_account_heading), style = MaterialTheme.typography.headlineSmall)
    Text(text = stringResource(R.string.delete_account_description), style = MaterialTheme.typography.bodyLarge)
    Text(
        text = stringResource(R.string.delete_account_meetings_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        text = stringResource(R.string.delete_account_irreversible),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.error
    )
}

@Composable
private fun DeleteButton(isDeleting: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isDeleting,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        )
    ) {
        if (isDeleting) {
            CircularProgressIndicator(
                modifier = Modifier.padding(end = 12.dp).height(20.dp).width(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onError
            )
            Text(text = stringResource(R.string.delete_account_deleting))
        } else {
            Text(text = stringResource(R.string.delete_account_action))
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.delete_account_confirm_title)) },
        text = { Text(text = stringResource(R.string.delete_account_confirm_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.delete_account_confirm_action),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.delete_account_cancel)) }
        }
    )
}

@Preview
@Composable
private fun DeleteAccountContentPreview() {
    CatchUTheme { DeleteAccountContent(uiState = DeleteAccountUiState(), onDelete = {}, onNavigateBack = {}) }
}

@Preview
@Composable
private fun DeleteAccountContentErrorPreview() {
    CatchUTheme {
        DeleteAccountContent(
            uiState = DeleteAccountUiState(error = UiText.Dynamic("Couldn't delete your account. Please try again.")),
            onDelete = {},
            onNavigateBack = {}
        )
    }
}
