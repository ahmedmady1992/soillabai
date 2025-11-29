package com.example.soillab.correction

import com.example.soillab.data.TestInfo

// --- Mapper Functions (DB -> UI) ---

fun OversizeCorrectionTestWithDetails.toUiState(): OversizeCorrectionUiState {
    return this.test.toUiState()
}

fun OversizeCorrectionTest.toUiState(): OversizeCorrectionUiState {
    return OversizeCorrectionUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result,
        isLoading = false
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun OversizeCorrectionUiState.toEntity(testId: String, boreholeId: String): OversizeCorrectionTest {
    return OversizeCorrectionTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result
    )
}
