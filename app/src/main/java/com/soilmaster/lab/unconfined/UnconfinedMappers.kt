package com.soilmaster.lab.unconfined

import com.soilmaster.lab.data.TestInfo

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

fun UnconfinedUiState.toEntity(testId: String, boreholeId: String?): UnconfinedTest {
    return UnconfinedTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result
    )
}
