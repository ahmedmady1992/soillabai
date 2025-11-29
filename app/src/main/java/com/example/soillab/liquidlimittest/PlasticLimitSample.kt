package com.example.soillab.liquidlimittest

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class PlasticLimitSample(
    val id: String = UUID.randomUUID().toString(),
    val sampleNumber: Int = 0,
    var waterContent: String = ""
)
