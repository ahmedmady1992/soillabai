package com.example.soillab.directshear

import com.example.soillab.data.TestInfo
import java.util.UUID

// --- UI / Domain Models ---

data class DirectShearSpecimen(
    var id: Int = 0,
    var normalStress: String = "",
    var peakShearStress: String = "",
    var residualShearStress: String = ""
)

// --- Mapper Functions (DB -> UI) ---

fun DirectShearTestWithDetails.toUiState(): DirectShearUiState {
    return DirectShearUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        sampleType = this.test.sampleType,
        sampleDiameter = this.test.sampleDiameter,
        sampleHeight = this.test.sampleHeight,
        specimens = this.specimens.map { it.toUiModel() }.sortedBy { it.id },
        result = this.result,
        isLoading = false
    )
}

fun DirectShearSpecimenEntity.toUiModel(): DirectShearSpecimen {
    return DirectShearSpecimen(
        id = this.specimenNumber,
        normalStress = this.normalStress,
        peakShearStress = this.peakShearStress,
        residualShearStress = this.residualShearStress
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun DirectShearUiState.toEntity(testId: String, boreholeId: String?): DirectShearTest {
    return DirectShearTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        sampleType = this.sampleType,
        sampleDiameter = this.sampleDiameter,
        sampleHeight = this.sampleHeight
    )
}

fun List<DirectShearSpecimen>.toEntities(testId: String): List<DirectShearSpecimenEntity> {
    return this.map {
        DirectShearSpecimenEntity(
            testId = testId,
            specimenNumber = it.id,
            normalStress = it.normalStress,
            peakShearStress = it.peakShearStress,
            residualShearStress = it.residualShearStress
        )
    }
}
