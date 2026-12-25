/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** [EntryEntity.groupId] of a memory that has not been put in a group yet (saved before groups existed). */
const val NO_GROUP = ""

/** A memory as stored on this phone. Dates and types are plain text so they sync unchanged. */
@Entity(tableName = "entries")
data class EntryEntity(
    @PrimaryKey
    val id: String,

    val type: String,
    val city: String,
    val date: String,
    val country: String,

    val status: String,
    val rating: Int?,
    val notes: String?,
    val title: String?,
    val restaurantName: String?,
    val dishes: String?,

    val createdBy: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,

    @ColumnInfo(defaultValue = "''")
    val groupId: String,

    /** True while this version of the memory exists only on this phone. */
    @ColumnInfo(defaultValue = "1")
    val needsPush: Boolean,

    /** The account that added the memory, when known. Decides who may change it. */
    val createdByUser: String? = null
)
