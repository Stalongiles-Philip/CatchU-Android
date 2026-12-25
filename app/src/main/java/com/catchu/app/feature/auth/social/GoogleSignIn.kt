package com.catchu.app.feature.auth.social

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.catchu.app.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val TAG = "GoogleSignIn"

/**
 * Returns a function that shows Google's account picker and reports the ID token to [onResult].
 *
 * Uses Credential Manager with the "Sign in with Google" button flow, so the picker always appears,
 * including for a user with no Google account saved yet.
 */
@Composable
fun rememberGoogleSignIn(onResult: (ProviderResult) -> Unit): () -> Unit {
    // Credential Manager shows its screens on top of an activity, which LocalContext is here.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    return remember(context, scope) {
        {
            scope.launch {
                val result = try {
                    requestGoogleIdToken(context, BuildConfig.GOOGLE_WEB_CLIENT_ID)
                } catch (e: CancellationException) {
                    // The screen went away, for example on rotation. Unlock the buttons, then stop.
                    currentOnResult(ProviderResult.Cancelled)
                    throw e
                }
                currentOnResult(result)
            }
        }
    }
}

private suspend fun requestGoogleIdToken(context: Context, webClientId: String): ProviderResult {
    if (webClientId.isBlank()) return ProviderResult.NotConfigured
    // The web client ID, not an Android one: the token is meant for CatchU's server, which checks it.
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build())
        .build()
    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            ProviderResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            ProviderResult.Failed(IllegalStateException("Unexpected credential type ${credential.type}"))
        }
    } catch (_: GetCredentialCancellationException) {
        ProviderResult.Cancelled
    } catch (e: NoCredentialException) {
        // The button flow offers to add an account, so this is rare: no Google services, or a policy blocks it.
        Log.w(TAG, "No Google account is available", e)
        ProviderResult.Failed(e)
    } catch (e: GetCredentialException) {
        // "Developer console is not set up correctly" usually means this build's package name and SHA-1
        // are not registered in the web client's project. `./gradlew :app:signingKeys` prints them.
        Log.w(TAG, "Google sign-in failed: ${e.type}", e)
        ProviderResult.Failed(e)
    } catch (e: GoogleIdTokenParsingException) {
        Log.w(TAG, "Google returned an unreadable ID token", e)
        ProviderResult.Failed(e)
    }
}
