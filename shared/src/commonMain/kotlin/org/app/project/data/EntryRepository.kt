/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.data

import kotlinx.coroutines.flow.Flow
import org.app.project.model.Entry

/**
 * The UI's one door to memories. Everything is read from and written to this phone;
 * syncing with the cloud happens separately, in the background.
 */
interface EntryRepository {
    /** A group's memories, newest date first, updating as they change. */
    fun observeGroup(groupId: String): Flow<List<Entry>>

    /** A group's memories that mention [query]. */
    fun search(groupId: String, query: String): Flow<List<Entry>>

    suspend fun getById(id: String): Entry?

    /** Cities already logged in [country], most recently used first. */
    suspend fun citiesLoggedIn(country: String): List<String>

    suspend fun add(entry: Entry)

    suspend fun update(entry: Entry)

    /** Hides a memory. The deletion reaches the rest of the group at the next sync. */
    suspend fun softDelete(id: String)
}
