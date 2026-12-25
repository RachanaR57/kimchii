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
import com.app.kimchii.model.isBy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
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
        /** Who reported which memory: pairs of (user, memory id). */
        val reports = mutableSetOf<Pair<String, String>>()
        var online = true
        var clock = 1_000_000_000L   // far enough on that the five-minute overlap matters

        fun groupsOf(user: String) = members.filter { it.userId == user }.map { it.groupId }.toSet()

        /** Like the real server: it records who added a memory, and only they may change it. */
        fun store(row: EntryRow, user: String) {
            val old = entries[row.id]
            if (old != null) check(old.createdByUser == user) { "only the author may change a memory" }
            if (old != null && row.updatedAt < old.updatedAt) return
            // A phone's save keeps the name already on the memory; only a name change replaces it.
            entries[row.id] = row.copy(createdBy = old?.createdBy ?: row.createdBy, createdByUser = user, syncedAt = ++clock)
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
            rows.forEach { check(it.spaceId in mine) { "not allowed" }; server.store(it, user) }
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

        override suspend fun changeMyName(name: String) {
            mine()
            val renamed = server.members.map { if (it.userId == user) it.copy(displayName = name) else it }
            server.members.clear()
            server.members += renamed
            server.entries.values.filter { it.createdByUser == user }.forEach { memory ->
                server.entries[memory.id] =
                    memory.copy(createdBy = name, updatedAt = memory.updatedAt + 1, syncedAt = ++server.clock)
            }
        }

        override suspend fun renameGroup(groupId: String, name: String) {
            mine()
            check(server.members.any { it.groupId == groupId && it.userId == user && it.role == ROLE_OWNER }) {
                "Only the owner can rename the group"
            }
            server.groups[groupId] = GroupRow(groupId, name)
        }

        override suspend fun removeMemory(entryId: String) {
            val memory = server.entries[entryId]?.takeIf { it.spaceId in mine() } ?: error("Memory not found")
            val ownsGroup = server.members.any { it.groupId == memory.spaceId && it.userId == user && it.role == ROLE_OWNER }
            check(ownsGroup || memory.createdByUser == user) { "Only the group's owner can remove this memory" }
            server.entries[entryId] = memory.copy(isDeleted = true, updatedAt = memory.updatedAt + 1, syncedAt = ++server.clock)
        }

        override suspend fun reportMemory(entryId: String) {
            val memory = server.entries[entryId]?.takeIf { it.spaceId in mine() } ?: error("Memory not found")
            check(memory.createdByUser != user) { "You added this memory yourself" }
            server.reports += user to entryId
        }

        override suspend fun reportedMemories() = mine().let { server.reports.filter { it.first == user }.map { it.second } }
    }

    private class Phone(server: FakeServer, user: String) {
        val profile = Profile(user, "$user@example.com", user)
        val db = Room.inMemoryDatabaseBuilder<AppDatabase>().setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Default).build()
        val cloud = FakeCloud(server, user)
        val service = SyncService(db.entryDao(), db.groupDao(), cloud, { user }, { JUST_ME })
        val coordinator = SyncCoordinator(CoroutineScope(Dispatchers.Default), MutableStateFlow(AuthState.Loading)) { service.sync(profile) }
        val groups = GroupRepository(db.groupDao(), db.entryDao(), cloud, service, coordinator, { user }, { profile })
        val memories = EntryRepositoryImpl(db.entryDao(), cloud)

        suspend fun sync() = service.sync(profile)
        suspend fun add(id: String, groupId: String, at: Long = 1, notes: String? = null) =
            memories.add(Entry(id = id, groupId = groupId, type = EntryType.FOOD, city = "Bengaluru", date = "2026-12-15",
                country = "India", notes = notes, createdBy = profile.displayName, createdByUser = profile.id,
                createdAt = at, updatedAt = at))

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
        // Rachana on two devices, and Meera in the same group. Only Rachana can change her memory.
        val phone = Phone(server, "rachana"); val tablet = Phone(server, "rachana"); val meera = Phone(server, "meera")
        phone.groups.create("g1", "Friday Beats", "Rachana")
        phone.add("a", "g1", at = 1, notes = "first"); phone.sync()
        tablet.sync()
        meera.groups.join("CODE-g1", "Meera"); meera.sync()

        tablet.memories.update(tablet.memories.getById("a")!!.copy(notes = "older", updatedAt = 5))
        phone.memories.update(phone.memories.getById("a")!!.copy(notes = "newer", updatedAt = 9))
        phone.sync(); tablet.sync(); phone.sync(); meera.sync()
        assertEquals("newer", tablet.memories.getById("a")!!.notes)
        assertEquals("newer", phone.memories.getById("a")!!.notes)
        assertEquals("newer", meera.memories.getById("a")!!.notes)

        tablet.memories.softDelete("a"); tablet.sync(); phone.sync(); meera.sync()
        assertTrue(phone.ids("g1").isEmpty())
        assertTrue(meera.ids("g1").isEmpty())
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

    @Test
    fun onlyTheAuthorCanChangeAMemory() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")
        val meera = Phone(server, "meera")

        rachana.groups.create("g1", "Friday Beats", "Rachana")
        rachana.add("a", "g1", notes = "Mine")
        rachana.sync()
        assertTrue(meera.groups.join("CODE-g1", "Meera"))
        meera.sync()

        // Meera's phone knows whose it is, so it can hide Edit and Delete.
        val copy = assertNotNull(meera.memories.getById("a"))
        assertEquals("rachana", copy.createdByUser)
        assertFalse(copy.isBy("meera"))
        assertTrue(copy.isBy("rachana"))

        // Even if a change is forced in on Meera's phone, it never reaches the server,
        // syncing still works, and her copy goes back to what Rachana wrote.
        meera.memories.update(copy.copy(notes = "Changed by Meera", updatedAt = copy.updatedAt + 10))
        meera.sync()
        assertEquals("Mine", server.entries.getValue("a").notes)
        assertEquals("Mine", meera.memories.getById("a")?.notes)

        // The author still can.
        val mine = assertNotNull(rachana.memories.getById("a"))
        rachana.memories.update(mine.copy(notes = "Edited by me", updatedAt = mine.updatedAt + 20))
        rachana.sync()
        meera.sync()
        assertEquals("Edited by me", meera.memories.getById("a")?.notes)
    }

    @Test
    fun aMemoryWithNoAccountBelongsToNobody() {
        val orphan = Entry(id = "x", groupId = "g1", type = EntryType.FOOD, city = "Seoul", date = "2026-01-05",
            country = "South Korea", createdBy = "Rachana", createdAt = 1, updatedAt = 1)
        assertFalse(orphan.isBy("rachana"))
        assertFalse(orphan.isBy(null))
    }

    @Test
    fun theOwnerCanRemoveAnyonesMemoryAndNobodyElseCan() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")   // the owner
        val meera = Phone(server, "meera")
        rachana.groups.create("g1", "Friday Beats", "Rachana")
        rachana.add("hers", "g1"); rachana.sync()
        assertTrue(meera.groups.join("CODE-g1", "Meera"))
        meera.add("meeras", "g1"); meera.sync(); rachana.sync()

        // A member who is not the owner is refused, and nothing changes.
        assertFails { meera.memories.removeForEveryone("hers") }
        assertEquals(setOf("hers", "meeras"), meera.ids("g1"))

        // The owner removes it: gone on her phone at once, and on Meera's after a sync.
        rachana.memories.removeForEveryone("meeras")
        assertEquals(setOf("hers"), rachana.ids("g1"))
        rachana.sync(); meera.sync()
        assertEquals(setOf("hers"), meera.ids("g1"))
        assertEquals(setOf("hers"), rachana.ids("g1"))
    }

    @Test
    fun aReportedMemoryIsHiddenOnlyFromWhoeverReportedIt() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")
        val meera = Phone(server, "meera")
        rachana.groups.create("g1", "Friday Beats", "Rachana")
        rachana.add("a", "g1"); rachana.add("b", "g1"); rachana.sync()
        assertTrue(meera.groups.join("CODE-g1", "Meera"))
        meera.sync()

        meera.memories.report("a")
        assertEquals(setOf("b"), meera.ids("g1"))
        assertEquals(1, meera.groups.groups.first().single().entryCount)

        // Syncing does not bring it back, and its author still sees it.
        meera.sync(); rachana.sync()
        assertEquals(setOf("b"), meera.ids("g1"))
        assertEquals(setOf("a", "b"), rachana.ids("g1"))

        // It stays hidden on a phone Meera signs in to later.
        val meerasNewPhone = Phone(server, "meera")
        meerasNewPhone.sync()
        assertEquals(setOf("b"), meerasNewPhone.ids("g1"))

        // Nobody can report their own memory.
        assertFails { rachana.memories.report("b") }
    }

    @Test
    fun aNewNicknameShowsInEveryGroupAndOnOldMemories() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")
        val meera = Phone(server, "meera")
        rachana.groups.create("g1", "Friday Beats", "Rachana")
        rachana.groups.create("g2", "Family", "Rachana")
        rachana.add("a", "g1"); rachana.add("b", "g2"); rachana.sync()
        assertTrue(meera.groups.join("CODE-g1", "Meera"))
        meera.add("hers", "g1"); meera.sync(); rachana.sync()

        rachana.groups.changeMyName("Rach")

        // On her own phone at once: both groups, and the memories she added.
        assertEquals(setOf("Rach"), rachana.groups.groups.first().map { it.myName }.toSet())
        assertEquals("Rach", rachana.memories.getById("a")?.createdBy)
        assertEquals("Rach", rachana.memories.getById("b")?.createdBy)

        // For Meera after a sync, and Meera's own memory keeps the name it was added under.
        meera.sync()
        assertEquals("Rach", meera.memories.getById("a")?.createdBy)
        assertEquals(meera.profile.displayName, meera.memories.getById("hers")?.createdBy)
        assertEquals(setOf("Rach", "Meera"), meera.groups.members("g1").first().map { it.name }.toSet())

        // An edit she makes afterwards does not bring the old name back.
        val mine = assertNotNull(rachana.memories.getById("a"))
        rachana.memories.update(mine.copy(notes = "edited", updatedAt = mine.updatedAt + 50))
        rachana.sync(); meera.sync()
        assertEquals("Rach", meera.memories.getById("a")?.createdBy)
        assertEquals("edited", meera.memories.getById("a")?.notes)
    }

    @Test
    fun onlyTheOwnerCanRenameAGroup() = test {
        val server = FakeServer()
        val rachana = Phone(server, "rachana")
        val meera = Phone(server, "meera")
        rachana.groups.create("g1", "Friday Beats", "Rachana")
        assertTrue(meera.groups.join("CODE-g1", "Meera"))

        assertFails { meera.groups.rename("g1", "Meera's group") }
        assertEquals("Friday Beats", server.groups.getValue("g1").name)

        rachana.groups.rename("g1", "Saturday Beats")
        assertEquals("Saturday Beats", rachana.groups.groups.first().single().name)
        meera.sync()
        assertEquals("Saturday Beats", meera.groups.groups.first().single().name)
    }
}
