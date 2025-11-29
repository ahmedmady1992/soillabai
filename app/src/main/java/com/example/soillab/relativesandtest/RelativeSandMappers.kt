package com.example.soillab.relativesandtest

import com.example.soillab.data.TestInfo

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

fun RelativeSandUiState.toEntity(testId: String, boreholeId: String): RelativeDensityTest {
    return RelativeDensityTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result
    )
}
