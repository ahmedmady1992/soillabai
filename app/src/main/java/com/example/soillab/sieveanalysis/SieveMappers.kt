package com.example.soillab.sieveanalysis

import java.util.UUID

// --- UI / Domain Models ---

data class SieveUiModel(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val sizeMm: Double = 0.0,
    var retainedWeight: String = "",
    val isPan: Boolean = false,
    
    // Calculated values for display
    val cumulativeRetained: Double = 0.0,
    val percentRetained: Double = 0.0,
    val percentPassing: Double = 0.0
) {
    fun getRetainedDouble(): Double = retainedWeight.toDoubleOrNull() ?: 0.0
}

// --- Mapper Functions (DB -> UI) ---

fun SieveTestWithDetails.toUiState(): SieveUiState {
    return SieveUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        parameters = this.test.parameters, 
        sieves = this.sieves.map { it.toUiModel() }.sortedByDescending { it.sizeMm },
        result = this.result,
        selectedSpecId = this.test.selectedSpecId,
        isLoading = false
    )
}

fun SieveEntity.toUiModel(): SieveUiModel {
    return SieveUiModel(
        id = this.name, 
        name = this.name,
        sizeMm = this.sizeMm,
        retainedWeight = this.retainedWeight,
        isPan = this.isPan,
        percentPassing = this.percentPassing
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun SieveUiState.toEntity(testId: String, boreholeId: String?): SieveTest {
    return SieveTest(
        testId = testId,
        boreholeId = boreholeId,
        testInfo = this.testInfo,
        parameters = this.parameters,
        selectedSpecId = this.selectedSpecId
    )
}

fun List<SieveUiModel>.toEntities(testId: String): List<SieveEntity> {
    return this.map { sieve ->
        SieveEntity(
            testId = testId,
            name = sieve.name,
            sizeMm = sieve.sizeMm,
            retainedWeight = sieve.retainedWeight,
            isPan = sieve.isPan,
            percentPassing = sieve.percentPassing
        )
    }
}
