/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

/**
 * Goes up by one whenever a table changes. Every step up needs a migration in Migrations.kt,
 * which explains how.
 */
const val DATABASE_VERSION = 5

/** The database on this phone: memories, the user's groups, who is in them, and what the user has reported. */
@Database(
    entities = [EntryEntity::class, GroupEntity::class, GroupMemberEntity::class, HiddenMemoryEntity::class],
    version = DATABASE_VERSION
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao
    abstract fun groupDao(): GroupDao
}

/** Room writes the real version of this for each platform when the app is built. */
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
