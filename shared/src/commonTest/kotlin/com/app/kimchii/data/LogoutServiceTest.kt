/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalCoroutinesApi::class)
class LogoutServiceTest {

    /** A pretend phone: some unsynced changes, a network that may be down, and a log of what happened. */
    private class FakePhone(scope: TestScope, var unsynced: Int, var online: Boolean) {
        val events = mutableListOf<String>()
        val sync = SyncCoordinator(scope.backgroundScope, MutableStateFlow(AuthState.Loading)) {
            events += "sync"
            if (!online) error("offline")
            unsynced = 0
        }
        val logout = LogoutService(
            sync = sync,
            countUnsynced = { unsynced },
            clearPhone = { events += "clear"; unsynced = 0 },
            signOut = { events += "signOut" },
            deleteOnServer = {
                if (!online) error("offline")
                events += "delete"
            }
        )
    }

    @Test
    fun withEverythingSyncedItClearsThePhoneThenSignsOut() = runTest {
        val phone = FakePhone(this, unsynced = 0, online = true)
        assertEquals(LogoutResult.LoggedOut, phone.logout.logOut(discardUnsynced = false))
        assertEquals(listOf("clear", "signOut"), phone.events)
    }

    @Test
    fun unsyncedChangesAreUploadedBeforeClearing() = runTest {
        val phone = FakePhone(this, unsynced = 2, online = true)
        assertEquals(LogoutResult.LoggedOut, phone.logout.logOut(discardUnsynced = false))
        assertEquals(listOf("sync", "clear", "signOut"), phone.events)
    }

    @Test
    fun ifTheUploadFailsNothingIsDeletedAndTheUserIsAsked() = runTest {
        val phone = FakePhone(this, unsynced = 2, online = false)
        assertEquals(LogoutResult.Unsynced(2), phone.logout.logOut(discardUnsynced = false))
        assertEquals(listOf("sync"), phone.events)
    }

    @Test
    fun loggingOutAnywayDiscardsTheUnsyncedChanges() = runTest {
        val phone = FakePhone(this, unsynced = 2, online = false)
        assertEquals(LogoutResult.LoggedOut, phone.logout.logOut(discardUnsynced = true))
        assertEquals(listOf("clear", "signOut"), phone.events)
    }

    @Test
    fun deletingTheAccountDeletesOnTheServerThenClearsThePhone() = runTest {
        val phone = FakePhone(this, unsynced = 2, online = true)
        phone.logout.deleteAccount()
        assertEquals(listOf("delete", "clear", "signOut"), phone.events)
    }

    @Test
    fun ifTheAccountCannotBeDeletedThePhoneIsLeftAsItWas() = runTest {
        val phone = FakePhone(this, unsynced = 2, online = false)
        assertFailsWith<IllegalStateException> { phone.logout.deleteAccount() }
        assertEquals(emptyList(), phone.events)
        assertEquals(2, phone.unsynced)
    }

    @Test
    fun waitsForARunningSyncBeforeClearing() = runTest {
        val events = mutableListOf<String>()
        val syncMayFinish = CompletableDeferred<Unit>()
        val sync = SyncCoordinator(backgroundScope, MutableStateFlow(AuthState.Loading)) {
            syncMayFinish.await()
            events += "sync finished"
        }
        val logout = LogoutService(sync, { 0 }, { events += "clear" }, { events += "signOut" }, { })

        sync.requestSync()
        runCurrent()
        val job = launch { logout.logOut(discardUnsynced = false) }
        runCurrent()
        assertEquals(emptyList(), events)

        syncMayFinish.complete(Unit)
        job.join()
        assertEquals(listOf("sync finished", "clear", "signOut"), events)
    }
}
