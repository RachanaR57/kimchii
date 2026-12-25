/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.model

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

/** One person in a group. */
data class GroupMember(
    val userId: String,
    val name: String,
    val isOwner: Boolean,
    val isMe: Boolean
)

/** A code that lets someone join a group, and the moment (in milliseconds) it stops working. */
data class Invite(val code: String, val expiresAt: Long)
