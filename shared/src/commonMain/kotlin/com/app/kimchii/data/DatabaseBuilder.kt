/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import androidx.room.RoomDatabase

/** Knows where the database file lives. Android and iOS keep files in different places. */
expect class DatabaseBuilderFactory {
    fun create(): RoomDatabase.Builder<AppDatabase>
}
