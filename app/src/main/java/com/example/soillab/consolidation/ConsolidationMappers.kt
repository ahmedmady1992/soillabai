package com.example.soillab.consolidation

import java.util.UUID

// --- UI / Domain Models ---

data class ConsolidationReading(
    var id: String = UUID.randomUUID().toString(),
    var pressure: String = "",
    var finalDialReading: String = ""
)

// --- Mapper Functions (DB -> UI) ---

fun ConsolidationTestWithDetails.toUiState(): ConsolidationViewModelUiState {
    return ConsolidationViewModelUiState(
        report = this,
        isLoading = false
    )
}

fun ConsolidationReadingEntity.toUiModel(): ConsolidationReading {
    return ConsolidationReading(
        id = this.pressure, // Use pressure as unique ID for UI
        pressure = this.pressure,
        finalDialReading = this.finalDialReading
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun ConsolidationViewModelUiState.toEntity(): ConsolidationTest {
    return this.report.test
}

fun List<ConsolidationReading>.toEntities(testId: String): List<ConsolidationReadingEntity> {
    return this.map {
        ConsolidationReadingEntity(
            testId = testId,
            pressure = it.pressure,
            finalDialReading = it.finalDialReading
        )
    }
}
