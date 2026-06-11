package com.example.soillab.aggregate

import com.example.soillab.data.TestInfo

// --- Aggregate Specific Gravity ---
fun AggregateSgTest.toUiState(): AggregateSgUiState {
    return AggregateSgUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        testType = this.testType,
        data = this.data,
        result = this.result,
        isLoading = false
    )
}

fun AggregateSgUiState.toEntity(testId: String, boreholeId: String?): AggregateSgTest {
    return AggregateSgTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        testType = this.testType,
        data = this.data,
        result = this.result
    )
}

// --- Unit Weight (Updated for ASTM C29) ---
fun UnitWeightTest.toUiState(): AggregateUnitWeightUiState {
    return AggregateUnitWeightUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        nmas = this.nmas,
        method = this.method,
        bulkSpecificGravity = this.bulkSpecificGravity,
        calibrationTrials = this.calibrationTrials,
        massTrials = this.massTrials,
        result = this.result,
        isCalculated = this.result != null,
        isLoading = false
    )
}

fun AggregateUnitWeightUiState.toEntity(testId: String, boreholeId: String?): UnitWeightTest {
    return UnitWeightTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        nmas = this.nmas,
        method = this.method,
        bulkSpecificGravity = this.bulkSpecificGravity,
        calibrationTrials = this.calibrationTrials,
        massTrials = this.massTrials,
        result = this.result
    )
}
