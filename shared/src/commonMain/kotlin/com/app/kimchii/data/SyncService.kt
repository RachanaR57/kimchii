/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.Uuid

/**
 * Brings this phone and the cloud in line: first which groups there are, then each group's memories.
 *
 * @param currentUserId the signed-in user's id, or null when nobody is signed in
 * @param defaultGroupName the name for the group made automatically for someone's older memories;
 *   passed in because it comes from the strings file, which this class cannot read by itself
 */
class SyncService(
    private val entries: EntryDao,
    private val groups: GroupDao,
    private val cloud: Cloud,
    private val currentUserId: () -> String?,
    private val defaultGroupName: suspend () -> String
) {
    private val _groupsInCloud = MutableStateFlow<Int?>(null)

    /** How many groups the user has, or null until the cloud has been asked. Tells "none" from "don't know yet". */
    val groupsInCloud: StateFlow<Int?> = _groupsInCloud.asStateFlow()

    /** One full sync for [profile]. Throws if the server can't be reached. */
    suspend fun sync(profile: Profile) {
        refreshGroups(profile)
        groups.all().forEach { group -> syncEntries(group) }
        // What the user has reported is kept on the server, so it stays hidden after signing
        // in again or on another phone. Last, so that memories sync even if this fails.
        entries.replaceHidden(cloud.reportedMemories())
    }

    /** Forget what was learned about the last user. */
    fun reset() {
        _groupsInCloud.value = null
    }

    /** Makes this phone's list of groups and members match the server's. */
    suspend fun refreshGroups(profile: Profile) {
        val me = currentUserId() ?: return
        var rows = cloud.groups()
        if (rows.isEmpty() && entries.countUngrouped() > 0) {
            // Memories saved before groups existed need somewhere to live.
            cloud.createGroup(Uuid.random().toString(), defaultGroupName(), profile.displayName)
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
            // A missing name is stored as empty text; the screen decides what to show for it.
            members = members.map { GroupMemberEntity(it.groupId, it.userId, it.displayName.orEmpty(), it.role) }
        )
        if (activeId != null) entries.moveUngroupedTo(activeId)
        _groupsInCloud.value = fresh.size
    }

    /** Pull-then-push for one group. The newest change wins when both sides edited a memory. */
    private suspend fun syncEntries(group: GroupEntity) {
        // Look back a little further than needed: an upload can still be finishing on the server
        // while a later one is already visible. Reading a memory twice does no harm.
        val since = (group.pulledUpTo - OVERLAP_MILLIS).coerceAtLeast(0)
        val cloudRows = cloud.entriesSince(group.id, since)
        val me = currentUserId()

        // PULL: cloud versions that are newer than ours come down
        for (row in cloudRows) {
            val local = entries.getById(row.id)
            when {
                local == null || row.updatedAt > local.updatedAt -> entries.upsert(row.toEntity())
                // Only a memory's author may change it. A change made on this phone to someone
                // else's memory would be refused by the server, so the server's copy replaces it.
                local.needsPush && row.createdByUser != me -> entries.upsert(row.toEntity())
                else -> {
                    if (row.updatedAt == local.updatedAt) entries.markPushed(row.id, row.updatedAt)
                    // A copy saved before authors were recorded learns who its author is.
                    row.createdByUser?.let { author -> entries.fillAuthor(row.id, author) }
                }
            }
        }

        // PUSH: whatever still exists only on this phone goes up. Someone else's memory is
        // left out: the server would refuse it, and one refusal fails the whole upload.
        val unpushed = entries.getUnpushed(group.id)
            .filter { it.createdByUser == null || it.createdByUser == me }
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
        /** Five minutes: how far back each pull re-reads, to catch uploads that were still landing. */
        const val OVERLAP_MILLIS = 5 * 60 * 1000L
    }
}

/** This phone's copy of a memory, in the shape the server stores. The author's account is not sent. */
private fun EntryEntity.toRow() = EntryRow(
    id = id, spaceId = groupId, type = type, city = city, country = country,
    date = date, status = status, rating = rating, notes = notes, title = title,
    restaurantName = restaurantName, dishes = dishes, createdBy = createdBy,
    createdAt = createdAt, updatedAt = updatedAt, isDeleted = isDeleted
)

/** The server's copy of a memory, in the shape this phone stores. It needs no upload: it came from there. */
private fun EntryRow.toEntity() = EntryEntity(
    id = id, type = type, city = city, country = country, date = date,
    status = status, rating = rating, notes = notes, title = title,
    restaurantName = restaurantName, dishes = dishes, createdBy = createdBy,
    createdAt = createdAt, updatedAt = updatedAt, isDeleted = isDeleted,
    groupId = spaceId, needsPush = false, createdByUser = createdByUser
)
