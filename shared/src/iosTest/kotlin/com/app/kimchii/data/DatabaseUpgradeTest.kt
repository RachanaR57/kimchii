/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Makes a database file the way an older version of the app left it, with a memory in it,
 * then opens it with today's code. Room checks the upgraded tables against the entity classes
 * as it opens, so a wrong or missing upgrade step fails here.
 *
 * Runs on the iOS simulator for the same reason as GroupSyncTest: it needs the real SQLite.
 */
class DatabaseUpgradeTest {

    private companion object {
        // The tables exactly as each old version made them, copied from shared/schemas/.
        const val ENTRIES_V1 =
            "CREATE TABLE `entries` (`id` TEXT NOT NULL, `type` TEXT NOT NULL, `city` TEXT NOT NULL, " +
                "`date` TEXT NOT NULL, `country` TEXT NOT NULL, `status` TEXT NOT NULL, `rating` INTEGER, " +
                "`notes` TEXT, `title` TEXT, `restaurantName` TEXT, `dishes` TEXT, `createdBy` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        const val SYNC_STATE_V2 =
            "CREATE TABLE `sync_state` (`id` INTEGER NOT NULL, `lastSyncedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"

        const val ENTRIES_V3 =
            "CREATE TABLE `entries` (`id` TEXT NOT NULL, `type` TEXT NOT NULL, `city` TEXT NOT NULL, " +
                "`date` TEXT NOT NULL, `country` TEXT NOT NULL, `status` TEXT NOT NULL, `rating` INTEGER, " +
                "`notes` TEXT, `title` TEXT, `restaurantName` TEXT, `dishes` TEXT, `createdBy` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL, " +
                "`groupId` TEXT NOT NULL DEFAULT '', `needsPush` INTEGER NOT NULL DEFAULT 1, PRIMARY KEY(`id`))"
        const val MY_GROUPS_V3 =
            "CREATE TABLE `my_groups` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `role` TEXT NOT NULL, " +
                "`myName` TEXT NOT NULL, `isActive` INTEGER NOT NULL, `pulledUpTo` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        const val GROUP_MEMBERS_V3 =
            "CREATE TABLE `group_members` (`groupId` TEXT NOT NULL, `userId` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`role` TEXT NOT NULL, PRIMARY KEY(`groupId`, `userId`))"

        const val OLD_MEMORY =
            "INSERT INTO `entries` VALUES ('m1', 'FOOD', 'Seoul', '2026-01-05', 'South Korea', 'VISITED', " +
                "5, 'So good', NULL, 'Gwangjang Market', 'Bindaetteok', 'Rachana', 100, 200, 0)"

        // Version 3: the same memory, already uploaded and in a group that has been synced.
        const val OLD_MEMORY_V3 =
            "INSERT INTO `entries` VALUES ('m1', 'FOOD', 'Seoul', '2026-01-05', 'South Korea', 'VISITED', " +
                "5, 'So good', NULL, 'Gwangjang Market', 'Bindaetteok', 'Rachana', 100, 200, 0, 'g1', 0)"
        const val OLD_GROUP_V3 = "INSERT INTO `my_groups` VALUES ('g1', 'Friday Beats', 'owner', 'Rachana', 1, 5000)"
    }

    private val file = NSTemporaryDirectory() + "upgrade-" + NSUUID().UUIDString + ".db"

    @OptIn(ExperimentalForeignApi::class)
    @AfterTest
    fun deleteTheFile() {
        listOf(file, "$file-wal", "$file-shm").forEach {
            NSFileManager.defaultManager.removeItemAtPath(it, error = null)
        }
    }

    /** Writes a database file that says it is [version], holding [tables] and what [rows] put in them. */
    private fun leaveOldDatabase(version: Int, vararg tables: String, rows: List<String> = listOf(OLD_MEMORY)) {
        val connection = BundledSQLiteDriver().open(file)
        try {
            tables.forEach { connection.execSQL(it) }
            rows.forEach { connection.execSQL(it) }
            connection.execSQL("PRAGMA user_version = $version")
        } finally {
            connection.close()
        }
    }

    private fun openWithTodaysCode(): AppDatabase =
        openDatabase(Room.databaseBuilder<AppDatabase>(name = file), Dispatchers.Default)

    /** The memory must still be there, and marked as not yet in a group and not yet uploaded. */
    private fun assertTheMemorySurvived(database: AppDatabase) = runBlocking {
        val memory = assertNotNull(database.entryDao().getById("m1"))
        assertEquals("Seoul", memory.city)
        assertEquals("Gwangjang Market", memory.restaurantName)
        assertEquals(5, memory.rating)
        assertEquals(NO_GROUP, memory.groupId)
        assertTrue(memory.needsPush)

        assertEquals(1, database.entryDao().countUngrouped())
        // The tables added since then exist and can be read.
        assertTrue(database.groupDao().all().isEmpty())
    }

    @Test
    fun aDatabaseFromVersion1KeepsItsMemories() {
        leaveOldDatabase(version = 1, ENTRIES_V1)

        val database = openWithTodaysCode()
        try {
            assertTheMemorySurvived(database)
        } finally {
            database.close()
        }
    }

    @Test
    fun aDatabaseFromVersion2KeepsItsMemories() {
        leaveOldDatabase(version = 2, ENTRIES_V1, SYNC_STATE_V2)

        val database = openWithTodaysCode()
        try {
            assertTheMemorySurvived(database)
        } finally {
            database.close()
        }
    }

    /**
     * Version 4 starts recording who added each memory. An upgraded phone doesn't know that yet,
     * so its groups are set to be read from the server again in full.
     */
    @Test
    fun aDatabaseFromVersion3ReadsItsGroupsAgain() {
        leaveOldDatabase(
            version = 3, ENTRIES_V3, MY_GROUPS_V3, GROUP_MEMBERS_V3,
            rows = listOf(OLD_MEMORY_V3, OLD_GROUP_V3)
        )

        val database = openWithTodaysCode()
        try {
            runBlocking {
                val memory = assertNotNull(database.entryDao().getById("m1"))
                assertEquals("Seoul", memory.city)
                assertEquals("g1", memory.groupId)
                assertNull(memory.createdByUser)

                val group = database.groupDao().all().single()
                assertEquals("Friday Beats", group.name)
                assertEquals(0, group.pulledUpTo)
            }
        } finally {
            database.close()
        }
    }
}
