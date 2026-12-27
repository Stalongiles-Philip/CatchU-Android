package com.catchu.app.feature.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.BuildConfig
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.common.ui.asString
import com.catchu.app.core.designsystem.component.CatchULogo
import com.catchu.app.core.designsystem.theme.CatchUTheme
import com.catchu.app.feature.auth.social.rememberFacebookSignIn
import com.catchu.app.feature.auth.social.rememberGoogleSignIn

/** Stateful entry point: wires the provider screens to the ViewModel. */
@Composable
fun SignInScreen(onContinueWithPhone: () -> Unit, viewModel: SignInViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val signInWithGoogle = rememberGoogleSignIn { viewModel.onProviderResult(SignInMethod.Google, it) }
    val signInWithFacebook = rememberFacebookSignIn { viewModel.onProviderResult(SignInMethod.Facebook, it) }
    SignInContent(
        uiState = uiState,
        onGoogle = { if (viewModel.onProviderStarted(SignInMethod.Google)) signInWithGoogle() },
        onFacebook = { if (viewModel.onProviderStarted(SignInMethod.Facebook)) signInWithFacebook() },
        // Left out of builds whose backend can't sign in by phone yet: PHONE_SIGN_IN in app/build.gradle.kts.
        onPhone = if (BuildConfig.PHONE_SIGN_IN) onContinueWithPhone else null
    )
}

/**
 * Stateless UI: renders whatever state it is given. Previews and UI tests use this directly.
 * A null [onPhone] leaves out the phone button.
 */
@Composable
fun SignInContent(
    uiState: SignInUiState,
    onGoogle: () -> Unit,
    onFacebook: () -> Unit,
    onPhone: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp).padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BrandHeader()
                Spacer(modifier = Modifier.height(40.dp))
                Text(
                    text = stringResource(R.string.auth_sign_in_heading),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                SignInButtons(
                    busyWith = uiState.busyWith,
                    onGoogle = onGoogle,
                    onFacebook = onFacebook,
                    onPhone = onPhone
                )
                uiState.error?.let {
                    Spacer(modifier = Modifier.height(16.dp))
                    SignInError(message = it.asString())
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.auth_sign_in_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                SharingNote()
            }
        }
    }
}

@Composable
private fun BrandHeader() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CatchULogo(size = 80.dp)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SignInButtons(
    busyWith: SignInMethod?,
    onGoogle: () -> Unit,
    onFacebook: () -> Unit,
    onPhone: (() -> Unit)?
) {
    val enabled = busyWith == null
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SignInButton(
            text = stringResource(R.string.auth_social_google),
            icon = R.drawable.ic_google,
            busy = busyWith == SignInMethod.Google,
            enabled = enabled,
            onClick = onGoogle
        )
        SignInButton(
            text = stringResource(R.string.auth_social_facebook),
            icon = R.drawable.ic_facebook,
            busy = busyWith == SignInMethod.Facebook,
            enabled = enabled,
            onClick = onFacebook
        )
        if (onPhone != null) {
            SignInButton(
                text = stringResource(R.string.auth_phone_continue),
                icon = R.drawable.ic_phone,
                busy = false,
                enabled = enabled,
                onClick = onPhone,
                tintIcon = true
            )
        }
    }
}

@Composable
private fun SignInButton(
    text: String,
    @DrawableRes icon: Int,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    tintIcon: Boolean = false
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else if (tintIcon) {
                Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
            } else {
                // Brand logos keep their own colours.
                Image(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
            }
            Text(text = text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
internal fun SignInError(message: String = stringResource(R.string.auth_sign_in_error)) {
    Text(
        text = message,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun SharingNote() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painter = painterResource(R.drawable.ic_info), contentDescription = null)
            Text(text = stringResource(R.string.auth_sign_in_sharing_note), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Preview
@Composable
private fun SignInContentPreview() {
    CatchUTheme { SignInContent(uiState = SignInUiState(), onGoogle = {}, onFacebook = {}, onPhone = {}) }
}

/** What `prod` builds show until the backend can sign in by phone. */
@Preview
@Composable
private fun SignInContentWithoutPhonePreview() {
    CatchUTheme { SignInContent(uiState = SignInUiState(), onGoogle = {}, onFacebook = {}, onPhone = null) }
}

@Preview
@Composable
private fun SignInContentBusyPreview() {
    CatchUTheme(darkTheme = true) {
        SignInContent(
            uiState = SignInUiState(
                busyWith = SignInMethod.Google,
                error = UiText.Resource(R.string.auth_sign_in_offline, listOf("Google"))
            ),
            onGoogle = {},
            onFacebook = {},
            onPhone = {}
        )
    }
}
