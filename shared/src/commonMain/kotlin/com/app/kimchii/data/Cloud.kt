/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// The shapes of what the server sends and receives. A group is stored in the table "spaces",
// its older name, which is why the server's names say "space" where the app says "group".

/** A group as the server stores it. */
@Serializable
data class GroupRow(val id: String, val name: String)

/** One person's membership of one group. */
@Serializable
data class GroupMemberRow(
    @SerialName(Column.GROUP_ID) val groupId: String,
    @SerialName(Column.USER_ID) val userId: String,
    @SerialName(Column.DISPLAY_NAME) val displayName: String? = null,
    val role: String = ROLE_MEMBER
)

/** A group's invite code and the moment (in milliseconds) it stops working. */
@Serializable
data class InviteRow(val code: String, @SerialName("expires_at") val expiresAt: Long)

/** One of the user's own reports: which memory it was about. */
@Serializable
private data class ReportRow(@SerialName(Column.ENTRY_ID) val entryId: String)

/** The server's answer to a join request. */
@Serializable
private data class JoinRow(@SerialName("group_id") val groupId: String? = null)

/**
 * Everything the app asks of the server. An interface so that syncing can be tested
 * with a pretend server instead of the real one.
 */
interface Cloud {
    /** The signed-in user's groups. The server only ever returns the user's own. */
    suspend fun groups(): List<GroupRow>

    /** Everyone in those groups, the user included. */
    suspend fun members(): List<GroupMemberRow>

    /** Memories of a group stored on the server at or after [syncedAt]. */
    suspend fun entriesSince(groupId: String, syncedAt: Long): List<EntryRow>

    /** Stores memories on the server, replacing its copy of any it already has. */
    suspend fun push(rows: List<EntryRow>)

    /** Makes a group with the user as its owner. Asking twice with the same [id] makes one group. */
    suspend fun createGroup(id: String, name: String, myName: String)

    /** The joined group's id, or null if the code is wrong or has expired. */
    suspend fun joinGroup(code: String, myName: String): String?

    /** The group's current invite code. With [renew] the old code stops working and a new one is made. */
    suspend fun invite(groupId: String, renew: Boolean): InviteRow

    suspend fun leaveGroup(groupId: String)

    /** Only the owner may do this; the server refuses anyone else. */
    suspend fun removeMember(groupId: String, userId: String)

    /** Deletes the signed-in user's account and what belongs only to them. Cannot be undone. */
    suspend fun deleteAccount()

    /** Uses [name] for the signed-in user in every group they are in, and on every memory they added. */
    suspend fun changeMyName(name: String)

    /** Only the owner may do this; the server refuses anyone else. */
    suspend fun renameGroup(groupId: String, name: String)

    /** Removes a memory for the whole group. Only its author or the group's owner may; the server refuses anyone else. */
    suspend fun removeMemory(entryId: String)

    /** Reports someone else's memory to the people who run Kimchii. Reporting the same one twice counts once. */
    suspend fun reportMemory(entryId: String)

    /** The ids of the memories the signed-in user has reported. */
    suspend fun reportedMemories(): List<String>
}

/** The real server: Supabase tables for reading, and its database functions for changes to groups. */
class SupabaseCloud : Cloud {
    private val db get() = supabase.postgrest

    override suspend fun groups(): List<GroupRow> =
        db[Table.GROUPS].select(Columns.list(Column.ID, Column.NAME)).decodeList()

    override suspend fun members(): List<GroupMemberRow> =
        db[Table.MEMBERS]
            .select(Columns.list(Column.GROUP_ID, Column.USER_ID, Column.DISPLAY_NAME, Column.ROLE))
            .decodeList()

    override suspend fun entriesSince(groupId: String, syncedAt: Long): List<EntryRow> {
        // The server sends at most 1000 rows per request, so read in pages until one comes back short.
        val all = mutableListOf<EntryRow>()
        do {
            val page = db[Table.ENTRIES].select {
                filter {
                    eq(Column.GROUP_ID, groupId)
                    gte(Column.SYNCED_AT, syncedAt)
                    all.lastOrNull()?.let { last -> gt(Column.ID, last.id) }
                }
                order(Column.ID, Order.ASCENDING)
                limit(PAGE_SIZE.toLong())
            }.decodeList<EntryRow>()
            all += page
        } while (page.size == PAGE_SIZE)
        return all
    }

    override suspend fun push(rows: List<EntryRow>) {
        rows.chunked(PAGE_SIZE).forEach { page -> db[Table.ENTRIES].upsert(page) }
    }

    override suspend fun createGroup(id: String, name: String, myName: String) {
        db.rpc(Rpc.CREATE_GROUP, buildJsonObject {
            put(RpcParam.GROUP_ID, id)
            put(RpcParam.NAME, name)
            put(RpcParam.DISPLAY_NAME, myName)
        })
    }

    override suspend fun joinGroup(code: String, myName: String): String? =
        db.rpc(Rpc.JOIN_GROUP, buildJsonObject {
            put(RpcParam.CODE, code)
            put(RpcParam.DISPLAY_NAME, myName)
        }).decodeAs<JoinRow>().groupId

    override suspend fun invite(groupId: String, renew: Boolean): InviteRow =
        db.rpc(Rpc.GROUP_INVITE, buildJsonObject {
            put(RpcParam.GROUP_ID, groupId)
            put(RpcParam.RENEW, renew)
        }).decodeAs()

    override suspend fun leaveGroup(groupId: String) {
        db.rpc(Rpc.LEAVE_GROUP, buildJsonObject { put(RpcParam.GROUP_ID, groupId) })
    }

    override suspend fun removeMember(groupId: String, userId: String) {
        db.rpc(Rpc.REMOVE_MEMBER, buildJsonObject {
            put(RpcParam.GROUP_ID, groupId)
            put(RpcParam.USER_ID, userId)
        })
    }

    override suspend fun deleteAccount() {
        db.rpc(Rpc.DELETE_ACCOUNT)
    }

    override suspend fun changeMyName(name: String) {
        db.rpc(Rpc.CHANGE_MY_NAME, buildJsonObject { put(RpcParam.NAME, name) })
    }

    override suspend fun renameGroup(groupId: String, name: String) {
        db.rpc(Rpc.RENAME_GROUP, buildJsonObject {
            put(RpcParam.GROUP_ID, groupId)
            put(RpcParam.NAME, name)
        })
    }

    override suspend fun removeMemory(entryId: String) {
        db.rpc(Rpc.REMOVE_MEMORY, buildJsonObject { put(RpcParam.ENTRY_ID, entryId) })
    }

    override suspend fun reportMemory(entryId: String) {
        db.rpc(Rpc.REPORT_MEMORY, buildJsonObject { put(RpcParam.ENTRY_ID, entryId) })
    }

    // The server only ever returns the user's own reports.
    override suspend fun reportedMemories(): List<String> =
        db[Table.REPORTS].select(Columns.list(Column.ENTRY_ID)).decodeList<ReportRow>().map { it.entryId }

    private companion object {
        /** Rows per request, kept under the 1000 the server allows. */
        const val PAGE_SIZE = 500
    }
}

// ---- The server's own names, each written once ----

private object Table {
    const val GROUPS = "spaces"
    const val MEMBERS = "space_members"
    const val ENTRIES = "entries"
    const val REPORTS = "memory_reports"
}

private object Column {
    const val ID = "id"
    const val NAME = "name"
    const val ROLE = "role"
    const val GROUP_ID = "space_id"
    const val USER_ID = "user_id"
    const val DISPLAY_NAME = "display_name"
    const val SYNCED_AT = "synced_at"
    const val ENTRY_ID = "entry_id"
}

/** Database functions on the server. Each makes its change in one safe step. */
private object Rpc {
    const val CREATE_GROUP = "create_group"
    const val JOIN_GROUP = "join_group"
    const val GROUP_INVITE = "group_invite"
    const val LEAVE_GROUP = "leave_group"
    const val REMOVE_MEMBER = "remove_group_member"
    const val DELETE_ACCOUNT = "delete_account"
    const val CHANGE_MY_NAME = "change_my_name"
    const val RENAME_GROUP = "rename_group"
    const val REMOVE_MEMORY = "remove_memory"
    const val REPORT_MEMORY = "report_memory"
}

/** The names of what those functions take. */
private object RpcParam {
    const val GROUP_ID = "p_group_id"
    const val USER_ID = "p_user_id"
    const val NAME = "p_name"
    const val DISPLAY_NAME = "p_display_name"
    const val CODE = "p_code"
    const val RENEW = "p_renew"
    const val ENTRY_ID = "p_entry_id"
}
