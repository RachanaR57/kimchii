/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.group_just_me
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import org.jetbrains.compose.resources.getString

/**
 * Opens the database on this phone.
 *
 * @param queryDispatcher the threads that database work runs on; passed in so tests can choose
 */
fun createDatabase(
    builderFactory: DatabaseBuilderFactory,
    queryDispatcher: CoroutineDispatcher = Dispatchers.IO
): AppDatabase = openDatabase(builderFactory.create(), queryDispatcher)

/**
 * Finishes a database [builder] the way the app needs it. Separate from [createDatabase] so
 * that a test can point it at a database file of its own.
 *
 * A database left by an older version of the app is upgraded with [MIGRATIONS], keeping what
 * is in it. If a step is missing, opening fails loudly instead of deleting the user's memories.
 */
internal fun openDatabase(
    builder: RoomDatabase.Builder<AppDatabase>,
    queryDispatcher: CoroutineDispatcher
): AppDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .addMigrations(*MIGRATIONS)
        .setQueryCoroutineContext(queryDispatcher)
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
        repository = EntryRepositoryImpl(dao, cloud),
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
            signOut = { authService.signOut() },
            deleteOnServer = { cloud.deleteAccount() }
        )
    )
}
