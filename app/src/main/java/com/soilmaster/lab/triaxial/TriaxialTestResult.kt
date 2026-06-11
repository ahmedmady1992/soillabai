package com.soilmaster.lab.triaxial

import com.soilmaster.lab.data.FloatPair
import kotlinx.serialization.Serializable

@Serializable
data class TriaxialTestResult(
    var cohesion: Double = 0.0,
    var frictionAngle: Double = 0.0,
    var regressionPoints: List<FloatPair> = emptyList()
)