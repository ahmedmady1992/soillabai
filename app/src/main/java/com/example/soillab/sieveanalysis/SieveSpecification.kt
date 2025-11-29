package com.example.soillab.sieveanalysis

import kotlinx.serialization.Serializable

@Serializable
data class SieveSpecification(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val limits: List<SpecLimit> = emptyList(),
    val isCustom: Boolean = false
)

@Serializable
data class SpecLimit(
    val sizeMm: Double,
    val minPassing: Double,
    val maxPassing: Double
)
