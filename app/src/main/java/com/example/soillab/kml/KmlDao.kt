package com.example.soillab.kml

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KmlDao {
    @Query("SELECT * FROM kml_placemarks WHERE parentFileUri = :uri")
    fun getPlacemarks(uri: String): Flow<List<KmlPlacemarkEntity>>

    @Query("SELECT * FROM kml_styles")
    fun getAllStyles(): Flow<List<KmlStyleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlacemarks(placemarks: List<KmlPlacemarkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStyles(styles: List<KmlStyleEntity>)

    @Query("DELETE FROM kml_placemarks WHERE parentFileUri = :uri")
    suspend fun deletePlacemarksByUri(uri: String)

    @Query("DELETE FROM kml_placemarks")
    suspend fun clearAllKmlData()
}
