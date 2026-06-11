package com.example.soillab.cbr

import com.example.soillab.data.TestInfo

// --- Mapper Functions (DB -> UI) ---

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

fun CbrResult.toCalculationResult(): CBRCalculationResult {
    return CBRCalculationResult(
        stressAt2_5 = this.loadAt2_5,
        stressAt5_0 = this.loadAt5_0,
        cbrAt2_5 = this.cbrAt2_5,
        cbrAt5_0 = this.cbrAt5_0,
        finalCbrValue = this.finalCbrValue,
        isCorrected = this.isCorrectionApplied,
        correctionOffset = this.correctionOffset,
        needsRetest = this.needsRetest,
        insights = this.insights,
        correctedPoints = emptyList() 
    )
}


// --- Reverse Mappers (UI -> Entity) ---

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
        correctionOffset = this.correctionOffset,
        needsRetest = this.needsRetest,
        insights = this.insights
    )
}

// --- DESIGN TEST MAPPERS ---

fun DesignState.toEntity(boreholeId: String, testInfo: TestInfo): DesignCbrTest {
    return DesignCbrTest(
        designTestId = this.designTestId,
        boreholeId = boreholeId,
        testInfo = testInfo,
        proctorMDD = this.proctorMDD.toDoubleOrNull() ?: 0.0,
        targetCompactionPercent = this.targetCompaction.toDoubleOrNull() ?: 0.0,
        designCbrValue = this.designCbrResult,
        targetDryDensity = this.targetDensityResult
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
        result = this.result?.toDbEntity(specimenId) ?: CbrResult(specimenId, 0.0, 0.0, 0.0, 0.0, 0.0, false, 0.0, false, emptyList())
    )
    val points = this.points.toEntities(specimenId)
    return CbrSpecimenWithPoints(specimen, points)
}

fun DesignCbrTestWithDetails.toDesignState(): DesignState {
    return DesignState(
        designTestId = this.designTest.designTestId,
        proctorMDD = this.designTest.proctorMDD.toString(),
        targetCompaction = this.designTest.targetCompactionPercent.toString(),
        specimens = this.specimens.map { it.toSpecimenState() },
        designCbrResult = this.designTest.designCbrValue,
        targetDensityResult = this.designTest.targetDryDensity,
        loadUnit = LoadUnit.valueOf(this.designTest.loadUnit)
    )
}

fun CbrSpecimenWithPoints.toSpecimenState(): SpecimenState {
    return SpecimenState(
        specimenId = this.specimen.specimenId,
        blowCount = this.specimen.blowCount,
        achievedDryDensity = this.specimen.achievedDryDensity.toString(),
        moistureContent = this.specimen.moistureContent.toString(),
        points = this.points.map { it.toUiModel() },
        result = this.specimen.result.toCalculationResult()
    )
}
