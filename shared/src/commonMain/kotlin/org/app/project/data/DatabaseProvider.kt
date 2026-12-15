package org.app.project.data

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob

// v2 only adds the sync_state table, so existing entries are kept on upgrade.
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `sync_state` " +
                "(`id` INTEGER NOT NULL, `lastSyncedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

fun createDatabase(builderFactory: DatabaseBuilderFactory): AppDatabase {
    return builderFactory.create()
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_1_2)
        .setQueryCoroutineContext(Dispatchers.IO)
        .fallbackToDestructiveMigration(true)
        .build()
}

class AppGraph(
    val repository: EntryRepository,
    val authService: AuthService,
    val sync: SyncCoordinator
)

/** Builds everything once, off a single database. Both platforms call this at startup. */
fun createAppGraph(builderFactory: DatabaseBuilderFactory): AppGraph {
    val database = createDatabase(builderFactory)
    val dao = database.entryDao()
    val authService = AuthService()
    val syncService = SyncService(dao, SpaceService())
    // Not tied to any screen: a sync started on Home must finish even if Home closes.
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    return AppGraph(
        repository = EntryRepositoryImpl(dao),
        authService = authService,
        sync = SyncCoordinator(scope = appScope, authState = authService.authState) {
            // Nothing to sync with until someone is signed in.
            if (authService.currentUserId() != null) {
                val displayName = authService.currentEmail()?.substringBefore('@') ?: "Me"
                syncService.sync(displayName)
            }
        }
    )
}
