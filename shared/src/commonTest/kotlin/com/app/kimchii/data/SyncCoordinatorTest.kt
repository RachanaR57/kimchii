/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import com.app.kimchii.model.UiText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class SyncCoordinatorTest {

    @Test
    fun syncsOnceTheUserIsSignedIn() = runTest {
        var runs = 0
        val auth = MutableStateFlow(AuthState.Loading)
        val coordinator = SyncCoordinator(backgroundScope, auth) { runs++ }

        runCurrent()
        assertEquals(0, runs, "no sync while the session is still loading")

        auth.value = AuthState.SignedIn
        runCurrent()
        assertEquals(1, runs)
        assertEquals(SyncStatus.Idle, coordinator.status.value)
    }

    @Test
    fun doesNotSyncWhenSignedOut() = runTest {
        var runs = 0
        SyncCoordinator(backgroundScope, MutableStateFlow(AuthState.SignedOut)) { runs++ }

        runCurrent()
        assertEquals(0, runs)
    }

    @Test
    fun aFailedSyncIsReportedAndARetryClearsIt() = runTest {
        var shouldFail = true
        val coordinator = SyncCoordinator(backgroundScope, MutableStateFlow(AuthState.Loading)) {
            if (shouldFail) error("no connection")
        }

        coordinator.requestSync()
        runCurrent()
        val failed = assertIs<SyncStatus.Failed>(coordinator.status.value)
        assertEquals(UiText.Plain("no connection"), failed.reason)

        shouldFail = false
        coordinator.requestSync()
        runCurrent()
        assertEquals(SyncStatus.Idle, coordinator.status.value)
    }

    @Test
    fun requestsMadeDuringASyncBecomeOneFollowUpSync() = runTest {
        var runs = 0
        val firstRunMayFinish = CompletableDeferred<Unit>()
        val coordinator = SyncCoordinator(backgroundScope, MutableStateFlow(AuthState.Loading)) {
            runs++
            if (runs == 1) firstRunMayFinish.await()
        }

        coordinator.requestSync()
        runCurrent()
        assertEquals(SyncStatus.Syncing, coordinator.status.value)

        // three saves while the first sync is still running
        repeat(3) { coordinator.requestSync() }
        firstRunMayFinish.complete(Unit)
        runCurrent()

        assertEquals(2, runs, "one follow-up sync, not three")
        assertEquals(SyncStatus.Idle, coordinator.status.value)
    }

    @Test
    fun comingBackToTheAppSyncsUnlessASyncIsAlreadyRunning() = runTest {
        var runs = 0
        val firstRunMayFinish = CompletableDeferred<Unit>()
        val coordinator = SyncCoordinator(backgroundScope, MutableStateFlow(AuthState.Loading)) {
            runs++
            if (runs == 1) firstRunMayFinish.await()
        }

        // Opening the app: a sync is running when the screen appears, so no second one is queued.
        coordinator.requestSync()
        runCurrent()
        coordinator.requestSyncUnlessRunning()
        firstRunMayFinish.complete(Unit)
        runCurrent()
        assertEquals(1, runs)

        // Later the user returns from another app, with nothing running: that syncs.
        coordinator.requestSyncUnlessRunning()
        runCurrent()
        assertEquals(2, runs)
    }
}
