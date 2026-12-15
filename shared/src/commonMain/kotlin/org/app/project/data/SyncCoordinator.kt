package org.app.project.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** What the last sync is doing, so the UI can show it. */
sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Failed(val reason: String) : SyncStatus
}

/**
 * Decides *when* to sync. [SyncService] knows *how*.
 *
 * A sync runs when the user becomes signed in (which includes opening the app with a saved
 * session) and whenever [requestSync] is called, e.g. after saving an entry.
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

    init {
        // The single worker: takes one request at a time and runs a sync for it.
        scope.launch {
            for (request in requests) syncOnce()
        }
        // Sync as soon as the user is signed in.
        scope.launch {
            authState.distinctUntilChanged().collect { state ->
                if (state == AuthState.SignedIn) requestSync()
            }
        }
    }

    /** Ask for a sync. Returns straight away; the sync happens in the background. */
    fun requestSync() {
        requests.trySend(Unit)
    }

    private suspend fun syncOnce() {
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
