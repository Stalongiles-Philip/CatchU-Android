package com.catchu.app.feature.onboarding

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.catchu.app.R
import com.catchu.app.core.designsystem.component.FeatureRow
import com.catchu.app.core.designsystem.component.FlowScaffold
import com.catchu.app.core.designsystem.component.PrimaryButton
import com.catchu.app.core.designsystem.theme.BrandOrange
import com.catchu.app.core.designsystem.theme.CatchUTheme

/**
 * Step 5 of the storyboard: asks to read the phone's contacts. Whatever the answer, [onDone] moves on.
 *
 * Nothing reads the contacts yet: the contacts module will match them, with the phone numbers only.
 */
@Composable
fun ContactSyncScreen(onDone: () -> Unit) {
    // The answer does not matter here: contacts can still be allowed later, in the phone's Settings.
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onDone()
    }
    ContactSyncContent(
        onSyncContacts = { requestPermission.launch(Manifest.permission.READ_CONTACTS) },
        onNotNow = onDone
    )
}

/** Stateless UI. Previews and UI tests use this directly. */
@Composable
fun ContactSyncContent(onSyncContacts: () -> Unit, onNotNow: () -> Unit, modifier: Modifier = Modifier) {
    FlowScaffold(
        modifier = modifier,
        bottomBar = {
            PrimaryButton(text = stringResource(R.string.onboarding_contacts_sync), onClick = onSyncContacts)
            NotNowButton(onClick = onNotNow)
        }
    ) {
        StepIcon(icon = R.drawable.ic_contacts)
        Spacer(modifier = Modifier.height(24.dp))
        StepHeader(
            heading = R.string.onboarding_contacts_heading,
            description = R.string.onboarding_contacts_description
        )
        Spacer(modifier = Modifier.height(32.dp))
        val primary = MaterialTheme.colorScheme.primary
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FeatureRow(R.drawable.ic_profile, primary, stringResource(R.string.onboarding_contacts_discover))
            FeatureRow(R.drawable.ic_location_on, BrandOrange, stringResource(R.string.onboarding_contacts_nearby))
            FeatureRow(R.drawable.ic_friends, primary, stringResource(R.string.onboarding_contacts_share))
        }
        Spacer(modifier = Modifier.height(32.dp))
        PrivacyNote(text = R.string.onboarding_contacts_note)
    }
}

@Preview
@Composable
private fun ContactSyncPreview() {
    CatchUTheme { ContactSyncContent(onSyncContacts = {}, onNotNow = {}) }
}

@Preview
@Composable
private fun ContactSyncDarkPreview() {
    CatchUTheme(darkTheme = true) { ContactSyncContent(onSyncContacts = {}, onNotNow = {}) }
}
