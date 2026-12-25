/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import com.app.kimchii.model.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What the last sync is doing, so the UI can show it. */
sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Failed(val reason: UiText) : SyncStatus
}

/**
 * Decides *when* to sync. [SyncService] knows *how*.
 *
 * A sync runs when the user becomes signed in (which includes opening the app with a saved
 * session), whenever [requestSync] is called, e.g. after saving an entry, and when the app
 * comes back to the front ([requestSyncUnlessRunning]).
 *
 * @param scope lives as long as the app, so a sync keeps going when a screen closes
 * @param runSync the actual sync; passed in so this class can be tested without a network
 */
class SyncCoordinator(
    scope: CoroutineScope,
    authState: Flow<AuthState>,
    private val runSync: suspend () -> Unit
) {
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    // CONFLATED keeps at most one waiting request. Ten saves while a sync is running
    // become one follow-up sync, not ten, and two syncs never run at the same time.
    private val requests = Channel<Unit>(Channel.CONFLATED)

    // Held while a sync runs, and while logout clears the phone, so the two can't overlap.
    private val mutex = Mutex()

    init {
        // The single worker: takes one request at a time and runs a sync for it.
        scope.launch {
            requests.receiveAsFlow().collect { syncNow() }
        }
        // Sync as soon as the user is signed in.
        scope.launch {
            authState.distinctUntilChanged().collect { state ->
                when (state) {
                    AuthState.SignedIn -> requestSync()
                    // Don't show the last user's sync error to the next one.
                    AuthState.SignedOut -> _status.value = SyncStatus.Idle
                    AuthState.Loading -> Unit
                }
            }
        }
    }

    /** Ask for a sync. Returns straight away; the sync happens in the background. */
    fun requestSync() {
        requests.trySend(Unit)
    }

    /**
     * For when the app comes back to the front: fetch what the rest of the group changed in
     * the meantime. If a sync is already running it is doing exactly that, so nothing is added.
     * That also keeps opening the app, which shows the screen and signs in at once, to one sync.
     */
    fun requestSyncUnlessRunning() {
        if (_status.value != SyncStatus.Syncing) requestSync()
    }

    /** Runs [block] with syncing held back until it finishes. */
    suspend fun <T> whilePaused(block: suspend () -> T): T = mutex.withLock { block() }

    /** Sync and wait for it to finish. A failure is reported through [status], not thrown. */
    suspend fun syncNow() = mutex.withLock {
        _status.value = SyncStatus.Syncing
        _status.value = try {
            runSync()
            SyncStatus.Idle
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SyncStatus.Failed(e.toUserMessage())
        }
    }
}
