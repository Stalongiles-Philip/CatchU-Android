package com.catchu.app.navigation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.core.session.AuthState
import com.catchu.app.core.session.SessionRepository
import com.catchu.app.feature.auth.social.ProviderSignOut
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SessionViewModel"
private val READ_RETRY_DELAY = 1.seconds

/** Lives as long as the activity and tells [CatchUApp] when the user signs in or out. */
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val providerSignOut: ProviderSignOut
) : ViewModel() {
    /** Null until the stored session has been read. */
    val authState: StateFlow<AuthState?> = sessionRepository.authState
        .retryWhen { cause, _ ->
            val retry = cause is IOException
            if (retry) delay(READ_RETRY_DELAY)
            retry
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    private var signingOut: Job? = null

    /**
     * The user tapped Sign out: ends this session and forgets the Google and Facebook accounts.
     * A second tap while that runs does nothing.
     */
    fun onSignOut() {
        if (signingOut?.isActive == true) return
        signingOut = viewModelScope.launch {
            val sessionEnded = try {
                sessionRepository.signOut()
                true
            } catch (e: IOException) {
                // The user is still signed in and still sees the button, so they can try again.
                Log.e(TAG, "Could not delete the session", e)
                false
            }
            // Outside the try: forgetting the accounts is best effort and logs its own failures, so
            // none of them can be reported as a session that could not be deleted.
            if (sessionEnded) providerSignOut.signOut()
        }
    }
}
