package com.soilmaster.lab.fwd

import com.soilmaster.lab.data.TestInfo

/**
 * Mappers for FWD entities to UI models and vice versa.
 */

fun FwdTestWithDetails.toUiState(): FwdUiState {
    return FwdUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        plateRadius = this.test.data.plateRadius,
        appliedLoad = this.test.data.appliedLoad,
        readings = this.readings,
        result = this.result,
        isLoading = false
    )
}

fun FwdSensorReadingEntity.toDomainModel(): FwdSensorReading {
    return FwdSensorReading(
        id = this.offsetMm,
        offsetMm = this.offsetMm,
        deflectionMicrons = this.deflectionMicrons
    )
}

fun FwdUiState.toEntity(testId: String, boreholeId: String?): FwdTest {
    return FwdTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        data = FwdData(
            plateRadius = this.plateRadius,
            appliedLoad = this.appliedLoad
        )
    )
}

fun List<FwdSensorReadingEntity>.toDomainModels(): List<FwdSensorReading> {
    return this.map { it.toDomainModel() }
}

fun List<FwdSensorReading>.toEntities(testId: String): List<FwdSensorReadingEntity> {
    return this.map {
        FwdSensorReadingEntity(
            testId = testId,
            offsetMm = it.offsetMm,
            deflectionMicrons = it.deflectionMicrons
        )
    }
}
