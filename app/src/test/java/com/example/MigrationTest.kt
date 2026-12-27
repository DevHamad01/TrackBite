package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.UserProfile
import com.example.util.AppDates
import com.example.util.Units
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Room checks the migrated tables against the entities on open, so a wrong migration fails here. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "migration-test"
    private var db: AppDatabase? = null

    @After fun close() {
        db?.close()
        context.deleteDatabase(name)
    }

    /** SQL copied from the code Room generated for the original app. */
    private val version3 = javaClass.getResource("/schema-v3.sql")!!.readText().lines().filter { it.isNotBlank() }

    /** Version 1 had no weight log, target weight or analysing flag (commit 3d2c892). */
    private val version1 = version3
        .filterNot { "weight_logs" in it || "room_master_table" in it }
        .map { it.replace("`targetWeightKg` REAL NOT NULL, ", "").replace(", `isAnalyzing` INTEGER NOT NULL", "") }

    private fun create(version: Int, schema: List<String>, fill: (SupportSQLiteDatabase) -> Unit) {
        val callback = object : SupportSQLiteOpenHelper.Callback(version) {
            override fun onCreate(db: SupportSQLiteDatabase) = schema.forEach(db::execSQL)
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(callback).build()
        FrameworkSQLiteOpenHelperFactory().create(config).use { fill(it.writableDatabase) }
    }

    private fun open() = AppDatabase.build(context, name).also { db = it }

    private fun SupportSQLiteDatabase.meal(id: Int, date: String) = execSQL(
        "INSERT INTO meal_entries (id, date, originalPrompt, formattedTime, itemsJson, totalCalories, totalCarbs, " +
            "totalProtein, totalFat, isSaved, isConfirmed) VALUES ($id, '$date', 'meal $id', '08:00', '[]', 100, 1, 2, 3, 0, 1)"
    )

    @Test fun `version 3 keeps every row and repairs dates`() = runBlocking {
        val typedIn = LocalDate.of(2026, 12, 20).atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        create(3, version3.map { it.replace("`isAnalyzing` INTEGER NOT NULL", "`isAnalyzing` INTEGER NOT NULL DEFAULT 0") }) {
            it.meal(1, "05 Dec 2026")
            it.meal(2, "5 Dec 2026")
            it.meal(3, "15 Dec 2026")
            it.execSQL("INSERT INTO water_logs VALUES ('05 Dec 2026', 3, 8), ('5 Dec 2026', 2, 8), ('6 Dec 2026', 4, 8), ('16 Dec 2026', 1, 8)")
            it.execSQL("INSERT INTO weight_logs VALUES (1, 80.5, '01 Dec 2026', $typedIn), (2, 79, '20 Dec 2026', $typedIn)")
            it.execSQL("INSERT INTO saved_entries VALUES (1, 'eggs', 1, 0, 5), (2, 'eggs', 1, 0, 6), (3, 'tea', 0, 1, 7)")
            it.execSQL(
                "INSERT INTO user_profile (id, targetCalories, targetCarbs, targetProtein, targetFat, targetWeightKg, " +
                    "streakCount, freeEntriesRemaining, isPremium) VALUES (1, 1800, 200, 100, 50, 65.5, 0, 0, 0)"
            )
        }
        val db = open()

        val meals = db.mealEntryDao().getAllEntries().first()
        assertEquals(setOf(1L, 2L, 3L), meals.map { it.id }.toSet())
        assertEquals(2, db.mealEntryDao().getEntriesForDate("05 Dec 2026").first().size)
        assertEquals(5, db.waterLogDao().getOnce("05 Dec 2026")!!.cups)
        assertEquals(4, db.waterLogDao().getOnce("06 Dec 2026")!!.cups)
        assertEquals(1, db.waterLogDao().getOnce("16 Dec 2026")!!.cups)
        assertNull(db.waterLogDao().getOnce("5 Dec 2026"))

        val weights = db.weightLogDao().getAllWeightLogs().first()
        assertEquals("the back-dated weigh-in is no longer the current one", listOf(2L, 1L), weights.map { it.id })
        weights.forEach {
            val stamped = Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
            assertEquals(it.dateString, AppDates.format(stamped))
        }

        val profile = db.userProfileDao().getOnce()!!
        assertEquals(1800, profile.targetCalories)
        assertEquals(65.5f, profile.targetWeightKg)
        assertEquals(UserProfile().copy(targetCalories = 1800, targetCarbs = 200, targetProtein = 100, targetFat = 50, targetWeightKg = 65.5f), profile)
        assertEquals(listOf(2L), db.savedEntryDao().getSavedEntries().first().map { it.id })
        assertEquals(listOf("tea"), db.savedEntryDao().getRecentEntries().first().map { it.promptText })
    }

    @Test fun `version 1 gains the new tables and keeps its rows`() = runBlocking {
        create(1, version1) {
            it.meal(1, "5 Dec 2026")
            it.execSQL("INSERT INTO user_profile VALUES (1, 2100, 250, 120, 60, 4, 5, 0)")
        }
        val db = open()
        assertEquals("05 Dec 2026", db.mealEntryDao().getAllEntries().first().single().date)
        assertFalse(db.mealEntryDao().getEntryById(1)!!.isAnalyzing)
        assertEquals(2100, db.userProfileDao().getOnce()!!.targetCalories)
        assertEquals(Units.LITRE, db.userProfileDao().getOnce()!!.liquidUnit)
        assertEquals(0, db.weightLogDao().getAllWeightLogs().first().size)
    }

    @Test fun `version 2 works with or without the columns that were added then`() = runBlocking {
        listOf(version1, version3).forEach { schema ->
            create(2, schema) { it.execSQL("INSERT INTO water_logs VALUES ('16 Dec 2026', 6, 8)") }
            val db = open()
            assertEquals(6, db.waterLogDao().getOnce("16 Dec 2026")!!.cups)
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun `data survives closing and reopening`() = runBlocking {
        open().apply { userProfileDao().modify { it.copy(targetCalories = 1700, weightUnit = Units.POUND) } }.close()
        val profile = open().userProfileDao().getOnce()!!
        assertEquals(1700, profile.targetCalories)
        assertEquals(Units.POUND, profile.weightUnit)
    }
}
