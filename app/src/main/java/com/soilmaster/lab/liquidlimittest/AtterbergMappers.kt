package com.soilmaster.lab.liquidlimittest

import com.soilmaster.lab.data.TestInfo
import java.util.UUID

// Import canonical definitions
import com.soilmaster.lab.liquidlimittest.LiquidLimitSample
import com.soilmaster.lab.liquidlimittest.PlasticLimitSample

// --- Mapper Functions ---

fun AtterbergTestWithDetails.toUiState(): AtterbergUiState {
    return AtterbergUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        llSamples = this.llSamples.map { it.toUiModel() }.sortedBy { it.sampleNumber },
        plSamples = this.plSamples.map { it.toUiModel() }.sortedBy { it.sampleNumber },
        calculationResult = this.result, // AtterbergResult is shared or can be mapped
        isLoading = false
    )
}

fun LiquidLimitSampleEntity.toUiModel(): LiquidLimitSample {
    return LiquidLimitSample(
        id = this.id,
        sampleNumber = this.sampleNumber,
        blows = this.blows,
        waterContent = this.waterContent,
        containerId = this.containerId,
        massContainer = this.massContainer,
        massWetSoil = this.massWetSoil,
        massDrySoil = this.massDrySoil
    )
}

fun PlasticLimitSampleEntity.toUiModel(): PlasticLimitSample {
    return PlasticLimitSample(
        id = this.id,
        sampleNumber = this.sampleNumber,
        waterContent = this.waterContent,
        containerId = this.containerId,
        massContainer = this.massContainer,
        massWetSoil = this.massWetSoil,
        massDrySoil = this.massDrySoil
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun AtterbergUiState.toEntity(testId: String, boreholeId: String?): AtterbergTest {
    return AtterbergTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo
    )
}

fun List<LiquidLimitSample>.toLLEntities(testId: String): List<LiquidLimitSampleEntity> {
    return this.mapIndexed { index, sample ->
        LiquidLimitSampleEntity(
            id = sample.id,
            testId = testId,
            sampleNumber = sample.sampleNumber,
            blows = sample.blows,
            waterContent = sample.waterContent,
            containerId = sample.containerId,
            massContainer = sample.massContainer,
            massWetSoil = sample.massWetSoil,
            massDrySoil = sample.massDrySoil
        )
    }
}

fun List<PlasticLimitSample>.toPLEntities(testId: String): List<PlasticLimitSampleEntity> {
    return this.mapIndexed { index, sample ->
        PlasticLimitSampleEntity(
            id = sample.id,
            testId = testId,
            sampleNumber = sample.sampleNumber,
            waterContent = sample.waterContent,
            containerId = sample.containerId,
            massContainer = sample.massContainer,
            massWetSoil = sample.massWetSoil,
            massDrySoil = sample.massDrySoil
        )
    }
}
