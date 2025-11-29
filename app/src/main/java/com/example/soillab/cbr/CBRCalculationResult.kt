package com.example.soillab.cbr

import kotlinx.serialization.Serializable

@Serializable
data class CBRCalculationResult(
    var loadAt2_5: Double? = 0.0,
    var loadAt5_0: Double? = 0.0,
    var cbrAt2_5: Double = 0.0,
    var cbrAt5_0: Double = 0.0,
    var finalCbrValue: Double = 0.0,
    var isCorrected: Boolean = false,
    var messageResId: Int = 0,
    var predictedKValue: Double = 0.0,
    var insights: List<String> = emptyList()
)
