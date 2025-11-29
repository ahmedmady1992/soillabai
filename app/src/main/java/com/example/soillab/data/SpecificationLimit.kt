package com.example.soillab.data

import kotlinx.serialization.Serializable

@Serializable
data class SpecificationLimit(
    val sieveSizeMm: Double,
    val minPassing: Double? = null,
    val maxPassing: Double? = null
)