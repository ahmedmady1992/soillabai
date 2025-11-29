package com.example.soillab.cbr

import com.example.soillab.data.TestInfo
import java.util.UUID

// --- UI / Domain Models ---

data class CbrUiDataPoint( // Renamed from CbrDataPoint
    var id: Int = 0, // Used for UI key
    var penetration: String = "",
    var load: String = ""
)

// --- Mapper Functions (DB -> UI) ---

fun CbrTestWithDetails.toUiState(): CbrUiState {
    return CbrUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        moistureContent = this.test.moistureContent,
        dryDensity = this.test.dryDensity,
        surchargeWeight = this.test.surchargeWeight,
        soakingTime = this.test.soakingTime,
        refLoad25 = this.test.refLoad25,
        refLoad50 = this.test.refLoad50,
        provingRingFactor = this.test.provingRingFactor,
        testPurpose = this.test.testPurpose,
        points = this.points.map { it.toUiModel() }, // Use toUiModel to convert to CbrUiDataPoint
        result = this.result,
        isLoading = false
    )
}

fun CbrDataPointEntity.toUiModel(): CbrUiDataPoint { // Returns CbrUiDataPoint
    return CbrUiDataPoint(
        id = this.penetration.hashCode(), // Use a unique value for id
        penetration = this.penetration.toString(),
        load = this.load.toString()
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun CbrUiState.toEntity(testId: String, boreholeId: String): CbrTest {
    return CbrTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        moistureContent = this.moistureContent,
        dryDensity = this.dryDensity,
        surchargeWeight = this.surchargeWeight,
        soakingTime = this.soakingTime,
        refLoad25 = this.refLoad25,
        refLoad50 = this.refLoad50,
        provingRingFactor = this.provingRingFactor,
        testPurpose = this.testPurpose
    )
}

fun List<CbrUiDataPoint>.toEntities(testId: String): List<CbrDataPointEntity> {
    return this.map {
        CbrDataPointEntity(
            testId = testId,
            penetration = it.penetration.toDoubleOrNull() ?: 0.0,
            load = it.load.toDoubleOrNull() ?: 0.0,
            isCorrected = false // Assuming initial points are not corrected
        )
    }
}
