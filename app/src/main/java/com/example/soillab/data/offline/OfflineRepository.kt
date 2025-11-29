package com.example.soillab.ui.map.offline

import android.util.Log
import com.example.soillab.data.offline.MapTileEntity
import com.example.soillab.data.offline.OfflineMapDao
import com.google.android.gms.maps.model.LatLngBounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.net.URL
import java.util.Locale // <-- تأكد من استيراد هذا
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

@Singleton
class OfflineMapRepository @Inject constructor(
    private val offlineMapDao: OfflineMapDao
) {
    private val TILE_URL_FORMAT = "https://tile.openstreetmap.org/%d/%d/%d.png"

    fun downloadArea(bounds: LatLngBounds, minZoom: Int, maxZoom: Int): Flow<Float> = flow {
        var totalTiles = 0
        var downloadedTiles = 0

        for (z in minZoom..maxZoom) {
            val northWest = getTileCoord(bounds.northeast.latitude, bounds.southwest.longitude, z)
            val southEast = getTileCoord(bounds.southwest.latitude, bounds.northeast.longitude, z)
            totalTiles += ((southEast.first - northWest.first + 1) * (southEast.second - northWest.second + 1))
        }

        emit(0f)

        for (z in minZoom..maxZoom) {
            val northWest = getTileCoord(bounds.northeast.latitude, bounds.southwest.longitude, z)
            val southEast = getTileCoord(bounds.southwest.latitude, bounds.northeast.longitude, z)

            for (x in northWest.first..southEast.first) {
                for (y in northWest.second..southEast.second) {
                    try {
                        if (offlineMapDao.getTile(x, y, z) == null) {
                            // --- التصحيح هنا: استخدام Locale.US ---
                            val url = String.format(Locale.US, TILE_URL_FORMAT, z, x, y)
                            // -------------------------------------

                            val connection = URL(url).openConnection()
                            connection.setRequestProperty("User-Agent", "SoilLabApp/1.0")
                            val imageBytes = connection.getInputStream().use { it.readBytes() }

                            offlineMapDao.insertTile(
                                MapTileEntity(x = x, y = y, zoom = z, data = imageBytes)
                            )
                        }
                    } catch (e: Exception) {
                        // طباعة الخطأ بشكل أوضح لمعرفة السبب
                        Log.e("OfflineMap", "Error downloading: ${e.message}")
                    }

                    downloadedTiles++
                    emit(downloadedTiles.toFloat() / totalTiles.toFloat())
                }
            }
        }
        emit(1f)
    }.flowOn(Dispatchers.IO)

    private fun getTileCoord(lat: Double, lon: Double, zoom: Int): Pair<Int, Int> {
        val n = 2.0.pow(zoom)
        val x = floor((lon + 180.0) / 360.0 * n).toInt()
        val latRad = Math.toRadians(lat)
        val y = floor((1.0 - ln(tan(latRad) + 1.0 / kotlin.math.cos(latRad)) / Math.PI) / 2.0 * n).toInt()
        return Pair(x, y)
    }
}