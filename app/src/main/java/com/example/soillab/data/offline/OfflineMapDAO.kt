package com.example.soillab.data.offline

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface OfflineMapDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTile(tile: MapTileEntity)

    @Query("SELECT * FROM map_tiles WHERE x = :x AND y = :y AND zoom = :zoom")
    suspend fun getTile(x: Int, y: Int, zoom: Int): MapTileEntity?

    @Query("DELETE FROM map_tiles")
    suspend fun clearAllTiles()

    @Query("SELECT COUNT(*) FROM map_tiles")
    suspend fun getTileCount(): Int
}