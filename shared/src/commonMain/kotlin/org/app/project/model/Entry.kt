/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.model

import kotlin.uuid.Uuid

/**
 * One memory: a place, a date, and what it was like.
 *
 * @property date the day it happened, as YYYY-MM-DD
 * @property createdBy the name its author goes by in the group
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
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false
) {
    /** The line a memory is known by: the restaurant, else its title, else the city. */
    val headline: String get() = restaurantName ?: title ?: city
}
