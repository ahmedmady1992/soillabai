package com.example.soillab.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import androidx.paging.PagingSource



@Dao
interface ReportDao {

    // ==========================================
    // 2. المواصفات المخصصة (Specifications)
    // ==========================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomSpec(spec: Specification)

    @Delete
    suspend fun deleteCustomSpec(spec: Specification)

    @Query("SELECT * FROM custom_specifications WHERE (isCustom = 1 AND userId = :userId) OR (isCustom = 0) ORDER BY name ASC")
    fun getAllCustomSpecs(userId: String): Flow<List<Specification>>
}
