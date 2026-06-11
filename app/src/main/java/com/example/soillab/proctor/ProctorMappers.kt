package com.example.soillab.proctor

// --- UI / Domain Models ---
// Models used in UI and Logic layers

data class ProctorDataPointUiModel(
    var id: Int = 0, // Temporary ID for UI handling
    var moistureContent: String = "",
    var wetDensity: String = "",
    var dryDensity: Double = 0.0 // Calculated
)

// --- Mapper Functions (DB -> UI) ---

fun ProctorTestWithDetails.toUiState(): ProctorUiState {
    return ProctorUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        testType = this.test.testType,
        moldType = this.test.moldType,
        compactionMethod = this.test.compactionMethod,
        moldWeight = this.test.moldWeight,
        moldVolume = this.test.moldVolume,
        specificGravity = this.test.specificGravity,
        oversizePercentage = this.test.oversizePercentage,
        oversizeGs = this.test.oversizeGs,
        oversizeAbsorption = this.test.oversizeAbsorption,
        dataPoints = this.points.map { it.toUiModel() }.sortedBy { it.id },
        result = this.result,
        isLoading = false
    )
}

fun ProctorDataPointEntity.toUiModel(): ProctorDataPointUiModel {
    return ProctorDataPointUiModel(
        id = this.pointNumber,
        moistureContent = this.moistureContent.toString(),
        wetDensity = this.wetDensity.toString(),
        dryDensity = this.dryDensity
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun ProctorUiState.toEntity(testId: String, boreholeId: String?): ProctorTest {
    return ProctorTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        testType = this.testType,
        moldType = this.moldType,
        compactionMethod = this.compactionMethod,
        moldWeight = this.moldWeight,
        moldVolume = this.moldVolume,
        specificGravity = this.specificGravity,
        oversizePercentage = this.oversizePercentage,
        oversizeGs = this.oversizeGs,
        oversizeAbsorption = this.oversizeAbsorption
    )
}

fun List<ProctorDataPointUiModel>.toEntities(testId: String): List<ProctorDataPointEntity> {
    return this.mapIndexed { index, point ->
        ProctorDataPointEntity(
            testId = testId,
            pointNumber = index + 1,
            moistureContent = point.moistureContent.toDoubleOrNull() ?: 0.0,
            wetDensity = point.wetDensity.toDoubleOrNull() ?: 0.0,
            dryDensity = point.dryDensity
        )
    }
}

fun ProctorDataPoint.toEntity(testId: String, pointNumber: Int): ProctorDataPointEntity {
    return ProctorDataPointEntity(
        testId = testId,
        pointNumber = pointNumber,
        moistureContent = this.moistureContent,
        wetDensity = this.wetDensity,
        dryDensity = this.dryDensity
    )
}
