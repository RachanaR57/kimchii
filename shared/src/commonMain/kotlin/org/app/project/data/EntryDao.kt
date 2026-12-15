package org.app.project.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    @Query("SELECT * FROM entries WHERE isDeleted = 0 AND groupId = :groupId ORDER BY date DESC")
    fun observeGroup(groupId: String): Flow<List<EntryEntity>>

    @Query(
        """
        SELECT * FROM entries
        WHERE isDeleted = 0 AND groupId = :groupId
          AND (
            city LIKE '%' || :query || '%'
            OR notes LIKE '%' || :query || '%'
            OR dishes LIKE '%' || :query || '%'
            OR restaurantName LIKE '%' || :query || '%'
            OR title LIKE '%' || :query || '%'
          )
        ORDER BY date DESC
        """
    )
    fun search(groupId: String, query: String): Flow<List<EntryEntity>>

    /** Distinct cities already logged in a country, most recently used first. */
    @Query(
        """
        SELECT city FROM entries
        WHERE isDeleted = 0 AND country = :country COLLATE NOCASE
        GROUP BY city
        ORDER BY MAX(updatedAt) DESC
        """
    )
    suspend fun citiesLoggedIn(country: String): List<String>

    @Query("SELECT * FROM entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EntryEntity?

    @Insert
    suspend fun insert(entity: EntryEntity)

    @Update
    suspend fun update(entity: EntryEntity)

    @Query("UPDATE entries SET isDeleted = 1, updatedAt = :updatedAt, needsPush = 1 WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EntryEntity)

    // ---- syncing ----

    @Query("SELECT * FROM entries WHERE groupId = :groupId AND needsPush = 1")
    suspend fun getUnpushed(groupId: String): List<EntryEntity>

    /** Only if it wasn't edited again while the upload was running. */
    @Query("UPDATE entries SET needsPush = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markPushed(id: String, updatedAt: Long)

    /** Changes that would be lost by clearing this phone. */
    @Query(
        """
        SELECT COUNT(*) FROM entries
        WHERE needsPush = 1 AND (groupId = '' OR groupId IN (SELECT id FROM my_groups))
        """
    )
    suspend fun countUnsynced(): Int

    @Query("SELECT COUNT(*) FROM entries WHERE needsPush = 1 AND groupId = :groupId")
    suspend fun countUnsynced(groupId: String): Int

    // ---- memories from before groups existed ----

    @Query("SELECT COUNT(*) FROM entries WHERE groupId = ''")
    fun observeUngroupedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM entries WHERE groupId = ''")
    suspend fun countUngrouped(): Int

    @Query("UPDATE entries SET groupId = :groupId WHERE groupId = ''")
    suspend fun moveUngroupedTo(groupId: String)

    // ---- clearing ----

    @Query("DELETE FROM entries WHERE groupId = :groupId")
    suspend fun deleteGroupEntries(groupId: String)

    @Query("DELETE FROM entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM my_groups")
    suspend fun deleteAllGroups()

    @Query("DELETE FROM group_members")
    suspend fun deleteAllMembers()

    /** Empties this phone's copy on logout. The cloud copy is not touched. */
    @Transaction
    suspend fun clearEverything() {
        deleteAllEntries()
        deleteAllGroups()
        deleteAllMembers()
    }
}
