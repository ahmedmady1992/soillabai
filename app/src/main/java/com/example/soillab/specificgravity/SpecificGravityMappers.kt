package com.example.soillab.specificgravity

// --- Mapper Functions (DB -> UI) ---

fun SpecificGravityTest.toUiState(): SpecificGravityUiState {
    return SpecificGravityUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        fineData = this.fineData ?: GsFineSoilData(),
        result = this.result,
        isLoading = false
    )
}

fun SpecificGravityTestWithDetails.toUiState(): SpecificGravityUiState {
    return SpecificGravityUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        fineData = this.test.fineData ?: GsFineSoilData(),
        result = this.test.result,
        isLoading = false
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun SpecificGravityUiState.toEntity(testId: String, boreholeId: String): SpecificGravityTest {
    return SpecificGravityTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        testType = GsTestType.FINE_SOIL,
        fineData = this.fineData,
        coarseData = null,
        result = this.result
    )
}
