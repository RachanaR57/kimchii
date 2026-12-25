/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.app.project.data.CityChoices
import org.app.project.data.Country
import org.app.project.data.EntryRepository
import org.app.project.data.GroupRepository
import org.app.project.data.NO_GROUP
import org.app.project.data.PlaceCatalog
import org.app.project.data.SyncCoordinator
import org.app.project.data.SyncStatus
import org.app.project.model.Entry

/** The memories of the open group: listing, searching, adding, editing and deleting them. */
class EntryListViewModel(
    private val repository: EntryRepository,
    groups: GroupRepository,
    private val sync: SyncCoordinator,
    private val places: PlaceCatalog = PlaceCatalog()
) : ViewModel() {

    /** Idle, syncing, or failed with a reason. Home shows a banner when it fails. */
    val syncStatus: StateFlow<SyncStatus> = sync.status

    /** Every country the add form can pick from. Read once, when the form first asks. */
    val countries: Flow<List<Country>> = flow { emit(places.countries()) }

    private val _query = MutableStateFlow("")

    /** What is typed in the search box on Home. */
    val query: StateFlow<String> = _query.asStateFlow()

    // Memories are listed and searched within the group that is open.
    private val activeGroupId: Flow<String> =
        groups.groups.map { all -> all.find { it.isActive }?.id ?: NO_GROUP }.distinctUntilChanged()

    /** The open group's memories, narrowed to the search text when there is some. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val entries: StateFlow<List<Entry>> =
        combine(_query, activeGroupId) { query, groupId -> query to groupId }
            .flatMapLatest { (query, groupId) ->
                if (query.isBlank()) repository.observeGroup(groupId) else repository.search(groupId, query)
            }
            .stateIn(viewModelScope, WhileScreenIsShown, emptyList())

    fun retrySync() = sync.requestSync()

    /** What the city field can suggest for a country: cities logged there before, plus the bundled list. */
    fun cityChoices(country: Country): Flow<CityChoices> = flow {
        emit(
            CityChoices(
                history = repository.citiesLoggedIn(country.name),
                catalog = places.cities(country.code)
            )
        )
    }

    /** One memory, or null if it has been deleted. */
    fun entry(id: String): Flow<Entry?> = flow { emit(repository.getById(id)) }

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun addEntry(entry: Entry) = saveThenSync { repository.add(entry) }

    fun updateEntry(entry: Entry) = saveThenSync { repository.update(entry) }

    fun deleteEntry(id: String) = saveThenSync { repository.softDelete(id) }

    /** Saves on this phone first, so the change shows at once, then asks for it to be uploaded. */
    private fun saveThenSync(save: suspend () -> Unit) {
        viewModelScope.launch {
            save()
            sync.requestSync()
        }
    }
}
