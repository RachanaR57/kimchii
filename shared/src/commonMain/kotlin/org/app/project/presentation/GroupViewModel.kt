package org.app.project.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.app.project.data.GroupRepository
import org.app.project.data.JUST_ME
import org.app.project.data.SyncCoordinator
import org.app.project.data.SyncStatus
import org.app.project.data.toUserMessage
import org.app.project.model.Group
import org.app.project.model.GroupMember
import org.app.project.model.Invite
import kotlin.uuid.Uuid

/** What to show right after signing in. */
sealed interface HomeState {
    /** The cloud hasn't said yet which groups there are. [problem] is set if asking failed. */
    data class Loading(val problem: String?) : HomeState
    data object NoGroups : HomeState
    data object Ready : HomeState
}

class GroupViewModel(
    private val repository: GroupRepository,
    private val sync: SyncCoordinator
) : ViewModel() {

    val groups: StateFlow<List<Group>> =
        repository.groups.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val home: StateFlow<HomeState> =
        combine(
            repository.groups, repository.hasUngrouped, repository.groupsInCloud, sync.status
        ) { groups, hasUngrouped, inCloud, status ->
            when {
                // Anything already on the phone is shown straight away, online or not.
                groups.isNotEmpty() || hasUngrouped -> HomeState.Ready
                inCloud == 0 -> HomeState.NoGroups
                else -> HomeState.Loading((status as? SyncStatus.Failed)?.reason)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeState.Loading(null))

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _codeRejected = MutableStateFlow(false)
    val codeRejected: StateFlow<Boolean> = _codeRejected

    /** The last invite fetched, with the id of the group it belongs to. */
    private val _invite = MutableStateFlow<Pair<String, Invite>?>(null)
    val invite: StateFlow<Pair<String, Invite>?> = _invite

    fun members(groupId: String): Flow<List<GroupMember>> = repository.members(groupId)

    fun retry() = sync.requestSync()

    fun setActive(groupId: String) {
        viewModelScope.launch { repository.setActive(groupId) }
    }

    fun create(id: String, name: String, myName: String, onDone: () -> Unit) = run {
        repository.create(id, name, myName)
        onDone()
    }

    fun startJustMe(myName: String) = run {
        repository.create(Uuid.random().toString(), JUST_ME, myName)
    }

    fun join(code: String, myName: String, onDone: () -> Unit) = run {
        if (repository.join(code, myName)) onDone() else _codeRejected.value = true
    }

    fun loadInvite(groupId: String, renew: Boolean = false) = run {
        _invite.value = groupId to repository.invite(groupId, renew)
    }

    fun removeMember(groupId: String, userId: String) = run { repository.removeMember(groupId, userId) }

    fun leave(groupId: String, onDone: () -> Unit) = run {
        repository.leave(groupId)
        onDone()
    }

    fun clearMessages() {
        _error.value = null
        _codeRejected.value = false
    }

    private fun run(block: suspend () -> Unit) {
        if (_busy.value) return
        clearMessages()
        _busy.value = true
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.toUserMessage()
            } finally {
                _busy.value = false
            }
        }
    }
}
