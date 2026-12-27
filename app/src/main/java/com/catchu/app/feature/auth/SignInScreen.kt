package com.catchu.app.feature.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catchu.app.BuildConfig
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.common.ui.asString
import com.catchu.app.core.designsystem.component.CatchULogo
import com.catchu.app.core.designsystem.component.CatchUWordmark
import com.catchu.app.core.designsystem.component.FlowScaffold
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
        // PHONE_SIGN_IN in app/build.gradle.kts can leave it out of a build whose backend can't sign in by phone.
        onPhone = if (BuildConfig.PHONE_SIGN_IN) onContinueWithPhone else null
    )
}

/**
 * Step 3 of the storyboard: Google, Facebook or a mobile number. Stateless: previews and UI tests use
 * this directly. A null [onPhone] leaves out the mobile number button.
 */
@Composable
fun SignInContent(
    uiState: SignInUiState,
    onGoogle: () -> Unit,
    onFacebook: () -> Unit,
    onPhone: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    // As in the storyboard, the terms stay at the bottom, under everything the user can tap.
    FlowScaffold(modifier = modifier, bottomBar = { TermsNotice() }) {
        BrandHeader()
        Spacer(modifier = Modifier.height(40.dp))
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
    }
}

@Composable
private fun BrandHeader() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CatchULogo(size = 88.dp)
        Spacer(modifier = Modifier.height(16.dp))
        CatchUWordmark(style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.auth_sign_in_subtitle),
            style = MaterialTheme.typography.titleMedium,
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
        ProviderButton(
            text = stringResource(R.string.auth_social_google),
            icon = R.drawable.ic_google,
            busy = busyWith == SignInMethod.Google,
            enabled = enabled,
            onClick = onGoogle
        )
        ProviderButton(
            text = stringResource(R.string.auth_social_facebook),
            icon = R.drawable.ic_facebook,
            busy = busyWith == SignInMethod.Facebook,
            enabled = enabled,
            onClick = onFacebook
        )
        if (onPhone != null) {
            // The storyboard's main way in, so it is the filled button.
            Button(
                onClick = onPhone,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                ButtonLabel(text = stringResource(R.string.auth_phone_continue)) {
                    Icon(painter = painterResource(R.drawable.ic_phone), contentDescription = null)
                }
            }
        }
    }
}

/** Google and Facebook: outlined, with the brand logo in its own colours. */
@Composable
private fun ProviderButton(text: String, @DrawableRes icon: Int, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        ButtonLabel(text = text, textColor = MaterialTheme.colorScheme.onSurface) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Image(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
    }
}

/** An icon at the start, then the text. The icons line up across the buttons. */
@Composable
private fun ButtonLabel(text: String, textColor: Color = Color.Unspecified, icon: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Text(text = text, style = MaterialTheme.typography.titleSmall, color = textColor)
    }
}

/** "By continuing, you agree to…", with the privacy policy as a link. */
@Composable
private fun TermsNotice() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            painter = painterResource(R.drawable.ic_lock),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = termsNoticeText(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun termsNoticeText(): AnnotatedString {
    val privacyPolicy = stringResource(R.string.auth_privacy_policy)
    // The Terms of Service have no page yet, so only the privacy policy is a link.
    val notice = stringResource(R.string.auth_terms_notice, privacyPolicy)
    val url = stringResource(R.string.privacy_policy_url)
    val linkStyle = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    )
    return buildAnnotatedString {
        append(notice)
        val start = notice.lastIndexOf(privacyPolicy)
        if (start >= 0) addLink(LinkAnnotation.Url(url, linkStyle), start, start + privacyPolicy.length)
    }
}

@Preview
@Composable
private fun SignInContentPreview() {
    CatchUTheme { SignInContent(uiState = SignInUiState(), onGoogle = {}, onFacebook = {}, onPhone = {}) }
}

/** What a build without phone sign-in shows. */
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
