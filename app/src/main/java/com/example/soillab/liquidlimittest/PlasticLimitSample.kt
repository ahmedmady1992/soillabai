package com.example.soillab.liquidlimittest

import kotlinx.serialization.Serializable

@Serializable
data class PlasticLimitSample(
    val waterContent: Double
)