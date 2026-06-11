package com.example.soillab.specificgravity

// --- Mapper Functions (DB -> UI) ---

fun SpecificGravityTestWithDetails.toUiState(): SpecificGravityUiState {
    return SpecificGravityUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        trials = this.trials.map { it.data.copy(id = it.id) },
        result = this.test.result,
        isLoading = false
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun SpecificGravityUiState.toEntity(testId: String, boreholeId: String?): SpecificGravityTest {
    return SpecificGravityTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        testType = GsTestType.FINE_SOIL,
        result = this.result
    )
}
