package com.example.soillab.liquidlimittest

import kotlinx.serialization.Serializable

@Serializable
data class LiquidLimitSample(
    val blows: Int,
    val waterContent: Double
)