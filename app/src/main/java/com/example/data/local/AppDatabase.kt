package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.MealEntry
import com.example.data.model.SavedEntry
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.model.WeightLog

@Database(
    entities = [
        MealEntry::class,
        WaterLog::class,
        UserProfile::class,
        SavedEntry::class,
        WeightLog::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun mealEntryDao(): MealEntryDao
    abstract fun waterLogDao(): WaterLogDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun savedEntryDao(): SavedEntryDao
    abstract fun weightLogDao(): WeightLogDao

    companion object {
        const val NAME = "trackbite_db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context, NAME).also { INSTANCE = it }
            }

        // No destructive fallback: a missing migration must fail loudly, not erase the food log.
        fun build(context: Context, name: String): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, name)
                .addMigrations(*MIGRATIONS_TO_4)
                .build()
    }
}
