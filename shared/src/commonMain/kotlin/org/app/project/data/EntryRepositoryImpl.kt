/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.app.project.model.Entry
import org.app.project.model.EntryStatus
import org.app.project.model.EntryType
import org.app.project.model.nowMillis

/** [EntryRepository] backed by the database on this phone. */
class EntryRepositoryImpl(
    private val dao: EntryDao
) : EntryRepository {

    override fun observeGroup(groupId: String): Flow<List<Entry>> =
        dao.observeGroup(groupId).map { list -> list.map { it.toDomain() } }

    override fun search(groupId: String, query: String): Flow<List<Entry>> =
        dao.search(groupId, query).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): Entry? =
        dao.getById(id)?.toDomain()

    override suspend fun citiesLoggedIn(country: String): List<String> =
        dao.citiesLoggedIn(country)

    override suspend fun add(entry: Entry) =
        dao.insert(entry.toEntity())

    override suspend fun update(entry: Entry) =
        dao.update(entry.toEntity())

    override suspend fun softDelete(id: String) =
        dao.softDelete(id = id, updatedAt = nowMillis())
}

/** The stored shape of a memory, turned into the one the screens use. */
private fun EntryEntity.toDomain(): Entry = Entry(
    id = id,
    groupId = groupId,
    type = EntryType.valueOf(type),
    city = city,
    date = date,
    country = country,
    status = EntryStatus.valueOf(status),
    rating = rating,
    notes = notes,
    title = title,
    restaurantName = restaurantName,
    dishes = dishes,
    createdBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

/** Whatever the UI saves is new to the cloud, so it is marked for upload. */
private fun Entry.toEntity(): EntryEntity = EntryEntity(
    id = id,
    type = type.name,
    city = city,
    date = date,
    country = country,
    status = status.name,
    rating = rating,
    notes = notes,
    title = title,
    restaurantName = restaurantName,
    dishes = dishes,
    createdBy = createdBy,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    groupId = groupId,
    needsPush = true
)
