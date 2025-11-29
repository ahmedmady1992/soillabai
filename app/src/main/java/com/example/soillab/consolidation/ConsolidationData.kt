package com.example.soillab.consolidation

import kotlinx.serialization.Serializable

@Serializable
data class ConsolidationData(
    var sampleHeight: String = "25.4",
    var sampleDiameter: String = "63.5",
    var specificGravity: String = "2.70",
    var initialMoisture: String = "",
    var finalMoisture: String = ""
)
