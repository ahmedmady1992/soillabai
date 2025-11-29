package com.example.soillab.cbr

import kotlinx.serialization.Serializable

@Serializable
data class CBRDataPoint(
    var penetration: Double = 0.0,
    var load: Double = 0.0
)
