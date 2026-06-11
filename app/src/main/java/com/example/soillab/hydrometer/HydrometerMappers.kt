package com.example.soillab.hydrometer

import com.example.soillab.data.*

fun HydrometerUiState.toEntity(testId: String, boreholeId: String?): HydrometerTest {
    return HydrometerTest(
        testId = testId,
        boreholeId = boreholeId ?: "",
        testInfo = this.testInfo,
        hydrometerType = this.hydrometerType,
        soilWeight = this.soilWeight.toDoubleOrNull() ?: 0.0,
        specificGravity = this.specificGravity.toDoubleOrNull() ?: 0.0,
        hygroscopicMoisture = this.hygroscopicMoisture.toDoubleOrNull() ?: 0.0,
        dispersingAgentCorrection = this.dispersingAgentCorrection.toDoubleOrNull() ?: 0.0,
        meniscusCorrection = this.meniscusCorrection.toDoubleOrNull() ?: 0.0,
        zeroCorrection = this.zeroCorrection.toDoubleOrNull() ?: 0.0,
        testTemperature = this.testTemperature.toDoubleOrNull() ?: 0.0
    )
}

fun List<HydrometerReading>.toEntities(testId: String): List<HydrometerReadingEntity> {
    return this.map {
        HydrometerReadingEntity(
            id = it.id,
            testId = testId,
            elapsedTime = it.elapsedTime.toDoubleOrNull() ?: 0.0,
            hydrometerReading = it.hydrometerReading.toDoubleOrNull() ?: 0.0,
            temperature = it.temperature.toDoubleOrNull() ?: 0.0
        )
    }
}

fun HydrometerTestDetails.toUiState(): HydrometerUiState {
    return HydrometerUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        hydrometerType = this.test.hydrometerType,
        soilWeight = this.test.soilWeight.toString(),
        specificGravity = this.test.specificGravity.toString(),
        hygroscopicMoisture = this.test.hygroscopicMoisture.toString(),
        dispersingAgentCorrection = this.test.dispersingAgentCorrection.toString(),
        meniscusCorrection = this.test.meniscusCorrection.toString(),
        zeroCorrection = this.test.zeroCorrection.toString(),
        testTemperature = this.test.testTemperature.toString(),
        readings = this.readings.map { it.toHydrometerReading() },
        result = this.result
    )
}

fun HydrometerReadingEntity.toHydrometerReading(): HydrometerReading {
    return HydrometerReading(
        id = this.id,
        elapsedTime = this.elapsedTime.toString(),
        hydrometerReading = this.hydrometerReading.toString(),
        temperature = this.temperature.toString()
    )
}
