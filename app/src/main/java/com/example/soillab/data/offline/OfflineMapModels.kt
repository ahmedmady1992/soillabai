package com.example.soillab.data.offline

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * جدول لتخزين صور الخريطة (Tiles) محلياً.
 * x, y, zoom هي إحداثيات البلاطة القياسية في نظم الخرائط.
 */
@Entity(
    tableName = "map_tiles",
    primaryKeys = ["x", "y", "zoom"],
    indices = [Index(value = ["x", "y", "zoom"])]
)
data class MapTileEntity(
    val x: Int,
    val y: Int,
    val zoom: Int,
    val data: ByteArray, // الصورة نفسها كبيانات خام
    val timestamp: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as MapTileEntity

        if (x != other.x) return false
        if (y != other.y) return false
        if (zoom != other.zoom) return false
        if (!data.contentEquals(other.data)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = x
        result = 31 * result + y
        result = 31 * result + zoom
        result = 31 * result + data.contentHashCode()
        return result
    }
}