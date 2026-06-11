package com.soilmaster.lab.permeability

import com.soilmaster.lab.data.TestInfo

// --- Mapper Functions (DB -> UI) ---

fun PermeabilityTestWithDetails.toUiState(): PermeabilityUiState {
    return this.test.toUiState()
}

fun PermeabilityTest.toUiState(): PermeabilityUiState {
    return PermeabilityUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        testType = this.testType,
        data = this.data,
        result = this.result,
        isLoading = false
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun PermeabilityUiState.toEntity(testId: String, boreholeId: String?): PermeabilityTest {
    return PermeabilityTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        testType = this.testType,
        data = this.data,
        result = this.result
    )
}
