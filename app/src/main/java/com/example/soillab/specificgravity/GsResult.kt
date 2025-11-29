package com.example.soillab.specificgravity

import kotlinx.serialization.Serializable

@Serializable
data class GsResult(
    val specificGravity: Double? = null,
    val specificGravitySsd: Double? = null,
    val waterAbsorption: Double? = null
)