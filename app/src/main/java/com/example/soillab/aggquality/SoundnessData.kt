package com.example.soillab.aggquality

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class SoundnessData(
    var solutionType: SoundnessSolutionType = SoundnessSolutionType.SODIUM_SULFATE,
    var fractions: List<SoundnessFraction> = emptyList(),
    var specLimit: String = "12"
)

@Serializable
data class SoundnessFraction(
    val id: String = UUID.randomUUID().toString(),
    val aggregateType: SoundnessAggregateType = SoundnessAggregateType.COARSE,
    val passingSieve: String = "",
    val retainedSieve: String = "",
    var originalGradingPercent: String = "", // Column A
    var massBefore: String = "",           // Column B
    var afterTestSieve: String = "",       // Column C
    var massAfter: String = ""             // Column D
)
