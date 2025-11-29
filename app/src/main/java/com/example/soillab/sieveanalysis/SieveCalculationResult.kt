package com.example.soillab.sieveanalysis

import kotlinx.serialization.Serializable
import com.example.soillab.data.FloatPair

@Serializable
data class SieveCalculationResult(
    val totalWeightOriginal: Double = 0.0,
    val totalWeightRetained: Double = 0.0,
    val washLoss: Double = 0.0,
    val errorPercent: Double = 0.0,
    val sieves: List<Sieve> = emptyList(),
    val percentGravel: Double = 0.0,
    val percentSand: Double = 0.0,
    val percentFines: Double = 0.0,
    val d10: Double? = null,
    val d30: Double? = null,
    val d60: Double? = null,
    val cu: Double? = null,
    val cc: Double? = null,
    val finenessModulus: Double? = null,
    val classification: SoilClassificationResult? = null,
    val specCheck: SpecificationCheckResult? = null,
    val isPassingQualityControl: Boolean = true
)
