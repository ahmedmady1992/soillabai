package com.example.soillab.hydrometer

import kotlinx.serialization.Serializable

@Serializable
data class HydrometerData(
    val soilWeightWs: Double,
    val hydrometerType: String,
    val meniscusCorrectionCm: Double,
    val zeroCorrectionCz: Double,
    val dispersingAgentCorrectionCd: Double,
    val calibrationTempC: Double
)