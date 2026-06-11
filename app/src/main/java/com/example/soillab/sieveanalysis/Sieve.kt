package com.example.soillab.sieveanalysis

import kotlinx.serialization.Serializable

@Serializable
data class Sieve(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val sizeMm: Double,
    var retainedWeight: String = "",
    val isPan: Boolean = false,
    val cumulativeRetained: Double = 0.0,
    val percentRetained: Double = 0.0,
    val percentPassing: Double = 0.0
) {
    fun getRetainedDouble(): Double = retainedWeight.toDoubleOrNull() ?: 0.0
}
