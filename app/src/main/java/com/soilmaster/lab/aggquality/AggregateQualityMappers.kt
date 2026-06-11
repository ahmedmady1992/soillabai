package com.soilmaster.lab.aggquality

import com.soilmaster.lab.data.LAAbrasionDataCore
import com.soilmaster.lab.data.LAAbrasionResultCore
import com.soilmaster.lab.data.LaAbrasionCore

// --- LA Abrasion ---
fun LaAbrasionTest.toUiState(): LAAbrasionUiState {
    return LAAbrasionUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result,
        isLoading = false
    )
}

fun LAAbrasionUiState.toEntity(testId: String, boreholeId: String?): LaAbrasionTest {
    return LaAbrasionTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result
    )
}

fun LaAbrasionTest.toCore(): LaAbrasionCore {
    return LaAbrasionCore(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        data = LAAbrasionDataCore(
            grading = this.data.grading,
            initialWeight = this.data.initialWeight,
            finalWeight = this.data.finalWeight,
            specLimit = this.data.specLimit
        ),
        result = this.result?.let {
            LAAbrasionResultCore(
                percentLoss = it.percentLoss,
                isPassing = it.isPassing
            )
        }
    )
}

// --- Particle Shape ---
fun ParticleShapeTest.toUiState(): ParticleShapeUiState {
    return ParticleShapeUiState(
        testId = this.testId,
        boreholeId = this.boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result,
        isLoading = false
    )
}

fun ParticleShapeUiState.toEntity(testId: String, boreholeId: String?): ParticleShapeTest {
    return ParticleShapeTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result
    )
}

// --- Clay Lumps ---
fun ClayLumpsTestWithDetails.toUiState(): ClayLumpsUiState {
    return ClayLumpsUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        data = this.test.data.copy(
            fractions = this.fractions.map { it.toUiModel() }
        ),
        result = this.test.result,
        isLoading = false,
        isCalculated = this.test.result != null
    )
}

fun ClayLumpsFractionEntity.toUiModel(): ClayLumpsFraction {
    return ClayLumpsFraction(
        id = this.id,
        passingSieve = this.passingSieve,
        retainedSieve = this.retainedSieve,
        originalGradingPercent = this.originalGradingPercent,
        initialMass = this.initialMass,
        testSieve = this.testSieve,
        retainedMassAfter = this.retainedMassAfter
    )
}

fun ClayLumpsUiState.toEntity(testId: String, boreholeId: String?): ClayLumpsTest {
    return ClayLumpsTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        data = this.data,
        result = this.result
    )
}

fun List<ClayLumpsFraction>.toEntities(testId: String): List<ClayLumpsFractionEntity> {
    return this.map { 
        ClayLumpsFractionEntity(
            testId = testId,
            id = it.id,
            passingSieve = it.passingSieve,
            retainedSieve = it.retainedSieve,
            originalGradingPercent = it.originalGradingPercent,
            initialMass = it.initialMass,
            testSieve = it.testSieve,
            retainedMassAfter = it.retainedMassAfter
        )
    }
}

// --- Sand Equivalent ---

fun SandEquivalentTestWithDetails.toUiState(): SandEquivalentUiState {
    return SandEquivalentUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        specLimit = this.test.specLimit,
        readings = this.readings.map { it.toUiModel() }.sortedBy { it.id },
        result = this.test.result,
        isLoading = false
    )
}

fun SandEquivalentReadingEntity.toUiModel(): SandEquivalentReading {
    return SandEquivalentReading(
        id = this.readingNumber,
        clayReading = this.clayReading,
        sandReading = this.sandReading
    )
}

fun SandEquivalentUiState.toEntity(testId: String, boreholeId: String?): SandEquivalentTest {
    return SandEquivalentTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        specLimit = this.specLimit,
        result = this.result
    )
}

fun List<SandEquivalentReading>.toSandEqEntities(testId: String): List<SandEquivalentReadingEntity> {
    return this.mapIndexed { index, reading ->
        SandEquivalentReadingEntity(
            testId = testId,
            readingNumber = index + 1,
            clayReading = reading.clayReading,
            sandReading = reading.sandReading
        )
    }
}

// --- Soundness ---

fun SoundnessTestWithDetails.toUiState(): SoundnessUiState {
    return SoundnessUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        solutionType = this.test.data.solutionType,
        specLimit = this.test.data.specLimit,
        fractions = this.fractions.map { it.toUiModel() },
        result = this.test.result,
        isLoading = false
    )
}

fun SoundnessFractionEntity.toUiModel(): SoundnessFraction {
    return SoundnessFraction(
        id = this.id,
        aggregateType = this.aggregateType,
        passingSieve = this.passingSieve,
        retainedSieve = this.retainedSieve,
        originalGradingPercent = this.originalGradingPercent,
        massBefore = this.massBefore,
        afterTestSieve = this.afterTestSieve,
        massAfter = this.massAfter
    )
}

fun SoundnessUiState.toEntity(testId: String, boreholeId: String?): SoundnessTest {
    return SoundnessTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo,
        data = SoundnessData(
            solutionType = this.solutionType,
            specLimit = this.specLimit,
            fractions = this.fractions
        ),
        result = this.result
    )
}

fun List<SoundnessFraction>.toSoundnessEntities(testId: String): List<SoundnessFractionEntity> {
    return this.map { fraction ->
        SoundnessFractionEntity(
            id = fraction.id,
            testId = testId,
            aggregateType = fraction.aggregateType,
            passingSieve = fraction.passingSieve,
            retainedSieve = fraction.retainedSieve,
            originalGradingPercent = fraction.originalGradingPercent,
            massBefore = fraction.massBefore,
            afterTestSieve = fraction.afterTestSieve,
            massAfter = fraction.massAfter
        )
    }
}
