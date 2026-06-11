package com.soilmaster.lab.resilientmodulus

import com.soilmaster.lab.data.TestInfo
import java.util.UUID

// --- Mapper Functions (DB -> UI) ---

fun ResilientModulusTestWithDetails.toUiState(): ResilientModulusUiState {
    return ResilientModulusUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        testType = this.test.testType,
        points = this.points.map { it.toUiModel() }.sortedBy { it.sequenceNo },
        result = this.result,
        isLoading = false
    )
}

fun ModulusTestPointEntity.toUiModel(): ModulusTestPoint {
    return ModulusTestPoint(
        sequenceNo = this.sequenceNo,
        confiningStress = this.confiningStress,
        cyclicStress = this.cyclicStress,
        resilientDeformation_mm = this.resilientDeformation_mm
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun ResilientModulusUiState.toEntity(testId: String, boreholeId: String?): ResilientModulusTest {
    return ResilientModulusTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        testType = this.testType
    )
}

fun List<ModulusTestPoint>.toEntities(testId: String): List<ModulusTestPointEntity> {
    return this.map {
        ModulusTestPointEntity(
            testId = testId,
            sequenceNo = it.sequenceNo,
            confiningStress = it.confiningStress,
            cyclicStress = it.cyclicStress,
            resilientDeformation_mm = it.resilientDeformation_mm
        )
    }
}
