/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

/** How an attempt to log out ended. */
sealed interface LogoutResult {
    data object LoggedOut : LogoutResult

    /** Nothing happened yet: this many changes exist only on this phone and would be lost. */
    data class Unsynced(val changes: Int) : LogoutResult
}

/**
 * Logs out, or deletes the account, without losing or leaking anything.
 *
 * Entries on the phone aren't tied to an account, so they must be cleared on logout; otherwise
 * the next person to sign in would see them and sync them into their own group. Because clearing
 * is permanent, anything not yet in the cloud is synced first, and the user is warned if it can't be.
 *
 * The steps are passed in as functions so this class can be tested without a database or network.
 *
 * @param countUnsynced how many changes exist only on this phone
 * @param clearPhone deletes this phone's copy of everything
 * @param signOut ends the session
 * @param deleteOnServer deletes the account in the cloud; throws if that could not be done
 */
class LogoutService(
    private val sync: SyncCoordinator,
    private val countUnsynced: suspend () -> Int,
    private val clearPhone: suspend () -> Unit,
    private val signOut: suspend () -> Unit,
    private val deleteOnServer: suspend () -> Unit
) {
    /** @param discardUnsynced true once the user has been warned and chose to lose those changes */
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

    /**
     * Deletes the account for good, then leaves this phone as if nobody had ever signed in.
     *
     * The server goes first: if it can't be reached this throws and nothing has changed,
     * so the user can simply try again. Changes that hadn't synced are not uploaded first,
     * because everything is being deleted anyway.
     */
    suspend fun deleteAccount() {
        sync.whilePaused {
            deleteOnServer()
            clearPhone()
            // The server no longer knows this session, which signOut already copes with.
            signOut()
        }
    }
}
