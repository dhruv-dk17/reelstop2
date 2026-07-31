package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.DailyUsage
import com.example.data.model.UsageSession
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageDao {
    @Query("SELECT * FROM usage_sessions ORDER BY startTimeTimestamp DESC")
    fun getAllSessions(): Flow<List<UsageSession>>

    @Query("SELECT * FROM usage_sessions WHERE dateString = :date ORDER BY startTimeTimestamp DESC")
    fun getSessionsForDate(date: String): Flow<List<UsageSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: UsageSession)

    @Query("SELECT * FROM daily_usage ORDER BY dateString DESC")
    fun getAllDailyUsage(): Flow<List<DailyUsage>>

    @Query("SELECT * FROM daily_usage WHERE dateString = :date LIMIT 1")
    fun getDailyUsageForDate(date: String): Flow<DailyUsage?>

    @Query("SELECT * FROM daily_usage WHERE dateString = :date LIMIT 1")
    suspend fun getDailyUsageDirect(date: String): DailyUsage?

    @Query("SELECT * FROM daily_usage WHERE dateString BETWEEN :startDate AND :endDate ORDER BY dateString ASC")
    fun getDailyUsageRange(startDate: String, endDate: String): Flow<List<DailyUsage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateDailyUsage(dailyUsage: DailyUsage)

    @Query("DELETE FROM usage_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM daily_usage")
    suspend fun clearDailyUsage()
}
