package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AccountabilityPartner
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountabilityDao {
    @Query("SELECT * FROM accountability_partners ORDER BY id DESC")
    fun getAllAccountabilityPartners(): Flow<List<AccountabilityPartner>>

    @Query("SELECT * FROM accountability_partners WHERE id = :id LIMIT 1")
    suspend fun getPartnerById(id: Long): AccountabilityPartner?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAccountabilityPartner(partner: AccountabilityPartner): Long

    @Query("DELETE FROM accountability_partners WHERE id = :id")
    suspend fun deletePartner(id: Long)

    @Query("DELETE FROM accountability_partners")
    suspend fun clearAllPartners()
}

