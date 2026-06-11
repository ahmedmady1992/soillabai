package com.soilmaster.lab.relativesandtest

import com.soilmaster.lab.data.TestInfo

fun RelativeDensityTestWithDetails.toUiState(): RelativeSandUiState {
    return this.test.toUiState()
}

fun RelativeDensityTest.toUiState(): RelativeSandUiState {
    return RelativeSandUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result,
        isCalculated = this.result != null
    )
}

fun RelativeSandUiState.toEntity(testId: String, boreholeId: String?): RelativeDensityTest {
    return RelativeDensityTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result
    )
}
