/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Every question the app asks the group tables. Room writes the code behind each one. */
@Dao
interface GroupDao {

    /** The user's groups with how many people and memories each has, in name order. */
    @Query(
        """
        SELECT g.id, g.name, g.role, g.myName, g.isActive,
          (SELECT COUNT(*) FROM group_members m WHERE m.groupId = g.id) AS memberCount,
          (SELECT COUNT(*) FROM entries e WHERE e.groupId = g.id AND e.isDeleted = 0
             AND e.id NOT IN (SELECT entryId FROM hidden_memories)) AS entryCount
        FROM my_groups g
        ORDER BY g.name COLLATE NOCASE
        """
    )
    fun observeGroups(): Flow<List<GroupSummary>>

    /** A group's members: the owner first, then by name. */
    @Query("SELECT * FROM group_members WHERE groupId = :groupId ORDER BY role = 'owner' DESC, name COLLATE NOCASE")
    fun observeMembers(groupId: String): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM my_groups")
    suspend fun all(): List<GroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(groups: List<GroupEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<GroupMemberEntity>)

    /** Marks one group as the open one and every other as not. */
    @Query("UPDATE my_groups SET isActive = (id = :id)")
    suspend fun setActive(id: String)

    /** Remembers how far this phone has read a group's memories. */
    @Query("UPDATE my_groups SET pulledUpTo = :pulledUpTo WHERE id = :id")
    suspend fun setPulledUpTo(id: String, pulledUpTo: Long)

    @Query("DELETE FROM my_groups")
    suspend fun deleteGroups()

    @Query("DELETE FROM group_members")
    suspend fun deleteMembers()

    /** Makes this phone's groups match the cloud in one step, so the UI never sees a half-updated list. */
    @Transaction
    suspend fun replaceAll(groups: List<GroupEntity>, members: List<GroupMemberEntity>) {
        deleteGroups()
        deleteMembers()
        insertGroups(groups)
        insertMembers(members)
    }
}
