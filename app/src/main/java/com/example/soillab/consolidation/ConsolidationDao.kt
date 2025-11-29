package com.example.soillab.consolidation

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy

@Dao
interface ConsolidationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsolidationTest(consolidationEntity: ConsolidationEntity)

    // You might need more DAO methods here, e.g., for getting consolidation tests
}