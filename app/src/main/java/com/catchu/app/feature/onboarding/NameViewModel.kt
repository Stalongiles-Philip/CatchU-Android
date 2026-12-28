package com.catchu.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.catchu.app.R
import com.catchu.app.core.common.ui.UiText
import com.catchu.app.core.network.NetworkResult
import com.catchu.app.core.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The longest name, in Unicode code points as the server counts them (plan decision 2). */
const val MAX_NAME_LENGTH = 25

private const val HTTP_BAD_REQUEST = 400

data class NameUiState(val name: String = "", val saving: Boolean = false, val error: UiText? = null) {
    /** As the server counts it: without the spaces around the name, an emoji as one. */
    val length: Int get() = name.trim().let { it.codePointCount(0, it.length) }

    val canSave: Boolean get() = length > 0 && !saving
}

/**
 * The name step, for accounts without a name: phone sign-in gives none. There is nothing to do on
 * success: the app moves on to onboarding when the session has the name.
 */
@HiltViewModel
class NameViewModel @Inject constructor(private val sessionRepository: SessionRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(NameUiState())
    val uiState: StateFlow<NameUiState> = _uiState.asStateFlow()

    /** Keeps one line of at most [MAX_NAME_LENGTH] code points, so a pasted name fits too. */
    fun onNameChange(text: String) {
        val oneLine = text.filterNot(Char::isISOControl)
        _uiState.update { it.copy(name = oneLine.takeCodePoints(MAX_NAME_LENGTH), error = null) }
    }

    /** Does nothing without a name, or while one is being saved. */
    fun onSave() {
        val state = _uiState.value
        if (!state.canSave) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val error = try {
                when (val result = sessionRepository.saveName(state.name.trim())) {
                    // Stays busy until the app moves on.
                    is NetworkResult.Success -> null
                    is NetworkResult.HttpError -> when (result.status) {
                        HTTP_BAD_REQUEST -> R.string.onboarding_name_invalid
                        else -> R.string.onboarding_name_error
                    }
                    is NetworkResult.NetworkError -> R.string.onboarding_offline
                    is NetworkResult.UnexpectedError -> R.string.onboarding_name_error
                }
            } catch (_: IOException) {
                // Saved on the server, but not on this device: saving again is harmless.
                R.string.onboarding_name_error
            }
            if (error != null) _uiState.update { it.copy(saving = false, error = UiText.Resource(error)) }
        }
    }
}

private fun String.takeCodePoints(count: Int): String =
    if (codePointCount(0, length) <= count) this else substring(0, offsetByCodePoints(0, count))
