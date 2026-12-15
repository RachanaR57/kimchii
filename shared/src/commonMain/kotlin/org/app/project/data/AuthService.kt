package org.app.project.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

enum class AuthState { Loading, SignedOut, SignedIn }

const val NICKNAME_MAX_LENGTH = 30
private const val NICKNAME_KEY = "nickname"

/** Who is signed in. [nickname] is null for accounts made before nicknames existed. */
data class Profile(val email: String, val nickname: String?) {
    val emailName: String get() = email.substringBefore('@')

    /** What to call this person when a name is needed either way. */
    val displayName: String get() = nickname ?: emailName.ifBlank { "Me" }
}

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

    suspend fun signIn(email: String, password: String) {
        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signOut() {
        try {
            supabase.auth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The server couldn't be told (e.g. offline). Still forget the session on this phone.
            supabase.auth.clearSession()
        }
    }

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

    fun currentProfile(): Profile? = supabase.auth.currentUserOrNull()?.toProfile()

    fun currentUserId(): String? =
        supabase.auth.currentUserOrNull()?.id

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

/** A short message that is safe to show in the UI (the raw ones include URLs and headers). */
fun Throwable.toUserMessage(): String = when (this) {
    is AuthRestException -> errorDescription
    is RestException -> description ?: error
    is HttpRequestException -> "Can't reach the server. Check your connection and try again."
    else -> message?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Something went wrong"
}
