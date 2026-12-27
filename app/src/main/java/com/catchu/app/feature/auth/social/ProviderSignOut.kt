package com.catchu.app.feature.auth.social

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.ClearCredentialException
import com.catchu.app.BuildConfig
import com.facebook.FacebookException
import com.facebook.FacebookSdk
import com.facebook.login.LoginManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject

private const val TAG = "ProviderSignOut"

/**
 * Forgets the Google and Facebook accounts used to sign in, so the next user picks their own.
 * Best effort, called once CatchU's own session is gone: it logs its failures and does not throw.
 */
fun interface ProviderSignOut {
    suspend fun signOut()
}

internal class DefaultProviderSignOut @Inject constructor(@ApplicationContext private val context: Context) :
    ProviderSignOut {
    override suspend fun signOut() {
        if (BuildConfig.FACEBOOK_CONFIGURED && FacebookSdk.isInitialized()) {
            try {
                LoginManager.getInstance().logOut()
            } catch (e: FacebookException) {
                Log.w(TAG, "Could not forget the Facebook account", e)
            }
        }
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            // Best effort: CatchU's own session is already gone.
            Log.w(TAG, "Could not clear the saved Google account", e)
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal interface ProviderSignOutModule {
    @Binds
    fun bindProviderSignOut(impl: DefaultProviderSignOut): ProviderSignOut
}
