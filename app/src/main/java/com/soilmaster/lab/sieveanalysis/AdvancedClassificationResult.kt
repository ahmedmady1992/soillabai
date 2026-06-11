package com.soilmaster.lab.sieveanalysis

import kotlinx.serialization.Serializable

@Serializable
data class AdvancedClassificationResult(
    val result: String = "N/A",
    val classificationSystem: String = "USCS"
)
