package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.MealEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface MealEntryDao {
    @Query("SELECT * FROM meal_entries WHERE date = :date ORDER BY formattedTime DESC, id DESC")
    fun getEntriesForDate(date: String): Flow<List<MealEntry>>

    @Query("SELECT DISTINCT date FROM meal_entries WHERE isConfirmed = 1")
    fun getLoggedDates(): Flow<List<String>>

    @Query("SELECT * FROM meal_entries ORDER BY id DESC")
    fun getAllEntries(): Flow<List<MealEntry>>

    @Query("SELECT * FROM meal_entries WHERE isAnalyzing = 1")
    suspend fun getPendingEntries(): List<MealEntry>

    @Query("SELECT * FROM meal_entries WHERE id = :id")
    suspend fun getEntryById(id: Long): MealEntry?

    /** The last trusted result for the same text, so logging a usual meal again keeps corrections. */
    @Query(
        "SELECT * FROM meal_entries WHERE originalPrompt = :prompt COLLATE NOCASE AND isAnalyzing = 0 " +
            "AND analysisSource IN ('AI', 'MANUAL') ORDER BY id DESC LIMIT 1"
    )
    suspend fun getLastTrusted(prompt: String): MealEntry?

    @Insert
    suspend fun insertEntry(entry: MealEntry): Long

    @Update
    suspend fun updateEntry(entry: MealEntry)

    /** Does nothing if the entry was deleted or changed while it was being analysed. */
    @Query(
        "UPDATE meal_entries SET itemsJson = :itemsJson, totalCalories = :calories, totalCarbs = :carbs, " +
            "totalProtein = :protein, totalFat = :fat, analysisSource = :source, isAnalyzing = 0 " +
            "WHERE id = :id AND originalPrompt = :prompt AND isAnalyzing = 1"
    )
    suspend fun completeAnalysis(
        id: Long, prompt: String, itemsJson: String, calories: Int, carbs: Int, protein: Int, fat: Int, source: String
    ): Int

    @Query("UPDATE meal_entries SET isSaved = :saved WHERE originalPrompt = :prompt COLLATE NOCASE")
    suspend fun setSaved(prompt: String, saved: Boolean)

    @Query("DELETE FROM meal_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Query("DELETE FROM meal_entries")
    suspend fun deleteAllEntries()
}
