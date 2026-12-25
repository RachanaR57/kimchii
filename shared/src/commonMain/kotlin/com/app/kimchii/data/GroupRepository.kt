/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import com.app.kimchii.model.Group
import com.app.kimchii.model.GroupMember
import com.app.kimchii.model.Invite
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.error_sign_in_again
import kimchii.shared.generated.resources.error_unsynced_before_leaving
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * The UI's one door to groups. Reading comes from this phone, so it works offline.
 * Changing a group involves other people, so those calls need the network and throw without it.
 */
class GroupRepository(
    private val groupDao: GroupDao,
    private val entryDao: EntryDao,
    private val cloud: Cloud,
    private val syncService: SyncService,
    private val sync: SyncCoordinator,
    private val currentUserId: () -> String?,
    private val currentProfile: () -> Profile?
) {
    /** The user's groups, in name order, updating as they change. */
    val groups: Flow<List<Group>> = groupDao.observeGroups().map { list ->
        list.map { row ->
            Group(
                id = row.id,
                name = row.name,
                isOwner = row.role == ROLE_OWNER,
                myName = row.myName,
                isActive = row.isActive,
                memberCount = row.memberCount,
                entryCount = row.entryCount
            )
        }
    }

    /** How many groups the server says the user has, or null until it has been asked. */
    val groupsInCloud: StateFlow<Int?> = syncService.groupsInCloud

    /** True while memories saved before groups existed are still waiting for a group. */
    val hasUngrouped: Flow<Boolean> = entryDao.observeUngroupedCount().map { count -> count > 0 }

    /** The people in a group, owner first. */
    fun members(groupId: String): Flow<List<GroupMember>> =
        combine(groupDao.observeMembers(groupId), groups) { members, groups ->
            val myName = groups.find { it.id == groupId }?.myName
            val me = currentUserId()
            members.map { member ->
                val isMe = member.userId == me
                GroupMember(
                    userId = member.userId,
                    // The user's own name comes from this phone, which knows it before the server does.
                    name = if (isMe) myName ?: member.name else member.name,
                    isOwner = member.role == ROLE_OWNER,
                    isMe = isMe
                )
            }
        }

    /** Chooses the group that Home shows. Remembered on this phone only. */
    suspend fun setActive(groupId: String) = groupDao.setActive(groupId)

    // Syncing is paused around these, so a sync that read the old list of groups can't overwrite the new one.

    /** Makes a group and opens it. [id] is chosen by the caller so that trying twice makes one group. */
    suspend fun create(id: String, name: String, myName: String) {
        sync.whilePaused {
            cloud.createGroup(id, name.trim(), myName.trim())
            refreshAndOpen(id)
        }
        sync.requestSync()
    }

    /** False if the code is wrong or has expired. */
    suspend fun join(code: String, myName: String): Boolean {
        val joined = sync.whilePaused {
            cloud.joinGroup(code, myName.trim())?.also { groupId -> refreshAndOpen(groupId) }
        }
        if (joined != null) sync.requestSync()
        return joined != null
    }

    /** The group's invite code. With [renew], a new one that replaces the old. */
    suspend fun invite(groupId: String, renew: Boolean): Invite =
        cloud.invite(groupId, renew).let { row -> Invite(row.code, row.expiresAt) }

    /** Gives a group a new name. Only its owner can. */
    suspend fun rename(groupId: String, name: String) {
        sync.whilePaused {
            cloud.renameGroup(groupId, name.trim())
            refresh()
        }
    }

    /**
     * Uses [name] for the signed-in user in every group, and on the memories they added.
     * The server changes its copies; this phone's are changed here straight away, so that a
     * memory edited before the next sync is not uploaded under the old name.
     */
    suspend fun changeMyName(name: String) {
        val me = currentUserId() ?: throw UserFacingException(Res.string.error_sign_in_again)
        sync.whilePaused {
            cloud.changeMyName(name.trim())
            entryDao.renameAuthor(me, name.trim())
            refresh()
        }
        sync.requestSync()
    }

    /** Takes someone out of a group. Only its owner can. */
    suspend fun removeMember(groupId: String, userId: String) {
        sync.whilePaused {
            cloud.removeMember(groupId, userId)
            refresh()
        }
    }

    /** Leaves the group and removes its memories from this phone. They stay with the group. */
    suspend fun leave(groupId: String) {
        if (entryDao.countUnsynced(groupId) > 0) sync.syncNow()
        sync.whilePaused {
            // Leaving deletes the group's memories from this phone, so nothing unsaved may be left.
            if (entryDao.countUnsynced(groupId) > 0) {
                throw UserFacingException(Res.string.error_unsynced_before_leaving)
            }
            cloud.leaveGroup(groupId)
            entryDao.deleteGroupEntries(groupId)
            refresh()
        }
    }

    private suspend fun refreshAndOpen(groupId: String) {
        refresh()
        groupDao.setActive(groupId)
    }

    private suspend fun refresh() {
        val profile = currentProfile() ?: throw UserFacingException(Res.string.error_sign_in_again)
        syncService.refreshGroups(profile)
    }
}
