package com.example.soillab.strength

import com.example.soillab.data.TestInfo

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

fun MaterialStrengthUiState.toEntity(testId: String, boreholeId: String): MaterialStrengthTest {
    return MaterialStrengthTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        testType = this.testType,
        data = this.data,
        result = this.result
    )
}
