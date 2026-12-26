package com.catchu.app.feature.auth.social

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.catchu.app.BuildConfig
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult

/**
 * `user_friends` lists only friends who also use CatchU and granted it too. It needs Facebook's App
 * Review before people outside the app's roles can grant it, so the login dialog may leave it out.
 */
private val PERMISSIONS = listOf("public_profile", "email", "user_friends")

/**
 * Returns a function that shows Facebook Login (the Facebook app if installed, otherwise a browser tab)
 * and reports the access token to [onResult].
 */
@Composable
fun rememberFacebookSignIn(onResult: (ProviderResult) -> Unit): () -> Unit =
    // The SDK throws if it was not initialized, which it is not without an app ID.
    if (BuildConfig.FACEBOOK_CONFIGURED) rememberFacebookLogin(onResult) else rememberNotConfigured(onResult)

@Composable
private fun rememberFacebookLogin(onResult: (ProviderResult) -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    val loginManager = remember { LoginManager.getInstance() }
    val callbackManager = remember { CallbackManager.Factory.create() }
    DisposableEffect(loginManager, callbackManager) {
        loginManager.registerCallback(
            callbackManager,
            object : FacebookCallback<LoginResult> {
                override fun onSuccess(result: LoginResult) =
                    currentOnResult(ProviderResult.Token(result.accessToken.token))

                override fun onCancel() = currentOnResult(ProviderResult.Cancelled)

                override fun onError(error: FacebookException) = currentOnResult(ProviderResult.Failed(error))
            }
        )
        onDispose { loginManager.unregisterCallback(callbackManager) }
    }
    // After the activity is recreated, for example on rotation, the launcher delivers the pending
    // result as soon as it registers. The effect above runs first, so the callback is already there.
    // The contract hands the result to callbackManager, so the launcher's own callback has nothing to do.
    val launcher = rememberLauncherForActivityResult(
        contract = remember(callbackManager) {
            loginManager.createLogInActivityResultContract(callbackManager, null)
        },
        onResult = {}
    )
    return remember(launcher) { { launcher.launch(PERMISSIONS) } }
}

@Composable
private fun rememberNotConfigured(onResult: (ProviderResult) -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    return remember { { currentOnResult(ProviderResult.NotConfigured) } }
}
