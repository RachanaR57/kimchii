package org.app.project.model

/** A set of people who share one list of memories. */
data class Group(
    val id: String,
    val name: String,
    val isOwner: Boolean,
    /** What the signed-in user is called in this group. */
    val myName: String,
    val isActive: Boolean,
    val memberCount: Int,
    val entryCount: Int
)

data class GroupMember(
    val userId: String,
    val name: String,
    val isOwner: Boolean,
    val isMe: Boolean
)

data class Invite(val code: String, val expiresAt: Long)
