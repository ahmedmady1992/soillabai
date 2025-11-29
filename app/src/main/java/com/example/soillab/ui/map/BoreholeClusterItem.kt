package com.example.soillab.ui.map

import com.example.soillab.project.Borehole
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem

class BoreholeClusterItem(
    val borehole: Borehole
) : ClusterItem {
    override fun getPosition(): LatLng {
        return LatLng(borehole.latitude!!, borehole.longitude!!)
    }

    override fun getTitle(): String {
        return borehole.boreholeName
    }

    override fun getSnippet(): String {
        return "Depth: ${borehole.depth}m"
    }

    override fun getZIndex(): Float? {
        return null
    }
}
