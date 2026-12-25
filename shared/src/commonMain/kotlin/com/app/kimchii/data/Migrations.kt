/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/*
 * How the database on someone's phone is brought up to date when a new version of the app
 * changes its tables. Each step below turns one version into the next, keeping the data.
 *
 * To change the database in a later release:
 *  1. Change the entity classes, and raise DATABASE_VERSION in AppDatabase.kt by one.
 *  2. Build once. Room saves the new layout in shared/schemas/ (commit that file).
 *  3. Write a MIGRATION_x_y here that makes the same change with SQL, and add it to MIGRATIONS.
 *  4. Add a case to DatabaseUpgradeTest that starts from the version before.
 *
 * Without step 3 the app refuses to open the database after the update, so that nobody's
 * memories are thrown away silently. MigrationsTest fails if it is forgotten.
 */

// Version 2 only added the sync_state table.
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `sync_state` " +
                "(`id` INTEGER NOT NULL, `lastSyncedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

// Version 3 added groups. Existing memories are kept; the first sync moves them into the user's group.
private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `entries` ADD COLUMN `groupId` TEXT NOT NULL DEFAULT ''")
        connection.execSQL("ALTER TABLE `entries` ADD COLUMN `needsPush` INTEGER NOT NULL DEFAULT 1")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `my_groups` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`role` TEXT NOT NULL, `myName` TEXT NOT NULL, `isActive` INTEGER NOT NULL, " +
                "`pulledUpTo` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `group_members` (`groupId` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, `role` TEXT NOT NULL, PRIMARY KEY(`groupId`, `userId`))"
        )
        // One marker for everything no longer fits: each group now keeps its own.
        connection.execSQL("DROP TABLE IF EXISTS `sync_state`")
    }
}

// Version 4 records which account added each memory, so that only its author can change it.
private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `entries` ADD COLUMN `createdByUser` TEXT")
        // The memories already on this phone don't have that yet. Starting each group's
        // download marker again makes the next sync re-read them all and fill it in.
        connection.execSQL("UPDATE `my_groups` SET `pulledUpTo` = 0")
    }
}

// Version 5 adds the list of memories the user has reported, which are hidden from them.
private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `hidden_memories` (`entryId` TEXT NOT NULL, PRIMARY KEY(`entryId`))"
        )
    }
}

/** Every upgrade step, oldest first. Together they must lead from version 1 to [DATABASE_VERSION]. */
internal val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
