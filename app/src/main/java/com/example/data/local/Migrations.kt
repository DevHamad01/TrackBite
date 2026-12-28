package com.example.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.util.AppDates
import java.time.Instant
import java.time.ZoneId

/**
 * Brings versions 1, 2 and 3 to version 4. The version 2 schema was never committed, so each step
 * adds only what is missing.
 */
val MIGRATIONS_TO_4: Array<Migration> = arrayOf(ToVersion4(1), ToVersion4(2), ToVersion4(3))

private class ToVersion4(from: Int) : Migration(from, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.addColumn("meal_entries", "isAnalyzing", "INTEGER NOT NULL DEFAULT 0")
        db.addColumn("meal_entries", "analysisSource", "TEXT NOT NULL DEFAULT ''")
        db.addColumn("user_profile", "targetWeightKg", "REAL NOT NULL DEFAULT 70")
        db.addColumn("user_profile", "carbsPct", "INTEGER NOT NULL DEFAULT 50")
        db.addColumn("user_profile", "proteinPct", "INTEGER NOT NULL DEFAULT 25")
        db.addColumn("user_profile", "fatPct", "INTEGER NOT NULL DEFAULT 25")
        db.addColumn("user_profile", "liquidUnit", "TEXT NOT NULL DEFAULT 'Litre (L)'")
        db.addColumn("user_profile", "weightUnit", "TEXT NOT NULL DEFAULT 'Kilogram (kg)'")
        db.addColumn("user_profile", "firstDayOfWeek", "TEXT NOT NULL DEFAULT 'Monday'")
        db.addColumn("user_profile", "waterTrackerEnabled", "INTEGER NOT NULL DEFAULT 1")
        db.addColumn("user_profile", "waterGoalCups", "INTEGER NOT NULL DEFAULT 8")
        listOf("reminderMorning", "reminderAfternoon", "reminderEvening", "weeklyReport").forEach {
            db.addColumn("user_profile", it, "INTEGER NOT NULL DEFAULT 0")
        }
        db.addColumn("user_profile", "fullName", "TEXT NOT NULL DEFAULT ''")
        db.addColumn("user_profile", "email", "TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS weight_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "weightKg REAL NOT NULL, dateString TEXT NOT NULL, timestamp INTEGER NOT NULL)"
        )
        repairUnpaddedDates(db)
        repairWeightTimestamps(db)
    }

    /** The calendar used to store "5 Dec 2026" where every other screen used "05 Dec 2026". */
    private fun repairUnpaddedDates(db: SupportSQLiteDatabase) {
        val unpadded = "date GLOB '[0-9] [A-Z]*'"
        db.execSQL("UPDATE meal_entries SET date = '0' || date WHERE $unpadded")
        // A day can have water under both spellings; the cups were counted separately, so add them up.
        db.execSQL(
            "INSERT OR IGNORE INTO water_logs (date, cups, targetCups) " +
                "SELECT '0' || date, 0, targetCups FROM water_logs WHERE $unpadded"
        )
        db.execSQL(
            "UPDATE water_logs SET cups = cups + (SELECT w.cups FROM water_logs w WHERE '0' || w.date = water_logs.date) " +
                "WHERE EXISTS (SELECT 1 FROM water_logs w WHERE '0' || w.date = water_logs.date)"
        )
        db.execSQL("DELETE FROM water_logs WHERE $unpadded")
    }

    /** Back-dated weigh-ins were stamped with the moment they were typed in. */
    private fun repairWeightTimestamps(db: SupportSQLiteDatabase) {
        val zone = ZoneId.systemDefault()
        val fixes = mutableListOf<Pair<Long, Long>>()
        db.query("SELECT id, dateString, timestamp FROM weight_logs").use { cursor ->
            while (cursor.moveToNext()) {
                val date = AppDates.parse(cursor.getString(1)) ?: continue
                val stamped = Instant.ofEpochMilli(cursor.getLong(2)).atZone(zone).toLocalDate()
                if (stamped != date) fixes += cursor.getLong(0) to date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            }
        }
        fixes.forEach { (id, millis) ->
            db.execSQL("UPDATE weight_logs SET timestamp = ? WHERE id = ?", arrayOf<Any>(millis, id))
        }
    }

    private fun SupportSQLiteDatabase.addColumn(table: String, column: String, definition: String) {
        val exists = query("PRAGMA table_info($table)").use { cursor ->
            val name = cursor.getColumnIndexOrThrow("name")
            generateSequence { if (cursor.moveToNext()) cursor.getString(name) else null }.any { it == column }
        }
        if (!exists) execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
    }
}
