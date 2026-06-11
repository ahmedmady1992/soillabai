package com.soilmaster.lab.hydrometer

import com.soilmaster.lab.data.HydrometerResult
import com.soilmaster.lab.data.TestInfo

data class HydrometerReport(
    val testInfo: TestInfo,
    val hydrometerType: HydrometerType,
    val soilWeight: Double,
    val specificGravity: Double,
    val dispersingAgentCorrection: Double,
    val meniscusCorrection: Double,
    val zeroCorrection: Double,
    val testTemperature: Double,
    val readings: List<HydrometerReading>,
    val result: HydrometerResult?
)
