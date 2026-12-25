/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A memory as the server stores it. The server's column names differ, hence the [SerialName]s. */
@Serializable
data class EntryRow(
    val id: String,
    @SerialName("space_id") val spaceId: String,
    val type: String,
    val city: String,
    val country: String,
    val date: String,
    val status: String,
    val rating: Int? = null,
    val notes: String? = null,
    val title: String? = null,
    @SerialName("restaurant_name") val restaurantName: String? = null,
    val dishes: String? = null,
    @SerialName("created_by") val createdBy: String,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
    /** Set by the server whenever it stores the row; whatever a phone sends here is ignored. */
    @SerialName("synced_at") val syncedAt: Long = 0
)
