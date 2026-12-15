package org.app.project.data

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// A group is stored in the table "spaces", its older name.

@Serializable
data class GroupRow(val id: String, val name: String)

@Serializable
data class GroupMemberRow(
    @SerialName("space_id") val groupId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String? = null,
    val role: String = ROLE_MEMBER
)

@Serializable
data class InviteRow(val code: String, @SerialName("expires_at") val expiresAt: Long)

@Serializable
private data class JoinRow(@SerialName("group_id") val groupId: String? = null)

/**
 * Everything the app asks of the server. An interface so that syncing can be tested
 * with a pretend server instead of the real one.
 */
interface Cloud {
    /** The signed-in user's groups. The server only ever returns the user's own. */
    suspend fun groups(): List<GroupRow>
    suspend fun members(): List<GroupMemberRow>

    /** Memories of a group stored on the server at or after [syncedAt]. */
    suspend fun entriesSince(groupId: String, syncedAt: Long): List<EntryRow>
    suspend fun push(rows: List<EntryRow>)

    suspend fun createGroup(id: String, name: String, myName: String)

    /** The joined group's id, or null if the code is wrong or has expired. */
    suspend fun joinGroup(code: String, myName: String): String?
    suspend fun invite(groupId: String, renew: Boolean): InviteRow
    suspend fun leaveGroup(groupId: String)
    suspend fun removeMember(groupId: String, userId: String)
}

class SupabaseCloud : Cloud {
    private val db get() = supabase.postgrest

    override suspend fun groups(): List<GroupRow> =
        db["spaces"].select(Columns.list("id", "name")).decodeList()

    override suspend fun members(): List<GroupMemberRow> =
        db["space_members"].select(Columns.list("space_id", "user_id", "display_name", "role")).decodeList()

    override suspend fun entriesSince(groupId: String, syncedAt: Long): List<EntryRow> {
        // The server sends at most 1000 rows per request, so read in pages until one comes back short.
        val all = mutableListOf<EntryRow>()
        do {
            val page = db["entries"].select {
                filter {
                    eq("space_id", groupId)
                    gte("synced_at", syncedAt)
                    all.lastOrNull()?.let { gt("id", it.id) }
                }
                order("id", Order.ASCENDING)
                limit(PAGE_SIZE.toLong())
            }.decodeList<EntryRow>()
            all += page
        } while (page.size == PAGE_SIZE)
        return all
    }

    override suspend fun push(rows: List<EntryRow>) {
        rows.chunked(PAGE_SIZE).forEach { db["entries"].upsert(it) }
    }

    override suspend fun createGroup(id: String, name: String, myName: String) {
        db.rpc("create_group", buildJsonObject {
            put("p_group_id", id)
            put("p_name", name)
            put("p_display_name", myName)
        })
    }

    override suspend fun joinGroup(code: String, myName: String): String? =
        db.rpc("join_group", buildJsonObject {
            put("p_code", code)
            put("p_display_name", myName)
        }).decodeAs<JoinRow>().groupId

    override suspend fun invite(groupId: String, renew: Boolean): InviteRow =
        db.rpc("group_invite", buildJsonObject {
            put("p_group_id", groupId)
            put("p_renew", renew)
        }).decodeAs()

    override suspend fun leaveGroup(groupId: String) {
        db.rpc("leave_group", buildJsonObject { put("p_group_id", groupId) })
    }

    override suspend fun removeMember(groupId: String, userId: String) {
        db.rpc("remove_group_member", buildJsonObject {
            put("p_group_id", groupId)
            put("p_user_id", userId)
        })
    }

    private companion object {
        const val PAGE_SIZE = 500
    }
}
