package com.example.soillab.proctor

import kotlinx.serialization.Serializable

@Serializable
data class ProctorResult(
    val maximumDryDensity: Double? = null,
    val optimumMoistureContent: Double? = null,
    val fieldMoistureContent: Double? = null,
    val requiredCompaction: Double? = null,
    val achievableDryDensity: Double? = null,
    val acceptableMoistureRange: ClosedRange<Double>? = null,
    val predictedCbr: Double? = null,
    val swellPotential: String? = null
)