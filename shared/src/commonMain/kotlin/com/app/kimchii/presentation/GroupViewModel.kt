/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.kimchii.data.GroupRepository
import com.app.kimchii.data.SyncCoordinator
import com.app.kimchii.data.SyncStatus
import com.app.kimchii.data.toUserMessage
import com.app.kimchii.model.Group
import com.app.kimchii.model.GroupMember
import com.app.kimchii.model.Invite
import com.app.kimchii.model.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

/** What to show right after signing in. */
sealed interface HomeState {
    /** The cloud hasn't said yet which groups there are. [problem] is set if asking failed. */
    data class Loading(val problem: UiText?) : HomeState

    /** The user is in no group yet and has to start or join one. */
    data object NoGroups : HomeState

    /** There is something to show: the list of memories. */
    data object Ready : HomeState
}

/** An invite code together with the id of the group it opens. */
data class GroupInvite(val groupId: String, val invite: Invite)

/** The user's groups: which exist, which is open, and creating, joining, inviting and leaving. */
class GroupViewModel(
    private val repository: GroupRepository,
    private val sync: SyncCoordinator
) : ViewModel() {

    val groups: StateFlow<List<Group>> =
        repository.groups.stateIn(viewModelScope, WhileScreenIsShown, emptyList())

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
        }.stateIn(viewModelScope, WhileScreenIsShown, HomeState.Loading(null))

    /** True while a request is on its way, so buttons can't be pressed twice. */
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<UiText?>(null)
    val error: StateFlow<UiText?> = _error.asStateFlow()

    /** True after the server turned down the invite code that was typed. */
    private val _codeRejected = MutableStateFlow(false)
    val codeRejected: StateFlow<Boolean> = _codeRejected.asStateFlow()

    /** The last invite fetched. */
    private val _invite = MutableStateFlow<GroupInvite?>(null)
    val invite: StateFlow<GroupInvite?> = _invite.asStateFlow()

    fun members(groupId: String): Flow<List<GroupMember>> = repository.members(groupId)

    fun retry() = sync.requestSync()

    fun setActive(groupId: String) {
        viewModelScope.launch { repository.setActive(groupId) }
    }

    /** @param id chosen by the screen once per visit, so pressing twice can't make two groups */
    fun create(id: String, name: String, myName: String, onDone: () -> Unit) = launchBusy {
        repository.create(id, name, myName)
        onDone()
    }

    /** Makes the private group for someone who only wants to log for themselves. */
    fun startJustMe(groupName: String, myName: String) = launchBusy {
        repository.create(Uuid.random().toString(), groupName, myName)
    }

    fun join(code: String, myName: String, onDone: () -> Unit) = launchBusy {
        if (repository.join(code, myName)) onDone() else _codeRejected.value = true
    }

    /** @param renew true to replace the current code with a new one */
    fun loadInvite(groupId: String, renew: Boolean = false) = launchBusy {
        _invite.value = GroupInvite(groupId, repository.invite(groupId, renew))
    }

    fun rename(groupId: String, name: String) = launchBusy {
        repository.rename(groupId, name)
    }

    fun removeMember(groupId: String, userId: String) = launchBusy {
        repository.removeMember(groupId, userId)
    }

    fun leave(groupId: String, onDone: () -> Unit) = launchBusy {
        repository.leave(groupId)
        onDone()
    }

    fun clearMessages() {
        _error.value = null
        _codeRejected.value = false
    }

    /** Runs [block] with [busy] on, and turns anything it throws into [error]. One at a time. */
    private fun launchBusy(block: suspend () -> Unit) {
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
