package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.util.Units

/** The single row (id 1) holding goals and every setting. */
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val targetCalories: Int = 2523,
    val targetCarbs: Int = 315,
    val targetProtein: Int = 157,
    val targetFat: Int = 70,
    val targetWeightKg: Float = 70f,
    val streakCount: Int = 0, // unused: streaks are computed from entries
    val freeEntriesRemaining: Int = 0, // unused
    val isPremium: Boolean = false, // unused
    @ColumnInfo(defaultValue = "50") val carbsPct: Int = 50,
    @ColumnInfo(defaultValue = "25") val proteinPct: Int = 25,
    @ColumnInfo(defaultValue = "25") val fatPct: Int = 25,
    @ColumnInfo(defaultValue = "'Litre (L)'") val liquidUnit: String = Units.LITRE,
    @ColumnInfo(defaultValue = "'Kilogram (kg)'") val weightUnit: String = Units.KILOGRAM,
    @ColumnInfo(defaultValue = "'Monday'") val firstDayOfWeek: String = "Monday",
    @ColumnInfo(defaultValue = "1") val waterTrackerEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "8") val waterGoalCups: Int = 8,
    @ColumnInfo(defaultValue = "0") val reminderMorning: Boolean = false,
    @ColumnInfo(defaultValue = "0") val reminderAfternoon: Boolean = false,
    @ColumnInfo(defaultValue = "0") val reminderEvening: Boolean = false,
    @ColumnInfo(defaultValue = "0") val weeklyReport: Boolean = false,
    @ColumnInfo(defaultValue = "''") val fullName: String = "",
    @ColumnInfo(defaultValue = "''") val email: String = ""
)
