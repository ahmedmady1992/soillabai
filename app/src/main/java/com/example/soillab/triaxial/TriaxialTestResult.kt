package com.example.soillab.triaxial

import com.example.soillab.data.FloatPair
import kotlinx.serialization.Serializable

@Serializable
data class TriaxialTestResult(
    val cohesion: Double = 0.0,
    val frictionAngle: Double = 0.0,
    val regressionPoints: List<FloatPair> = emptyList()
)