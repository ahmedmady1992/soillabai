package com.soilmaster.lab.dcp

import com.soilmaster.lab.data.TestInfo
import java.util.UUID

// --- UI / Domain Models ---

data class DcpReading(
    var id: String = UUID.randomUUID().toString(),
    var readingNumber: Int = 0, // Add this parameter with a default value
    var cumulativeBlows: String = "",
    var cumulativePenetration: String = ""
)

// --- Mapper Functions (DB -> UI) ---

fun DcpTestWithDetails.toUiState(): DcpUiState {
    return DcpUiState(
        testId = this.test.testId,
        boreholeId = this.test.boreholeId,
        testInfo = this.test.testInfo,
        readings = this.readings.map { it.toUiModel() }.sortedBy { it.cumulativeBlows.toIntOrNull() ?: 0 },
        result = this.result,
        isLoading = false
    )
}

fun DcpReadingEntity.toUiModel(): DcpReading {
    return DcpReading(
        id = this.readingNumber.toString(),
        cumulativeBlows = this.cumulativeBlows,
        cumulativePenetration = this.cumulativePenetration
    )
}

// --- Reverse Mappers (UI -> Entity) ---

fun DcpUiState.toEntity(testId: String, boreholeId: String?): DcpTest {
    return DcpTest(
        testId = testId,
        boreholeId = if (boreholeId.isNullOrBlank() || boreholeId == "new") null else boreholeId,
        testInfo = this.testInfo
    )
}

fun List<DcpReading>.toEntities(testId: String): List<DcpReadingEntity> {
    return this.mapIndexed { index, reading ->
        DcpReadingEntity(
            testId = testId,
            readingNumber = index + 1,
            cumulativeBlows = reading.cumulativeBlows,
            cumulativePenetration = reading.cumulativePenetration
        )
    }
}
