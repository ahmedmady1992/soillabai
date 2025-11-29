package com.example.soillab.aggquality

import kotlinx.serialization.Serializable

@Serializable
data class SandEquivalentData(
    var readings: List<SandEquivalentReading> = emptyList(),
    var specLimit: String = "75"
)

@Serializable
data class SandEquivalentReading(
    var id: Int = 0,
    var clayReading: String = "",
    var sandReading: String = ""
)
