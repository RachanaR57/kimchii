/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.model

import kotlin.uuid.Uuid

/**
 * One memory: a place, a date, and what it was like.
 *
 * @property date the day it happened, as YYYY-MM-DD
 * @property createdBy the name its author goes by in the group
 * @property createdByUser the account that added it, or null for memories saved before accounts
 *   were recorded and for ones whose author has deleted their account
 * @property updatedAt when it last changed, in milliseconds; the newest change wins when syncing
 * @property isDeleted deleted memories are kept, hidden, so the deletion can reach other phones
 */
data class Entry(
    val id: String = Uuid.random().toString(),
    val groupId: String,

    val type: EntryType,
    val city: String,
    val date: String,
    val country: String,

    val status: EntryStatus = EntryStatus.BEEN,
    val rating: Int? = null,
    val notes: String? = null,
    val title: String? = null,
    val restaurantName: String? = null,
    val dishes: String? = null,

    val createdBy: String,
    val createdByUser: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false
) {
    /** The line a memory is known by: the restaurant, else its title, else the city. */
    val headline: String get() = restaurantName ?: title ?: city
}

/**
 * Whether the person signed in as [userId] added this memory. Only they may change or delete
 * it; the server applies the same rule.
 *
 * It goes by the account, never the name: two people in a group can share a name. A memory
 * with no account recorded belongs to nobody, so nobody can change it.
 */
fun Entry.isBy(userId: String?): Boolean = createdByUser != null && createdByUser == userId
