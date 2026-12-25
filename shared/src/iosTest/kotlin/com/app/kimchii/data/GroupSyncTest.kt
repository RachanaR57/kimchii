/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.app.kimchii.model.Entry
import com.app.kimchii.model.EntryType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Two phones and one pretend server. The phones use the real database code, which is why this
 * runs on the iOS simulator: the bundled SQLite isn't available to Android's desktop tests.
 */
class GroupSyncTest {

    private companion object {
        /** The name the app gives the group it makes for someone's older memories. */
        const val JUST_ME = "Just me"
    }

    private class FakeServer {
        val groups = mutableMapOf<String, GroupRow>()
        val members = mutableListOf<GroupMemberRow>()
        val entries = mutableMapOf<String, EntryRow>()
        val codes = mutableMapOf<String, String>()
        var online = true
        var clock = 1_000_000_000L   // far enough on that the five-minute overlap matters

        fun groupsOf(user: String) = members.filter { it.userId == user }.map { it.groupId }.toSet()

        fun store(row: EntryRow) {
            val old = entries[row.id]
            if (old != null && row.updatedAt < old.updatedAt) return
            entries[row.id] = row.copy(syncedAt = ++clock)
        }
    }

    /** What one signed-in user can do on the server. */
    private class FakeCloud(val server: FakeServer, val user: String) : Cloud {
        private fun mine(): Set<String> {
            check(server.online) { "offline" }
            return server.groupsOf(user)
        }

        override suspend fun groups() = mine().map { server.groups.getValue(it) }
        override suspend fun members() = mine().let { mine -> server.members.filter { it.groupId in mine } }
        override suspend fun entriesSince(groupId: String, syncedAt: Long) =
            if (groupId in mine()) server.entries.values.filter { it.spaceId == groupId && it.syncedAt >= syncedAt } else emptyList()

        override suspend fun push(rows: List<EntryRow>) {
            val mine = mine()
            rows.forEach { check(it.spaceId in mine) { "not allowed" }; server.store(it) }
        }

        override suspend fun createGroup(id: String, name: String, myName: String) {
            mine()
            server.groups[id] = GroupRow(id, name)
            server.members += GroupMemberRow(id, user, myName, ROLE_OWNER)
            server.codes["CODE-$id"] = id
        }

        override suspend fun joinGroup(code: String, myName: String): String? {
            mine()
            val id = server.codes[code] ?: return null
            server.members += GroupMemberRow(id, user, myName)
            return id
        }

        override suspend fun invite(groupId: String, renew: Boolean) = InviteRow("CODE-$groupId", 0)
        override suspend fun leaveGroup(groupId: String) { mine(); server.members.removeAll { it.groupId == groupId && it.userId == user } }
        override suspend fun removeMember(groupId: String, userId: String) { mine(); server.members.removeAll { it.groupId == groupId && it.userId == userId } }
        override suspend fun deleteAccount() { mine(); server.members.removeAll { it.userId == user } }
    }

    private class Phone(server: FakeServer, user: String) {
        val profile = Profile("$user@example.com", user)
        val db = Room.inMemoryDatabaseBuilder<AppDatabase>().setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Default).build()
        val cloud = FakeCloud(server, user)
        val service = SyncService(db.entryDao(), db.groupDao(), cloud, { user }, { JUST_ME })
        val coordinator = SyncCoordinator(CoroutineScope(Dispatchers.Default), MutableStateFlow(AuthState.Loading)) { service.sync(profile) }
        val groups = GroupRepository(db.groupDao(), db.entryDao(), cloud, service, coordinator, { user }, { profile })
        val memories = EntryRepositoryImpl(db.entryDao())

        suspend fun sync() = service.sync(profile)
        suspend fun add(id: String, groupId: String, at: Long = 1, notes: String? = null) =
            memories.add(Entry(id = id, groupId = groupId, type = EntryType.FOOD, city = "Bengaluru", date = "2026-12-15",
                country = "India", notes = notes, createdBy = profile.displayName, createdAt = at, updatedAt = at))

        suspend fun ids(groupId: String) = memories.observeGroup(groupId).first().map { it.id }.toSet()
        suspend fun activeGroup() = groups.groups.first().single { it.isActive }.id
    }

    private fun test(block: suspend () -> Unit) = runBlocking { block() }

    @Test
    fun twoPeopleInOneGroupSeeTheSameMemories() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")
        val meera = Phone(server, "meera")

        rachana.groups.create("g1", "Friday Beats", "Rachana")
        rachana.add("a", "g1")
        rachana.sync()

        assertTrue(meera.groups.join("CODE-g1", "Meera"))
        meera.sync()
        assertEquals(setOf("a"), meera.ids("g1"))
        assertEquals(setOf("Rachana", "Meera"), meera.groups.members("g1").first().map { it.name }.toSet())

        meera.add("b", "g1")
        meera.sync()
        rachana.sync()
        assertEquals(setOf("a", "b"), rachana.ids("g1"))
    }

    @Test
    fun aNewlyJoinedGroupBringsItsOldMemories() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")
        rachana.groups.create("g1", "Friday Beats", "Rachana")
        rachana.add("old", "g1"); rachana.sync()

        // Meera has been syncing another group long after that memory was stored
        val meera = Phone(server, "meera")
        meera.groups.create("g2", "Family", "Meera")
        server.clock += 3_600_000
        meera.add("mine", "g2"); meera.sync(); meera.sync()

        meera.groups.join("CODE-g1", "Meera"); meera.sync()
        assertEquals(setOf("old"), meera.ids("g1"))
        assertEquals(setOf("mine"), meera.ids("g2"))
        assertEquals("g1", meera.activeGroup(), "the group just joined is opened")
    }

    @Test
    fun aMemoryUploadedLateStillReachesEveryone() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana"); val meera = Phone(server, "meera")
        rachana.groups.create("g1", "Friday Beats", "Rachana")
        meera.groups.join("CODE-g1", "Meera"); meera.sync()

        meera.add("offline-dinner", "g1", at = 10)        // logged without a connection
        rachana.add("newer", "g1", at = 5_000); rachana.sync()
        server.clock += 3_600_000
        rachana.sync()
        meera.sync()                                       // uploaded an hour later
        rachana.sync()
        assertEquals(setOf("offline-dinner", "newer"), rachana.ids("g1"))
    }

    @Test
    fun theNewestEditWinsAndDeletesSpread() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana"); val meera = Phone(server, "meera")
        rachana.groups.create("g1", "Friday Beats", "Rachana")
        rachana.add("a", "g1", at = 1, notes = "first"); rachana.sync()
        meera.groups.join("CODE-g1", "Meera"); meera.sync()

        meera.memories.update(meera.memories.getById("a")!!.copy(notes = "older", updatedAt = 5))
        rachana.memories.update(rachana.memories.getById("a")!!.copy(notes = "newer", updatedAt = 9))
        rachana.sync(); meera.sync(); rachana.sync()
        assertEquals("newer", meera.memories.getById("a")!!.notes)
        assertEquals("newer", rachana.memories.getById("a")!!.notes)

        meera.memories.softDelete("a"); meera.sync(); rachana.sync()
        assertTrue(rachana.ids("g1").isEmpty())
    }

    @Test
    fun memoriesFromBeforeGroupsMoveIntoTheExistingGroup() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")
        // as the previous version of the app left things: a group whose member name is the start of the email
        server.groups["g0"] = GroupRow("g0", "rachana's space")
        server.members += GroupMemberRow("g0", "rachana", null, ROLE_OWNER)
        rachana.add("a", NO_GROUP)

        rachana.sync()
        assertEquals(setOf("a"), rachana.ids("g0"))
        assertEquals("g0", server.entries.getValue("a").spaceId)
        assertEquals(0, rachana.db.entryDao().countUnsynced())
    }

    @Test
    fun withoutAnyGroupOldMemoriesGetAPrivateOne() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")
        rachana.add("a", NO_GROUP); rachana.sync()
        assertEquals(JUST_ME, rachana.groups.groups.first().single().name)
        assertEquals(setOf("a"), rachana.ids(rachana.activeGroup()))
    }

    @Test
    fun aWrongCodeChangesNothing() = test {
        val server = FakeServer()
        val meera = Phone(server, "meera"); meera.sync()
        assertFalse(meera.groups.join("NOPE", "Meera"))
        assertTrue(meera.groups.groups.first().isEmpty())
        assertEquals(0, meera.groups.groupsInCloud.value)
    }

    @Test
    fun leavingRemovesTheGroupFromThePhoneButNotFromOthers() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana"); val meera = Phone(server, "meera")
        rachana.groups.create("g1", "Friday Beats", "Rachana"); rachana.sync()
        meera.groups.join("CODE-g1", "Meera")
        meera.add("b", "g1")                               // not synced yet

        meera.groups.leave("g1")                           // uploads it first
        assertNull(meera.memories.getById("b"))
        rachana.sync()
        assertEquals(setOf("b"), rachana.ids("g1"))
        assertEquals(1, rachana.groups.groups.first().single().memberCount)
    }

    @Test
    fun leavingOfflineIsRefusedWhileSomethingIsUnsynced() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")
        rachana.groups.create("g1", "Friday Beats", "Rachana"); rachana.sync()
        rachana.add("a", "g1")
        server.online = false
        assertFailsWith<UserFacingException> { rachana.groups.leave("g1") }
        assertEquals(setOf("a"), rachana.ids("g1"))
    }

    @Test
    fun beingRemovedHidesTheGroup() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana"); val meera = Phone(server, "meera")
        rachana.groups.create("g1", "Friday Beats", "Rachana")
        meera.groups.join("CODE-g1", "Meera"); meera.sync()
        rachana.groups.removeMember("g1", "meera")
        meera.sync()
        assertTrue(meera.groups.groups.first().isEmpty())
    }
}
