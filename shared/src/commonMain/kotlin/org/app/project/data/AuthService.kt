/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/** Whether someone is signed in. [Loading] is the moment at startup before that is known. */
enum class AuthState { Loading, SignedOut, SignedIn }

const val NICKNAME_MAX_LENGTH = 30

/** The name the nickname is saved under on the account. */
private const val NICKNAME_KEY = "nickname"

/**
 * Last-resort name for an account with neither a nickname nor an email address.
 * It is saved with what the user adds, so it is data rather than a label and is not in the strings file.
 */
private const val FALLBACK_NAME = "Me"

/** Who is signed in. [nickname] is null for accounts made before nicknames existed. */
data class Profile(val email: String, val nickname: String?) {
    val emailName: String get() = email.substringBefore('@')

    /** What to call this person when a name is needed either way. */
    val displayName: String get() = nickname ?: emailName.ifBlank { FALLBACK_NAME }
}

/** Accounts: signing up, in and out, and who is signed in right now. Talks to Supabase Auth. */
class AuthService {

    /** Returns true when the account still has to be confirmed by email before signing in. */
    suspend fun signUp(email: String, password: String, nickname: String): Boolean {
        supabase.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            // Stored by Supabase on the account itself, so it follows the user to any phone.
            data = buildJsonObject { put(NICKNAME_KEY, nickname) }
        }
        return supabase.auth.currentSessionOrNull() == null
    }

    /** Throws if the email or password is wrong. */
    suspend fun signIn(email: String, password: String) {
        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    /** Never throws: signing out always works on this phone, online or not. */
    suspend fun signOut() {
        try {
            supabase.auth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The server couldn't be told (e.g. offline). Still forget the session on this phone.
            supabase.auth.clearSession()
        }
    }

    /** For accounts made before nicknames existed. */
    suspend fun setNickname(nickname: String) {
        supabase.auth.updateUser { data { put(NICKNAME_KEY, nickname) } }
    }

    /** The signed-in user's profile, or null when signed out. Updates when the nickname changes. */
    val profile: Flow<Profile?> =
        supabase.auth.sessionStatus.map { status ->
            when (status) {
                is SessionStatus.Authenticated -> status.session.user?.toProfile()
                // Offline with an expired session: the user is still in the saved copy.
                is SessionStatus.RefreshFailure ->
                    supabase.auth.sessionManager.loadSessionOrNull()?.user?.toProfile()
                else -> null
            }
        }

    /** The profile as it is this instant, without waiting. Null when signed out. */
    fun currentProfile(): Profile? = supabase.auth.currentUserOrNull()?.toProfile()

    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    /** Follows the session: loading at startup, then signed in or out. */
    val authState: Flow<AuthState> =
        supabase.auth.sessionStatus.map { status ->
            when (status) {
                is SessionStatus.Initializing -> AuthState.Loading
                is SessionStatus.NotAuthenticated -> AuthState.SignedOut
                // RefreshFailure = a stored session that couldn't be refreshed (e.g. offline).
                // The user is still signed in, so keep them in the app.
                is SessionStatus.Authenticated,
                is SessionStatus.RefreshFailure -> AuthState.SignedIn
            }
        }
}

private fun UserInfo.toProfile() = Profile(
    email = email.orEmpty(),
    nickname = (userMetadata?.get(NICKNAME_KEY) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
)
