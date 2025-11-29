package com.example.soillab.liquidlimittest

import kotlinx.serialization.Serializable

@Serializable
data class CalculationResult(
    val liquidLimit: Double? = null,
    val plasticLimit: Double? = null,
    val plasticityIndex: Double? = null,
    val soilClassification: String? = null,
    val flowCurveR2: Double? = null,
    val regressionSlope: Double? = null
)