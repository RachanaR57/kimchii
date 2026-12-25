/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.kimchii.data.CityChoices
import com.app.kimchii.data.Country
import com.app.kimchii.data.EntryRepository
import com.app.kimchii.data.GroupRepository
import com.app.kimchii.data.NO_GROUP
import com.app.kimchii.data.PlaceCatalog
import com.app.kimchii.data.SyncCoordinator
import com.app.kimchii.data.SyncStatus
import com.app.kimchii.data.toUserMessage
import com.app.kimchii.model.Entry
import com.app.kimchii.model.UiText
import kotlinx.coroutines.CancellationException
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

    /** The app is on screen again after being in the background. */
    fun onReturnToApp() = sync.requestSyncUnlessRunning()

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

    private val _busy = MutableStateFlow(false)

    /** True while the server is being asked to remove or report a memory. */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<UiText?>(null)

    /** Why the last remove or report did not work, if it didn't. */
    val error: StateFlow<UiText?> = _error.asStateFlow()

    fun clearError() {
        _error.value = null
    }

    /** A group's owner takes someone else's memory out of the group. [onDone] runs if it worked. */
    fun removeForEveryone(id: String, onDone: () -> Unit) = askServer(onDone) { repository.removeForEveryone(id) }

    /** Reports someone else's memory, which also hides it from this user. [onDone] runs if it worked. */
    fun report(id: String, onDone: () -> Unit) = askServer(onDone) { repository.report(id) }

    /** Unlike saving, these need the server's answer before anything changes on this phone. One at a time. */
    private fun askServer(onDone: () -> Unit, action: suspend () -> Unit) {
        if (_busy.value) return
        _error.value = null
        _busy.value = true
        viewModelScope.launch {
            try {
                action()
                sync.requestSync()
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.toUserMessage()
            } finally {
                _busy.value = false
            }
        }
    }

    /** Saves on this phone first, so the change shows at once, then asks for it to be uploaded. */
    private fun saveThenSync(save: suspend () -> Unit) {
        viewModelScope.launch {
            save()
            sync.requestSync()
        }
    }
}
