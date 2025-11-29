package com.example.soillab.ui.map

import com.example.soillab.project.Borehole
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem

class BoreholeClusterItem(
    val borehole: Borehole
) : ClusterItem {

    private val position: LatLng = LatLng(borehole.latitude ?: 0.0, borehole.longitude ?: 0.0)
    private val title: String = borehole.boreholeName
    private val snippet: String = "Depth: ${borehole.depth ?: "N/A"}m"

    override fun getPosition(): LatLng = position
    override fun getTitle(): String = title
    override fun getSnippet(): String = snippet
    override fun getZIndex(): Float? = 0f
}
