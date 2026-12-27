package com.catchu.app.feature.profile

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.catchu.app.BuildInfo
import com.catchu.app.R
import com.catchu.app.core.designsystem.component.CatchUTopAppBar
import com.catchu.app.core.designsystem.component.PlaceholderContent
import com.catchu.app.core.designsystem.theme.CatchUTheme

/** Placeholder until Day 19 adds profile editing, linked accounts and consents. */
@Composable
fun ProfileScreen(
    buildInfo: BuildInfo,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { CatchUTopAppBar(title = stringResource(R.string.nav_profile)) }
    ) { innerPadding ->
        PlaceholderContent(
            title = stringResource(R.string.profile_heading),
            description = stringResource(R.string.profile_description),
            modifier = Modifier.padding(innerPadding)
        ) {
            OutlinedButton(onClick = onSignOut) { Text(text = stringResource(R.string.profile_sign_out)) }
            TextButton(onClick = onDeleteAccount) {
                Text(text = stringResource(R.string.profile_delete_account), color = MaterialTheme.colorScheme.error)
            }
            Text(
                text = stringResource(R.string.build_info, buildInfo.backend, buildInfo.versionName),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun ProfileScreenPreview() {
    CatchUTheme {
        ProfileScreen(
            buildInfo = BuildInfo(backend = "mock", versionName = "0.1.0-mock"),
            onSignOut = {},
            onDeleteAccount = {}
        )
    }
}
