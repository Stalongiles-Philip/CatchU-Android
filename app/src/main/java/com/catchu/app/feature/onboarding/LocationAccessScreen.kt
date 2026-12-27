package com.catchu.app.feature.onboarding

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.catchu.app.core.designsystem.component.MapArt
import com.catchu.app.core.designsystem.component.PrimaryButton
import com.catchu.app.core.designsystem.theme.BrandOrange
import com.catchu.app.core.designsystem.theme.CatchUTheme
import com.catchu.app.core.designsystem.theme.Emerald

// The user may grant only the approximate location; Android 12 and later let them choose.
private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

/**
 * Step 6 of the storyboard: asks for the location while the app is in use. Whatever the answer, [onDone]
 * moves on. Background location is never asked for in Phase 1.
 *
 * Nothing reads the location yet: the location module will.
 */
@Composable
fun LocationAccessScreen(onDone: () -> Unit) {
    // The answer does not matter here: location can still be allowed later, in the phone's Settings.
    val requestPermissions =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onDone() }
    LocationAccessContent(onAllowLocation = { requestPermissions.launch(LOCATION_PERMISSIONS) }, onNotNow = onDone)
}

/** Stateless UI. Previews and UI tests use this directly. */
@Composable
fun LocationAccessContent(onAllowLocation: () -> Unit, onNotNow: () -> Unit, modifier: Modifier = Modifier) {
    FlowScaffold(
        modifier = modifier,
        bottomBar = {
            PrimaryButton(text = stringResource(R.string.onboarding_location_allow), onClick = onAllowLocation)
            NotNowButton(onClick = onNotNow)
        }
    ) {
        StepHeader(
            heading = R.string.onboarding_location_heading,
            description = R.string.onboarding_location_description
        )
        Spacer(modifier = Modifier.height(24.dp))
        MapArt(modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FeatureRow(
                R.drawable.ic_location_on,
                MaterialTheme.colorScheme.primary,
                stringResource(R.string.onboarding_location_contacts)
            )
            FeatureRow(R.drawable.ic_location_on, Emerald, stringResource(R.string.onboarding_location_places))
            FeatureRow(R.drawable.ic_notifications, BrandOrange, stringResource(R.string.onboarding_location_alerts))
        }
        Spacer(modifier = Modifier.height(28.dp))
        PrivacyNote(text = R.string.onboarding_location_note)
    }
}

@Preview
@Composable
private fun LocationAccessPreview() {
    CatchUTheme { LocationAccessContent(onAllowLocation = {}, onNotNow = {}) }
}

@Preview
@Composable
private fun LocationAccessDarkPreview() {
    CatchUTheme(darkTheme = true) { LocationAccessContent(onAllowLocation = {}, onNotNow = {}) }
}
