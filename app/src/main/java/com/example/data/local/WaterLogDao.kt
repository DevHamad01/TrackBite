package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.WaterLog
import com.example.util.Limits
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WaterLogDao {
    @Query("SELECT * FROM water_logs WHERE date = :date")
    abstract fun getWaterLogForDate(date: String): Flow<WaterLog?>

    @Query("SELECT * FROM water_logs WHERE date = :date")
    abstract suspend fun getOnce(date: String): WaterLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertOrUpdateWaterLog(waterLog: WaterLog)

    @Transaction
    open suspend fun addCups(date: String, change: Int, goal: Int) {
        val cups = (getOnce(date)?.cups ?: 0) + change
        insertOrUpdateWaterLog(WaterLog(date, cups.coerceIn(0, Limits.MAX_WATER_CUPS), goal))
    }

    @Query("DELETE FROM water_logs")
    abstract suspend fun deleteAllWaterLogs()
}
