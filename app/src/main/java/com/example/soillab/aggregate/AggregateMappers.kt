package com.example.soillab.aggregate

import com.example.soillab.data.TestInfo
import com.example.soillab.data.UnitWeightDataCore
import com.example.soillab.data.UnitWeightResultCore
import com.example.soillab.data.UnitWeightCore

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

// --- Unit Weight ---
fun UnitWeightCore.toUiState(): AggregateUnitWeightUiState {
    return AggregateUnitWeightUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result,
        isCalculated = this.result != null,
        isLoading = false
    )
}

fun AggregateUnitWeightUiState.toEntity(testId: String, boreholeId: String?): UnitWeightCore {
    return UnitWeightCore(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result
    )
}
