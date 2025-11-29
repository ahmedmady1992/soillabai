package com.example.soillab.fwd

import com.example.soillab.data.TestInfo
import java.util.UUID

// --- Mapper Functions (DB -> UI) ---

fun FwdTestWithDetails.toUiState(): FwdUiState {
    return FwdUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        plateRadius = this.test.data.plateRadius,
        appliedLoad = this.test.data.appliedLoad,
        readings = this.readings.map { it.toDomainModel() }.sortedBy { it.offsetMm.toDoubleOrNull() ?: 0.0 },
        result = this.result,
        isLoading = false
    )
}

fun FwdSensorReadingEntity.toDomainModel(): FwdSensorReading {
    return FwdSensorReading(
        id = this.offsetMm, // Or some unique ID
        offsetMm = this.offsetMm,
        deflectionMicrons = this.deflectionMicrons
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun FwdUiState.toEntity(testId: String, boreholeId: String): FwdTest {
    return FwdTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        data = FwdData(
            plateRadius = this.plateRadius,
            appliedLoad = this.appliedLoad
        )
    )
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
