package com.example.soillab.resilientmodulus

import kotlinx.serialization.Serializable

@Serializable
data class ModulusTestPoint(
    val sequenceNo: Int = 0,
    val confiningStress: Double = 0.0,
    val cyclicStress: Double = 0.0,
    var resilientDeformation_mm: String = ""
)
