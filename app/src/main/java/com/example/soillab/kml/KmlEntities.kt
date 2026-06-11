package com.example.soillab.kml

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.android.gms.maps.model.LatLng

@Entity(tableName = "kml_placemarks")
data class KmlPlacemarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String?,
    val description: String?,
    val styleId: String?,
    val geometryType: String, // "POINT", "LINESTRING", "POLYGON"
    val coordinates: List<LatLng>, // Using Converters for List<LatLng>
    val parentFileUri: String
)

@Entity(tableName = "kml_styles")
data class KmlStyleEntity(
    @PrimaryKey val styleId: String,
    val polyColor: String?,
    val lineColor: String?,
    val lineWidth: Float
)
