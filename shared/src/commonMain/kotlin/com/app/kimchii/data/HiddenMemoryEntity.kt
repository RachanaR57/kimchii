/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A memory the signed-in user has reported. It stays in the group for everyone else but is
 * left out of this user's lists.
 *
 * Kept in a table of its own, not as a column on the memory: syncing replaces a memory's row
 * with the server's copy, which would wipe a column that only this phone knows about.
 */
@Entity(tableName = "hidden_memories")
data class HiddenMemoryEntity(@PrimaryKey val entryId: String)
