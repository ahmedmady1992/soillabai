package com.example.soillab.sieveanalysis

import kotlinx.serialization.Serializable

@Serializable
data class Sieve(
    val meshSize: String,
    val sizeMm: Double,
    val retainedWeight: Double
)