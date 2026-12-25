/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.kimchii.data.AuthService
import com.app.kimchii.data.AuthState
import com.app.kimchii.data.LogoutResult
import com.app.kimchii.data.LogoutService
import com.app.kimchii.data.Profile
import com.app.kimchii.data.toUserMessage
import com.app.kimchii.model.UiText
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.auth_code_sent
import kimchii.shared.generated.resources.error_nickname_missing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The screens someone can be on before they are signed in. */
enum class AuthStep {
    SignIn,
    SignUp,

    /** Typing the code that proves a new account's email address is real. */
    ConfirmEmail,

    /** Asking for a password-reset code. */
    ForgotPassword,

    /** Typing that code together with the new password. */
    NewPassword
}

/** What the sign-in screens and the profile sheet show, and what their buttons do. */
class AuthViewModel(
    private val auth: AuthService,
    private val logout: LogoutService,
    /** Puts a new nickname on the user's groups and memories. Passed in because those are not this class's business. */
    private val useNameEverywhere: suspend (String) -> Unit
) : ViewModel() {

    /**
     * True between a reset code being accepted and the new password being saved. The server
     * signs the user in as soon as the code is right, so without this the app would open
     * before the password had actually been changed.
     */
    private val settingNewPassword = MutableStateFlow(false)

    val authState: StateFlow<AuthState> =
        combine(auth.authState, settingNewPassword) { state, setting ->
            if (setting && state == AuthState.SignedIn) AuthState.SignedOut else state
        }.stateIn(viewModelScope, WhileScreenIsShown, AuthState.Loading)

    val profile: StateFlow<Profile?> =
        auth.profile.stateIn(viewModelScope, WhileScreenIsShown, null)

    private val _step = MutableStateFlow(AuthStep.SignIn)
    val step: StateFlow<AuthStep> = _step.asStateFlow()

    // Set when logging out would lose this many changes; the UI then asks before going on.
    private val _unsyncedOnLogout = MutableStateFlow<Int?>(null)
    val unsyncedOnLogout: StateFlow<Int?> = _unsyncedOnLogout.asStateFlow()

    private val _error = MutableStateFlow<UiText?>(null)
    val error: StateFlow<UiText?> = _error.asStateFlow()

    /** Good news or a next step, such as "a new code is on its way". */
    private val _info = MutableStateFlow<UiText?>(null)
    val info: StateFlow<UiText?> = _info.asStateFlow()

    /** True while a request is on its way, so buttons can't be pressed twice. */
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** Moves to another sign-in screen, leaving behind any message from the one before. */
    fun show(step: AuthStep) {
        _step.value = step
        clearMessages()
    }

    fun signUp(email: String, password: String, nickname: String) {
        if (nickname.isBlank()) {
            _error.value = UiText.Resource(Res.string.error_nickname_missing)
            return
        }
        launchBusy {
            val needsConfirmation = auth.signUp(email.trim(), password, nickname.trim())
            if (needsConfirmation) _step.value = AuthStep.ConfirmEmail
        }
    }

    fun signIn(email: String, password: String) {
        launchBusy {
            val needsConfirmation = auth.signIn(email.trim(), password)
            if (needsConfirmation) _step.value = AuthStep.ConfirmEmail
        }
    }

    /** Finishes signing up with the code from the confirmation email. */
    fun confirmEmail(email: String, code: String) {
        launchBusy {
            auth.confirmEmail(email.trim(), code)
            // Signed in now. Next time this screen is shown it should start at the beginning.
            _step.value = AuthStep.SignIn
        }
    }

    /** Emails a code for choosing a new password, then asks for it. */
    fun sendPasswordReset(email: String) {
        launchBusy {
            auth.sendPasswordReset(email.trim())
            _step.value = AuthStep.NewPassword
        }
    }

    /** Emails another code for whichever step is showing. */
    fun resendCode(email: String) {
        launchBusy {
            if (_step.value == AuthStep.NewPassword) {
                auth.sendPasswordReset(email.trim())
            } else {
                auth.resendConfirmation(email.trim())
            }
            _info.value = UiText.Resource(Res.string.auth_code_sent)
        }
    }

    /** Sets a new password, using the code from the reset email as proof of who is asking. */
    fun resetPassword(email: String, code: String, newPassword: String) {
        launchBusy {
            settingNewPassword.value = true
            try {
                auth.verifyResetCode(email.trim(), code)
                saveNewPasswordOrStartOver(newPassword)
                _step.value = AuthStep.SignIn
            } finally {
                settingNewPassword.value = false
            }
        }
    }

    /**
     * The code has been used up by now and the user is half signed in. If the password can't
     * be saved, undo that sign-in (clearing anything it downloaded) and send them back to ask
     * for a new code; the reason is shown there.
     */
    private suspend fun saveNewPasswordOrStartOver(newPassword: String) {
        try {
            auth.setPassword(newPassword)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logout.logOut(discardUnsynced = true)
            _step.value = AuthStep.ForgotPassword
            throw e
        }
    }

    /** Sets or changes the nickname: in the user's groups and on their memories first, then on the account. */
    fun setNickname(nickname: String) {
        if (nickname.isBlank()) return
        launchBusy {
            // The step more likely to fail goes first, so a failure leaves nothing half-changed.
            useNameEverywhere(nickname.trim())
            auth.setNickname(nickname.trim())
        }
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

    /** Deletes the account for good. On success the app drops back to the sign-in screen by itself. */
    fun deleteAccount() {
        launchBusy { logout.deleteAccount() }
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
