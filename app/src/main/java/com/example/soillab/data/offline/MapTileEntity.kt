package com.example.soillab.data.offline

import androidx.room.Entity

@Entity(tableName = "map_tiles", primaryKeys = ["x", "y", "zoom"])
data class MapTileEntity(
    val x: Int,
    val y: Int,
    val zoom: Int,
    val data: ByteArray,
    val timestamp: Long = System.currentTimeMillis()
)