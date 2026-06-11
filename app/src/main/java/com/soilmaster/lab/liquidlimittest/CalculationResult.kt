package com.soilmaster.lab.liquidlimittest

import kotlinx.serialization.Serializable
import com.soilmaster.lab.data.DataPoint
import com.soilmaster.lab.data.AdvancedClassificationResult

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
