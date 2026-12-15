package org.app.project.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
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

class EntryListViewModel(
    private val repository: EntryRepository,
    groups: GroupRepository,
    private val sync: SyncCoordinator,
    private val places: PlaceCatalog = PlaceCatalog()
) : ViewModel() {

    /** Idle, syncing, or failed with a reason. Home shows a banner when it fails. */
    val syncStatus: StateFlow<SyncStatus> = sync.status

    fun retrySync() = sync.requestSync()

    /** Every country the add form can pick from. */
    suspend fun countries(): List<Country> = places.countries()

    /** What the city field can suggest for a country: cities logged there before, plus the bundled list. */
    suspend fun cityChoices(country: Country): CityChoices = CityChoices(
        history = repository.citiesLoggedIn(country.name),
        catalog = places.cities(country.code)
    )

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // Memories are listed and searched within the group that is open.
    private val activeGroupId: Flow<String> =
        groups.groups.map { all -> all.find { it.isActive }?.id ?: NO_GROUP }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val entries: StateFlow<List<Entry>> =
        combine(_query, activeGroupId) { q, groupId -> q to groupId }
            .flatMapLatest { (q, groupId) ->
                if (q.isBlank()) repository.observeGroup(groupId)
                else repository.search(groupId, q)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun addEntry(entry: Entry) {
        viewModelScope.launch {
            repository.add(entry)
            sync.requestSync()
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            repository.softDelete(id)
            sync.requestSync()
        }
    }

    suspend fun getEntry(id: String): Entry? = repository.getById(id)

    fun updateEntry(entry: Entry) {
        viewModelScope.launch {
            repository.update(entry)
            sync.requestSync()
        }
    }
}