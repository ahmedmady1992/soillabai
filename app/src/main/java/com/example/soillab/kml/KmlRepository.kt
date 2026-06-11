package com.example.soillab.kml

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KmlRepository @Inject constructor(
    private val kmlDao: KmlDao
) {
    fun getCachedPlacemarks(uri: String): Flow<List<KmlPlacemarkEntity>> = kmlDao.getPlacemarks(uri)
    fun getStyles(): Flow<List<KmlStyleEntity>> = kmlDao.getAllStyles()

    suspend fun parseAndCacheKml(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val document = AdvancedKmlParser.parse(context, uri)
        
        // Convert logic models to entities
        val entities = document.placemarks.mapNotNull { placemark ->
            val (type, coords) = when (val geo = placemark.geometry) {
                is KmlGeometry.Point -> "POINT" to listOf(geo.coordinate)
                is KmlGeometry.LineString -> "LINESTRING" to geo.coordinates
                is KmlGeometry.Polygon -> "POLYGON" to geo.outerBoundary
                else -> return@mapNotNull null
            }
            KmlPlacemarkEntity(
                name = placemark.name,
                description = placemark.description,
                styleId = placemark.styleUrl?.removePrefix("#"),
                geometryType = type,
                coordinates = coords,
                parentFileUri = uri.toString()
            )
        }

        val styles = document.styles.values.map { style ->
            KmlStyleEntity(
                styleId = style.id,
                polyColor = style.polyColor,
                lineColor = style.lineColor,
                lineWidth = style.lineWidth
            )
        }

        // Cache in DB
        kmlDao.insertPlacemarks(entities)
        kmlDao.insertStyles(styles)
    }

    suspend fun clearKmlCache() = kmlDao.clearAllKmlData()
}
