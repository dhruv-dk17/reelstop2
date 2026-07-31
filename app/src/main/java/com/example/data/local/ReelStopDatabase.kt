package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AccountabilityPartner
import com.example.data.model.DailyUsage
import com.example.data.model.GoalConfig
import com.example.data.model.UsageSession

@Database(
    entities = [
        UsageSession::class,
        DailyUsage::class,
        GoalConfig::class,
        AccountabilityPartner::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ReelStopDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao
    abstract fun goalDao(): GoalDao
    abstract fun accountabilityDao(): AccountabilityDao

    companion object {
        @Volatile
        private var INSTANCE: ReelStopDatabase? = null

        fun getDatabase(context: Context): ReelStopDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ReelStopDatabase::class.java,
                    "reelstop_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
