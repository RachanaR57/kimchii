package org.app.project.data

sealed interface LogoutResult {
    data object LoggedOut : LogoutResult

    /** Nothing happened yet: this many changes exist only on this phone and would be lost. */
    data class Unsynced(val changes: Int) : LogoutResult
}

/**
 * Logs out without losing or leaking anything.
 *
 * Entries on the phone aren't tied to an account, so they must be cleared on logout; otherwise
 * the next person to sign in would see them and sync them into their own space. Because clearing
 * is permanent, anything not yet in the cloud is synced first, and the user is warned if it can't be.
 */
class LogoutService(
    private val sync: SyncCoordinator,
    private val countUnsynced: suspend () -> Int,
    private val clearPhone: suspend () -> Unit,
    private val signOut: suspend () -> Unit
) {
    suspend fun logOut(discardUnsynced: Boolean): LogoutResult {
        if (!discardUnsynced && countUnsynced() > 0) sync.syncNow()

        return sync.whilePaused {
            val unsynced = countUnsynced()
            if (unsynced > 0 && !discardUnsynced) {
                LogoutResult.Unsynced(unsynced)
            } else {
                // Clear first: if the app is killed between these two lines, the user is still
                // signed in and the next sync simply downloads everything again.
                clearPhone()
                signOut()
                LogoutResult.LoggedOut
            }
        }
    }
}
