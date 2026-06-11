package com.example.soillab.ui.map

import com.example.soillab.kml.KmlPlacemarkEntity
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem

class KmlPlacemarkClusterItem(
    val placemark: KmlPlacemarkEntity
) : ClusterItem {
    private val position: LatLng = if (placemark.coordinates.isNotEmpty()) placemark.coordinates.first() else LatLng(0.0, 0.0)
    private val title: String = placemark.name ?: "KML Point"
    private val snippet: String = placemark.description ?: ""

    override fun getPosition(): LatLng = position
    override fun getTitle(): String = title
    override fun getSnippet(): String = snippet
    override fun getZIndex(): Float? = 0f
}
