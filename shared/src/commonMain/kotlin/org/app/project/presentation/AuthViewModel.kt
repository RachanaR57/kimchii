/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.auth_confirm_email
import kimchii.shared.generated.resources.error_nickname_missing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.app.project.data.AuthService
import org.app.project.data.AuthState
import org.app.project.data.LogoutResult
import org.app.project.data.LogoutService
import org.app.project.data.Profile
import org.app.project.data.toUserMessage
import org.app.project.model.UiText

/** What the sign-in screen and the profile sheet show, and what their buttons do. */
class AuthViewModel(
    private val auth: AuthService,
    private val logout: LogoutService
) : ViewModel() {

    val authState: StateFlow<AuthState> =
        auth.authState.stateIn(viewModelScope, WhileScreenIsShown, AuthState.Loading)

    val profile: StateFlow<Profile?> =
        auth.profile.stateIn(viewModelScope, WhileScreenIsShown, null)

    // Set when logging out would lose this many changes; the UI then asks before going on.
    private val _unsyncedOnLogout = MutableStateFlow<Int?>(null)
    val unsyncedOnLogout: StateFlow<Int?> = _unsyncedOnLogout.asStateFlow()

    private val _error = MutableStateFlow<UiText?>(null)
    val error: StateFlow<UiText?> = _error.asStateFlow()

    /** Good news or a next step, such as "check your email". */
    private val _info = MutableStateFlow<UiText?>(null)
    val info: StateFlow<UiText?> = _info.asStateFlow()

    /** True while a request is on its way, so buttons can't be pressed twice. */
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun signUp(email: String, password: String, nickname: String) {
        if (nickname.isBlank()) {
            _error.value = UiText.Resource(Res.string.error_nickname_missing)
            return
        }
        launchBusy {
            val needsConfirmation = auth.signUp(email.trim(), password, nickname.trim())
            if (needsConfirmation) {
                _info.value = UiText.Resource(Res.string.auth_confirm_email)
            }
        }
    }

    fun signIn(email: String, password: String) {
        launchBusy { auth.signIn(email.trim(), password) }
    }

    fun setNickname(nickname: String) {
        if (nickname.isBlank()) return
        launchBusy { auth.setNickname(nickname.trim()) }
    }

    /** @param discardUnsynced true once the user has been warned and chose to go on anyway */
    fun logOut(discardUnsynced: Boolean = false) {
        launchBusy {
            _unsyncedOnLogout.value = when (val result = logout.logOut(discardUnsynced)) {
                is LogoutResult.Unsynced -> result.changes
                LogoutResult.LoggedOut -> null
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun clearMessages() {
        _unsyncedOnLogout.value = null
        _error.value = null
        _info.value = null
    }

    /** Runs [block] with [busy] on, and turns anything it throws into [error]. One at a time. */
    private fun launchBusy(block: suspend () -> Unit) {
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
}
