package com.example.soillab.fielddensity

import com.example.soillab.data.TestInfo

// --- Mapper Functions (DB -> UI) ---

fun SandConeTest.toUiState(): SandConeUiState {
    return SandConeUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        calibrationData = this.calibrationData,
        fieldTestData = this.fieldTestData,
        selectedProctorId = this.selectedProctorId,
        result = this.result,
        isLoading = false
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun SandConeUiState.toEntity(testId: String, boreholeId: String): SandConeTest {
    return SandConeTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        calibrationData = this.calibrationData,
        fieldTestData = this.fieldTestData,
        selectedProctorId = this.selectedProctorId,
        result = this.result
    )
}
