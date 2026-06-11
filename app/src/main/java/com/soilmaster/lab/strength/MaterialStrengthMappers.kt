package com.soilmaster.lab.strength

import com.soilmaster.lab.data.TestInfo

// --- Mapper Functions (DB -> UI) ---

fun MaterialStrengthTestWithDetails.toUiState(): MaterialStrengthUiState {
    return this.test.toUiState()
}

fun MaterialStrengthTest.toUiState(): MaterialStrengthUiState {
    return MaterialStrengthUiState(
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

fun MaterialStrengthUiState.toEntity(testId: String, boreholeId: String?): MaterialStrengthTest {
    return MaterialStrengthTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        testType = this.testType,
        data = this.data,
        result = this.result
    )
}
