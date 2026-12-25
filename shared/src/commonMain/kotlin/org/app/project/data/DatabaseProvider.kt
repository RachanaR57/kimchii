/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.data

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.group_just_me
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import org.jetbrains.compose.resources.getString

// v2 only adds the sync_state table, so existing entries are kept on upgrade.
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `sync_state` " +
                "(`id` INTEGER NOT NULL, `lastSyncedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

// v3 adds groups. Existing memories are kept; the first sync moves them into the user's group.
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

/**
 * Opens the database on this phone.
 *
 * @param queryDispatcher the threads that database work runs on; passed in so tests can choose
 */
fun createDatabase(
    builderFactory: DatabaseBuilderFactory,
    queryDispatcher: CoroutineDispatcher = Dispatchers.IO
): AppDatabase =
    builderFactory.create()
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
        .setQueryCoroutineContext(queryDispatcher)
        // Only reached when no migration above fits, which a normal upgrade never does.
        .fallbackToDestructiveMigration(true)
        .build()

/** The app's long-lived objects, built once and handed to the view models. */
class AppGraph(
    val repository: EntryRepository,
    val groups: GroupRepository,
    val authService: AuthService,
    val sync: SyncCoordinator,
    val logout: LogoutService
)

/**
 * Builds everything once, off a single database. Both platforms call this at startup.
 *
 * @param appScope lives as long as the app and is not tied to any screen, so a sync started on
 *   Home finishes even if Home closes
 */
fun createAppGraph(
    builderFactory: DatabaseBuilderFactory,
    appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
): AppGraph {
    val database = createDatabase(builderFactory)
    val dao = database.entryDao()
    val authService = AuthService()
    val cloud = SupabaseCloud()
    val syncService = SyncService(
        entries = dao,
        groups = database.groupDao(),
        cloud = cloud,
        currentUserId = authService::currentUserId,
        defaultGroupName = { getString(Res.string.group_just_me) }
    )

    val sync = SyncCoordinator(scope = appScope, authState = authService.authState) {
        // Nothing to sync with until someone is signed in.
        authService.currentProfile()?.let { syncService.sync(it) }
    }

    return AppGraph(
        repository = EntryRepositoryImpl(dao),
        groups = GroupRepository(
            database.groupDao(), dao, cloud, syncService, sync,
            currentUserId = authService::currentUserId,
            currentProfile = authService::currentProfile
        ),
        authService = authService,
        sync = sync,
        logout = LogoutService(
            sync = sync,
            countUnsynced = { dao.countUnsynced() },
            clearPhone = { dao.clearEverything(); syncService.reset() },
            signOut = { authService.signOut() }
        )
    )
}
