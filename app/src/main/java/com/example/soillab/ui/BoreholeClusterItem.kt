package com.example.soillab.ui

import com.example.soillab.project.Borehole
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem

/**
 * يمثل عنصر جسّة واحد داخل نظام التجميع (Cluster Manager).
 */
class BoreholeClusterItem(
    val borehole: Borehole,
    private val itemPosition: LatLng,
    private val itemTitle: String,
    private val itemSnippet: String
) : ClusterItem {
    override fun getPosition(): LatLng = itemPosition
    override fun getTitle(): String = itemTitle
    override fun getSnippet(): String = itemSnippet
    override fun getZIndex(): Float? = 0f
}