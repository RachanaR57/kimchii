/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import com.app.kimchii.model.Entry
import kotlinx.coroutines.flow.Flow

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

    /**
     * Removes someone else's memory for the whole group. Only the group's owner can, and it
     * needs a connection: the server makes the change, because a phone may only upload
     * changes to its user's own memories.
     */
    suspend fun removeForEveryone(id: String)

    /**
     * Reports someone else's memory and hides it from the signed-in user. The rest of the
     * group still sees it and is not told. Needs a connection.
     */
    suspend fun report(id: String)
}
