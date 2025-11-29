package com.example.soillab.specificgravity

import kotlinx.serialization.Serializable

@Serializable
data class GsCoarseSoilData(
    val massDry: Double,
    val massSsd: Double,
    val massSubmerged: Double
)