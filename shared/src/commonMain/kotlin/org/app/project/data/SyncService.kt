package org.app.project.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.Uuid

/** The group made for someone who only wants to log for themselves. */
const val JUST_ME = "Just me"

/** Brings this phone and the cloud in line: first which groups there are, then each group's memories. */
class SyncService(
    private val entries: EntryDao,
    private val groups: GroupDao,
    private val cloud: Cloud,
    private val currentUserId: () -> String?
) {
    private val _groupsInCloud = MutableStateFlow<Int?>(null)

    /** How many groups the user has, or null until the cloud has been asked. Tells "none" from "don't know yet". */
    val groupsInCloud: StateFlow<Int?> = _groupsInCloud.asStateFlow()

    suspend fun sync(profile: Profile) {
        refreshGroups(profile)
        groups.all().forEach { syncEntries(it) }
    }

    /** Forget what was learned about the last user. */
    fun reset() {
        _groupsInCloud.value = null
    }

    suspend fun refreshGroups(profile: Profile) {
        val me = currentUserId() ?: return
        var rows = cloud.groups()
        if (rows.isEmpty() && entries.countUngrouped() > 0) {
            // Memories saved before groups existed need somewhere to live.
            cloud.createGroup(Uuid.random().toString(), JUST_ME, profile.displayName)
            rows = cloud.groups()
        }
        val members = cloud.members()
        val known = groups.all().associateBy { it.id }

        val fresh = rows.mapNotNull { row ->
            val mine = members.find { it.groupId == row.id && it.userId == me } ?: return@mapNotNull null
            GroupEntity(
                id = row.id,
                name = row.name,
                role = mine.role,
                // Early groups stored the start of the email address; prefer the nickname over that.
                myName = mine.displayName?.takeIf { it != profile.emailName } ?: profile.displayName,
                isActive = known[row.id]?.isActive ?: false,
                pulledUpTo = known[row.id]?.pulledUpTo ?: 0
            )
        }
        val activeId = (fresh.find { it.isActive } ?: fresh.minByOrNull { it.name.lowercase() })?.id
        groups.replaceAll(
            groups = fresh.map { it.copy(isActive = it.id == activeId) },
            members = members.map { GroupMemberEntity(it.groupId, it.userId, it.displayName ?: "Someone", it.role) }
        )
        if (activeId != null) entries.moveUngroupedTo(activeId)
        _groupsInCloud.value = fresh.size
    }

    private suspend fun syncEntries(group: GroupEntity) {
        // Look back a little further than needed: an upload can still be finishing on the server
        // while a later one is already visible. Reading a memory twice does no harm.
        val since = (group.pulledUpTo - OVERLAP_MILLIS).coerceAtLeast(0)
        val cloudRows = cloud.entriesSince(group.id, since)

        // PULL: cloud versions that are newer than ours come down
        for (row in cloudRows) {
            val local = entries.getById(row.id)
            when {
                local == null || row.updatedAt > local.updatedAt -> entries.upsert(row.toEntity())
                row.updatedAt == local.updatedAt -> entries.markPushed(row.id, row.updatedAt)
            }
        }

        // PUSH: whatever still exists only on this phone goes up
        val unpushed = entries.getUnpushed(group.id)
        if (unpushed.isNotEmpty()) {
            cloud.push(unpushed.map { it.toRow() })
            unpushed.forEach { entries.markPushed(it.id, it.updatedAt) }
        }

        // Last, so that a failure above means the next sync reads the same memories again.
        cloudRows.maxOfOrNull { it.syncedAt }?.let { newest ->
            if (newest > group.pulledUpTo) groups.setPulledUpTo(group.id, newest)
        }
    }

    private companion object {
        const val OVERLAP_MILLIS = 5 * 60 * 1000L
    }
}

private fun EntryEntity.toRow() = EntryRow(
    id = id, spaceId = groupId, type = type, city = city, country = country,
    date = date, status = status, rating = rating, notes = notes, title = title,
    restaurantName = restaurantName, dishes = dishes, createdBy = createdBy,
    createdAt = createdAt, updatedAt = updatedAt, isDeleted = isDeleted
)

private fun EntryRow.toEntity() = EntryEntity(
    id = id, type = type, city = city, country = country, date = date,
    status = status, rating = rating, notes = notes, title = title,
    restaurantName = restaurantName, dishes = dishes, createdBy = createdBy,
    createdAt = createdAt, updatedAt = updatedAt, isDeleted = isDeleted,
    groupId = spaceId, needsPush = false
)
