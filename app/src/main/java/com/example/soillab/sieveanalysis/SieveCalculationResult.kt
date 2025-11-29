package com.example.soillab.sieveanalysis

import kotlinx.serialization.Serializable

@Serializable
data class SieveCalculationResult(
    val percentGravel: Double = 0.0,
    val percentSand: Double = 0.0,
    val percentFines: Double = 0.0,
    val d10: Double? = null,
    val d30: Double? = null,
    val d60: Double? = null,
    val cu: Double? = null,
    val cc: Double? = null,
    val finenessModulus: Double? = null,
    val materialLoss: Double = 0.0,
    val uscsClassification: String = "",
    val aashtoClassification: String = "",
    val warnings: List<String> = emptyList()
)