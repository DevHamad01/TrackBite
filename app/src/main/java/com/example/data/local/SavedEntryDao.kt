package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.SavedEntry
import kotlinx.coroutines.flow.Flow

@Dao
abstract class SavedEntryDao {
    // GROUP BY hides duplicates written by earlier versions; MAX(id) picks the newest row.
    @Query(
        "SELECT * FROM saved_entries WHERE id IN (SELECT MAX(id) FROM saved_entries WHERE isFavorite = 1 " +
            "GROUP BY promptText COLLATE NOCASE) ORDER BY timestamp DESC, id DESC"
    )
    abstract fun getSavedEntries(): Flow<List<SavedEntry>>

    @Query(
        "SELECT * FROM saved_entries WHERE id IN (SELECT MAX(id) FROM saved_entries WHERE isRecent = 1 " +
            "GROUP BY promptText COLLATE NOCASE) ORDER BY timestamp DESC, id DESC LIMIT 15"
    )
    abstract fun getRecentEntries(): Flow<List<SavedEntry>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_entries WHERE isFavorite = 1 AND promptText = :prompt COLLATE NOCASE)")
    abstract suspend fun isFavorite(prompt: String): Boolean

    @Insert
    abstract suspend fun insertSavedEntry(savedEntry: SavedEntry)

    @Query("DELETE FROM saved_entries WHERE isRecent = 1 AND promptText = :prompt COLLATE NOCASE")
    abstract suspend fun deleteRecent(prompt: String)

    @Query("DELETE FROM saved_entries WHERE isFavorite = 1 AND promptText = :prompt COLLATE NOCASE")
    abstract suspend fun deleteFavorite(prompt: String)

    @Transaction
    open suspend fun addRecent(prompt: String) {
        deleteRecent(prompt)
        insertSavedEntry(SavedEntry(promptText = prompt, isFavorite = false, isRecent = true))
    }

    @Transaction
    open suspend fun addFavorite(prompt: String) {
        deleteFavorite(prompt)
        insertSavedEntry(SavedEntry(promptText = prompt, isFavorite = true, isRecent = false))
    }

    @Query("DELETE FROM saved_entries")
    abstract suspend fun deleteAllSavedEntries()
}
