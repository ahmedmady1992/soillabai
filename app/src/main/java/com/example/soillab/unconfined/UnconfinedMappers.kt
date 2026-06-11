package com.example.soillab.unconfined

import com.example.soillab.data.TestInfo

// --- Mapper Functions (DB -> UI) ---

fun UnconfinedTest.toUiState(): UnconfinedUiState {
    return UnconfinedUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result,
        isLoading = false
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun UnconfinedUiState.toEntity(testId: String, boreholeId: String): UnconfinedTest {
    return UnconfinedTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result
    )
}
