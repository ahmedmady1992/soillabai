package com.example.soillab.reports.settings

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OrganizationProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrganizationProfile(profile: OrganizationProfile)

    @Query("SELECT * FROM organization_profile WHERE id = 0")
    fun getOrganizationProfile(): Flow<OrganizationProfile?>

    @Query("SELECT * FROM organization_profile WHERE id = 0")
    suspend fun getOrganizationProfileSync(): OrganizationProfile?
}