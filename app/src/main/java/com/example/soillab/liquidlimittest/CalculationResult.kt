package com.example.soillab.liquidlimittest

import kotlinx.serialization.Serializable
import com.example.soillab.data.DataPoint
import com.example.soillab.data.AdvancedClassificationResult

@Serializable
data class CalculationResult(
    var liquidLimit: Float? = null,
    var plasticLimit: Float? = null,
    var plasticityIndex: Float? = null,
    var points: List<DataPoint> = emptyList(),
    var bestFitLine: List<DataPoint> = emptyList(),
    var isNonPlastic: Boolean = false,
    var advancedAnalysis: AdvancedClassificationResult? = null,
    var calculationMethod: String = "Standard Flow Curve",
    var correlationCoefficient: Float? = null
)
