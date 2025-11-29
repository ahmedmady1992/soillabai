package com.example.soillab.aggquality

import kotlinx.serialization.Serializable

@Serializable
data class SoundnessData(
    var solutionType: SoundnessSolutionType = SoundnessSolutionType.SODIUM_SULFATE,
    var fractions: List<SoundnessFraction> = emptyList(),
    var specLimit: String = "12"
)

@Serializable
data class SoundnessFraction(
    var sieveSize: String = "",
    var initialWeight: String = "",
    var finalWeight: String = ""
)
