package com.example.soillab.cbr

import com.example.soillab.data.TestInfo

// --- Mapper Functions (DB -> UI) ---

/**
 * Maps the data layer object [CbrTestWithDetails] to the [SingleSampleState] for the UI.
 * This is used when loading a saved single-sample test from the database.
 */
fun CbrTestWithDetails.toSingleSampleUiState(): SingleSampleState {
    return SingleSampleState(
        testId = this.test.testId,
        moistureContent = this.test.moistureContent,
        dryDensity = this.test.dryDensity,
        surchargeWeight = this.test.surchargeWeight,
        soakingTime = this.test.soakingTime,
        provingRingFactor = this.test.provingRingFactor,
        points = this.points.map { it.toUiModel() },
        result = this.result?.toCalculationResult()
    )
}

fun CbrDataPointEntity.toUiModel(): CbrUiDataPoint {
    return CbrUiDataPoint(
        id = this.id,
        penetration = this.penetration.toString(),
        load = this.dialReading.toString()
    )
}

/**
 * Converts the Room Entity [CbrResult] to the logic/UI model [CBRCalculationResult].
 */
fun CbrResult.toCalculationResult(): CBRCalculationResult {
    return CBRCalculationResult(
        stressAt2_5 = this.loadAt2_5,
        stressAt5_0 = this.loadAt5_0,
        cbrAt2_5 = this.cbrAt2_5,
        cbrAt5_0 = this.cbrAt5_0,
        finalCbrValue = this.finalCbrValue,
        isCorrected = this.isCorrectionApplied,
        insights = this.insights,
        correctedPoints = emptyList() // Corrected: Provide default empty list
    )
}


// --- Reverse Mappers (UI -> Entity) ---

/**
 * Maps the [SingleSampleState] from the UI back to a [CbrTest] entity for saving.
 */
fun SingleSampleState.toEntity(boreholeId: String, testInfo: TestInfo): CbrTest {
    return CbrTest(
        testId = this.testId,
        boreholeId = boreholeId,
        testInfo = testInfo,
        moistureContent = this.moistureContent,
        dryDensity = this.dryDensity,
        surchargeWeight = this.surchargeWeight,
        soakingTime = this.soakingTime,
        provingRingFactor = this.provingRingFactor
    )
}

/**
 * Maps a list of UI data points [CbrUiDataPoint] to a list of database entities [CbrDataPointEntity].
 */
fun List<CbrUiDataPoint>.toEntities(testId: String): List<CbrDataPointEntity> {
    return this.map {
        CbrDataPointEntity(
            testId = testId,
            id = it.id,
            penetration = it.penetration.toDoubleOrNull() ?: 0.0,
            dialReading = it.load.toDoubleOrNull() ?: 0.0
        )
    }
}

fun CBRCalculationResult.toDbEntity(id: String): CbrResult {
    return CbrResult(
        testId = id,
        loadAt2_5 = this.stressAt2_5,
        loadAt5_0 = this.stressAt5_0,
        cbrAt2_5 = this.cbrAt2_5,
        cbrAt5_0 = this.cbrAt5_0,
        finalCbrValue = this.finalCbrValue,
        isCorrectionApplied = this.isCorrected,
        insights = this.insights
    )
}

// --- NEW: DESIGN TEST MAPPERS ---

fun DesignState.toEntity(boreholeId: String, testInfo: TestInfo): DesignCbrTest {
    return DesignCbrTest(
        designTestId = this.designTestId,
        boreholeId = boreholeId,
        testInfo = testInfo,
        proctorMDD = this.proctorMDD.toDoubleOrNull() ?: 0.0,
        targetCompactionPercent = this.targetCompaction.toDoubleOrNull() ?: 0.0,
        designCbrValue = this.designCbrResult,
        targetDryDensity = this.targetDensityResult // Corrected parameter name
    )
}

fun SpecimenState.toSpecimenWithPoints(designTestId: String): CbrSpecimenWithPoints {
    val specimenId = this.specimenId
    val specimen = CbrSpecimen(
        specimenId = specimenId,
        designTestId = designTestId,
        blowCount = this.blowCount,
        moistureContent = this.moistureContent.toDoubleOrNull() ?: 0.0,
        achievedDryDensity = this.achievedDryDensity.toDoubleOrNull() ?: 0.0,
        result = this.result?.toDbEntity(specimenId) ?: CbrResult(specimenId, 0.0, 0.0, 0.0, 0.0, 0.0, false, emptyList())
    )
    val points = this.points.toEntities(specimenId)
    return CbrSpecimenWithPoints(specimen, points)
}
