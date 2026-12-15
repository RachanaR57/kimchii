package org.app.project.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.app.project.data.AuthService
import org.app.project.data.AuthState
import org.app.project.data.LogoutResult
import org.app.project.data.LogoutService
import org.app.project.data.Profile
import org.app.project.data.toUserMessage

class AuthViewModel(
    private val auth: AuthService,
    private val logout: LogoutService
) : ViewModel() {

    val authState: StateFlow<AuthState> =
        auth.authState.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AuthState.Loading
        )

    val profile: StateFlow<Profile?> =
        auth.profile.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // Set when logging out would lose this many changes; the UI then asks before going on.
    private val _unsyncedOnLogout = MutableStateFlow<Int?>(null)
    val unsyncedOnLogout: StateFlow<Int?> = _unsyncedOnLogout

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _info = MutableStateFlow<String?>(null)
    val info: StateFlow<String?> = _info

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    fun signUp(email: String, password: String, nickname: String) {
        if (nickname.isBlank()) {
            _error.value = "Choose a nickname"
            return
        }
        run {
            val needsConfirmation = auth.signUp(email.trim(), password, nickname.trim())
            if (needsConfirmation) {
                _info.value = "Check your email to confirm your account, then sign in."
            }
        }
    }

    fun signIn(email: String, password: String) {
        run { auth.signIn(email.trim(), password) }
    }

    fun setNickname(nickname: String) {
        if (nickname.isBlank()) return
        run { auth.setNickname(nickname.trim()) }
    }

    /** @param discardUnsynced true once the user has been warned and chose to go on anyway */
    fun logOut(discardUnsynced: Boolean = false) {
        run {
            _unsyncedOnLogout.value = when (val result = logout.logOut(discardUnsynced)) {
                is LogoutResult.Unsynced -> result.changes
                LogoutResult.LoggedOut -> null
            }
        }
    }

    private fun run(block: suspend () -> Unit) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            _info.value = null
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.toUserMessage()
            } finally {
                _busy.value = false
            }
        }
    }

    fun clearError() { _error.value = null }

    fun clearMessages() {
        _unsyncedOnLogout.value = null
        _error.value = null
        _info.value = null
    }
}
