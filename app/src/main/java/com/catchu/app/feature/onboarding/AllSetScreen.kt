package com.catchu.app.feature.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.R
import com.catchu.app.core.common.ui.asString
import com.catchu.app.core.designsystem.component.CelebrationArt
import com.catchu.app.core.designsystem.component.FlowScaffold
import com.catchu.app.core.designsystem.component.PrimaryButton
import com.catchu.app.core.designsystem.theme.CatchUTheme

/**
 * Step 8 of the storyboard. "Go to Dashboard" marks onboarding as finished, and the app then opens the
 * main screens by itself.
 */
@Composable
fun AllSetScreen(viewModel: OnboardingViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val note = remember(context) {
        allSetNote(
            contactsAllowed = context.isGranted(Manifest.permission.READ_CONTACTS),
            locationAllowed = context.isGranted(Manifest.permission.ACCESS_FINE_LOCATION) ||
                context.isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }
    AllSetContent(
        finishing = uiState.finishing,
        error = uiState.error?.asString(),
        note = note,
        onFinish = { viewModel.onFinish() }
    )
}

/** Stateless UI: renders whatever state it is given. Previews and UI tests use this directly. */
@Composable
fun AllSetContent(
    finishing: Boolean,
    error: String?,
    @StringRes note: Int?,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    FlowScaffold(
        modifier = modifier,
        bottomBar = {
            error?.let { StepError(message = it) }
            PrimaryButton(
                text = stringResource(R.string.onboarding_all_set_go),
                onClick = onFinish,
                busy = finishing,
                trailingIcon = R.drawable.ic_arrow_forward
            )
        }
    ) {
        CelebrationArt(modifier = Modifier.size(220.dp))
        Spacer(modifier = Modifier.height(16.dp))
        StepHeader(heading = R.string.onboarding_all_set_heading, description = R.string.onboarding_all_set_description)
        note?.let {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(it),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * What is still off after the steps, or null when the user allowed everything. The storyboard says
 * "contacts are synced" here, which can be untrue (design doc, problem 1), so this follows what the user
 * chose instead.
 */
@StringRes
internal fun allSetNote(contactsAllowed: Boolean, locationAllowed: Boolean): Int? = when {
    !contactsAllowed && !locationAllowed -> R.string.onboarding_all_set_both_off
    !contactsAllowed -> R.string.onboarding_all_set_contacts_off
    !locationAllowed -> R.string.onboarding_all_set_location_off
    else -> null
}

private fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

@Preview
@Composable
private fun AllSetPreview() {
    CatchUTheme {
        AllSetContent(finishing = false, error = null, note = R.string.onboarding_all_set_contacts_off, onFinish = {})
    }
}

@Preview
@Composable
private fun AllSetFinishingDarkPreview() {
    CatchUTheme(darkTheme = true) { AllSetContent(finishing = true, error = null, note = null, onFinish = {}) }
}
