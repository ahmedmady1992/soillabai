@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.aggregate

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// =====================================================================================
// --- Aggregate Unit Weight & Voids (ASTM C29) ---
// =====================================================================================

@Serializable
enum class UnitWeightMethod {
    RODDING,
    JIGGING,
    SHOVELING
}

@Serializable
data class UnitWeightCalibrationTrial(
    val id: String = UUID.randomUUID().toString(),
    var massMeasureAndWater: String = "", // (g)
    var massEmptyMeasure: String = "",    // (g)
    var testTemperature: Double = 23.0    // (°C)
)

@Serializable
data class UnitWeightMassTrial(
    val id: String = UUID.randomUUID().toString(),
    var massMeasureAndSample: String = "", // (g)
    var massEmptyMeasure: String = ""     // (g)
)

@Entity(
    tableName = "unit_weight_tests",
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class UnitWeightTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var nmas: String = "12.5 mm (1/2 in.)",
    var method: UnitWeightMethod = UnitWeightMethod.RODDING,
    var bulkSpecificGravity: String = "", // Used for Voids calculation
    var calibrationTrials: List<UnitWeightCalibrationTrial> = listOf(UnitWeightCalibrationTrial()),
    var massTrials: List<UnitWeightMassTrial> = listOf(UnitWeightMassTrial()),
    @Embedded var result: UnitWeightResult? = null,
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class UnitWeightResult(
    val unitWeight: Double,
    val voidsPercent: Double? = null,
    val measureVolume: Double = 0.0 // Added for professional reporting
)

@Serializable
data class UnitWeightTestWithDetails(
    @Embedded val test: UnitWeightTest
)
