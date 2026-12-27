package com.catchu.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.session.SessionRepository
import com.catchu.app.feature.auth.social.ProviderSignOut
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [isDeleting] stays true after success until the screen goes away, so a second tap cannot start another call. */
data class DeleteAccountUiState(val isDeleting: Boolean = false, val error: UiText? = null)

/**
 * Deletes the signed-in user's account. There is nothing to do on success: the session is cleared,
 * and the app leaves the signed-in screens when it sees that.
 */
@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val providerSignOut: ProviderSignOut
) : ViewModel() {
    private val _uiState = MutableStateFlow(DeleteAccountUiState())
    val uiState: StateFlow<DeleteAccountUiState> = _uiState.asStateFlow()

    /** The user confirmed in the dialog: asks the server to delete the account. */
    fun onDeleteConfirmed() {
        if (_uiState.value.isDeleting) return
        _uiState.value = DeleteAccountUiState(isDeleting = true)
        viewModelScope.launch {
            try {
                when (sessionRepository.deleteAccount()) {
                    // Forget the Google and Facebook accounts too, so the next sign-in starts clean.
                    is NetworkResult.Success -> providerSignOut.signOut()
                    is NetworkResult.NetworkError -> fail(R.string.delete_account_offline)
                    is NetworkResult.HttpError, is NetworkResult.UnexpectedError ->
                        fail(R.string.delete_account_error)
                }
            } catch (_: IOException) {
                // The session could not be cleared on this device.
                fail(R.string.delete_account_error)
            }
        }
    }

    fun onErrorShown() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    private fun fail(message: Int) {
        _uiState.value = DeleteAccountUiState(error = UiText.Resource(message))
    }
}
