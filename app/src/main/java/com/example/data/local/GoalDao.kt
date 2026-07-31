package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.GoalConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM goal_configs WHERE id = 1 LIMIT 1")
    fun getGoalConfig(): Flow<GoalConfig?>

    @Query("SELECT * FROM goal_configs WHERE id = 1 LIMIT 1")
    suspend fun getGoalConfigDirect(): GoalConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateGoalConfig(config: GoalConfig)
}
