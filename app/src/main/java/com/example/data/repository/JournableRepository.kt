package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.AnalysisSource
import com.example.data.model.MealEntry
import com.example.data.model.SavedEntry
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.model.WeightLog
import com.example.data.model.ai.MealAnalysis
import com.example.data.model.ai.SmartNutritionParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class JournableRepository(private val db: AppDatabase) {
    private val meals = db.mealEntryDao()
    private val water = db.waterLogDao()
    private val profiles = db.userProfileDao()
    private val saved = db.savedEntryDao()
    private val weights = db.weightLogDao()

    val userProfile: Flow<UserProfile> = profiles.getUserProfile().map { it ?: UserProfile() }
    val savedEntries: Flow<List<SavedEntry>> = saved.getSavedEntries()
    val recentEntries: Flow<List<SavedEntry>> = saved.getRecentEntries()
    val weightLogs: Flow<List<WeightLog>> = weights.getAllWeightLogs()
    val allMealEntries: Flow<List<MealEntry>> = meals.getAllEntries()
    val loggedDates: Flow<List<String>> = meals.getLoggedDates()

    fun getEntriesForDate(date: String): Flow<List<MealEntry>> = meals.getEntriesForDate(date)
    fun getWaterLogForDate(date: String): Flow<WaterLog?> = water.getWaterLogForDate(date)

    suspend fun ensureProfile() = profiles.insertIfMissing(UserProfile())
    suspend fun updateProfile(change: (UserProfile) -> UserProfile) = profiles.modify(change)
    suspend fun profileOnce(): UserProfile = profiles.getOnce() ?: UserProfile()

    suspend fun insertMealEntry(entry: MealEntry): Long = db.withTransaction {
        saved.addRecent(entry.originalPrompt)
        meals.insertEntry(entry)
    }

    /** Applies [change] to the row as it is now, not to a copy a screen may have held for a while. */
    suspend fun modifyMeal(id: Long, change: (MealEntry) -> MealEntry) = db.withTransaction {
        meals.getEntryById(id)?.let { meals.updateEntry(change(it)) }
    }

    suspend fun completeAnalysis(id: Long, prompt: String, analysis: MealAnalysis): Boolean = with(analysis.result) {
        meals.completeAnalysis(
            id, prompt, SmartNutritionParser.toJson(items), totalCalories, totalCarbs, totalProtein, totalFat,
            if (analysis.issue == null) AnalysisSource.AI else AnalysisSource.OFFLINE
        ) > 0
    }

    suspend fun pendingEntries(): List<MealEntry> = meals.getPendingEntries()
    suspend fun lastTrusted(prompt: String): MealEntry? = meals.getLastTrusted(prompt)
    suspend fun deleteMealEntry(id: Long) = meals.deleteEntryById(id)

    suspend fun isFavorite(prompt: String): Boolean = saved.isFavorite(prompt)

    suspend fun saveFavorite(prompt: String) = db.withTransaction {
        saved.addFavorite(prompt)
        meals.setSaved(prompt, true)
    }

    suspend fun removeFavorite(prompt: String) = db.withTransaction {
        saved.deleteFavorite(prompt)
        meals.setSaved(prompt, false)
    }

    suspend fun addWater(date: String, change: Int) = water.addCups(date, change, profileOnce().waterGoalCups)

    suspend fun insertWeightLog(weightLog: WeightLog): Long = weights.insertWeightLog(weightLog)
    suspend fun deleteWeightLog(id: Long) = weights.deleteWeightLogById(id)

    suspend fun clearAllData() = db.withTransaction {
        meals.deleteAllEntries()
        water.deleteAllWaterLogs()
        saved.deleteAllSavedEntries()
        weights.deleteAllWeightLogs()
        profiles.deleteProfile()
        profiles.insertIfMissing(UserProfile())
    }
}
