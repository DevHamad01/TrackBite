package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Where an entry's numbers came from. */
object AnalysisSource {
    const val UNKNOWN = "" // rows from before this was recorded
    const val AI = "AI"
    const val OFFLINE = "OFFLINE"
    const val MANUAL = "MANUAL"
}

@Entity(tableName = "meal_entries")
data class MealEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String, // see AppDates, e.g. "05 Mar 2026"
    val originalPrompt: String,
    val formattedTime: String, // e.g. "17:12"
    val itemsJson: String, // JSON representation of List<FoodItem>
    val totalCalories: Int, // negative for exercise
    val totalCarbs: Int,
    val totalProtein: Int,
    val totalFat: Int,
    val isSaved: Boolean = false,
    val isConfirmed: Boolean = true,
    val imagePath: String? = null,
    val isAnalyzing: Boolean = false,
    @ColumnInfo(defaultValue = "''") val analysisSource: String = AnalysisSource.UNKNOWN
)
