package org.app.project.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A group the signed-in user belongs to, as stored on this phone. */
@Entity(tableName = "my_groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: String,
    val myName: String,
    /** The group shown on Home. Only this phone knows about it. */
    val isActive: Boolean,
    /** How far this phone has read the group's memories. Each group has its own, so a newly joined one starts at 0. */
    val pulledUpTo: Long
)

@Entity(tableName = "group_members", primaryKeys = ["groupId", "userId"])
data class GroupMemberEntity(
    val groupId: String,
    val userId: String,
    val name: String,
    val role: String
)

/** A group with its counts, read with one query. */
data class GroupSummary(
    val id: String,
    val name: String,
    val role: String,
    val myName: String,
    val isActive: Boolean,
    val memberCount: Int,
    val entryCount: Int
)

const val ROLE_OWNER = "owner"
const val ROLE_MEMBER = "member"
