package org.app.project.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.app.project.model.Group
import org.app.project.model.GroupMember
import org.app.project.model.Invite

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
    val groups: Flow<List<Group>> = groupDao.observeGroups().map { list ->
        list.map {
            Group(it.id, it.name, it.role == ROLE_OWNER, it.myName, it.isActive, it.memberCount, it.entryCount)
        }
    }

    val groupsInCloud: StateFlow<Int?> = syncService.groupsInCloud

    val hasUngrouped: Flow<Boolean> = entryDao.observeUngroupedCount().map { it > 0 }

    fun members(groupId: String): Flow<List<GroupMember>> =
        combine(groupDao.observeMembers(groupId), groups) { members, groups ->
            val myName = groups.find { it.id == groupId }?.myName
            val me = currentUserId()
            members.map {
                val isMe = it.userId == me
                GroupMember(it.userId, if (isMe) myName ?: it.name else it.name, it.role == ROLE_OWNER, isMe)
            }
        }

    suspend fun setActive(groupId: String) = groupDao.setActive(groupId)

    // Syncing is paused around these, so a sync that read the old list of groups can't overwrite the new one.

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
            cloud.joinGroup(code, myName.trim())?.also { refreshAndOpen(it) }
        }
        if (joined != null) sync.requestSync()
        return joined != null
    }

    suspend fun invite(groupId: String, renew: Boolean): Invite =
        cloud.invite(groupId, renew).let { Invite(it.code, it.expiresAt) }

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
            check(entryDao.countUnsynced(groupId) == 0) {
                "Some memories here haven't synced yet. Try again when you're online."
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
        syncService.refreshGroups(currentProfile() ?: error("Sign in again"))
    }
}
