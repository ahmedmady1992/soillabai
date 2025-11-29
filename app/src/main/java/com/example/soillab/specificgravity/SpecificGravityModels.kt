@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.specificgravity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class GsTestType {
    FINE_SOIL, // ASTM D854 (Pycnometer)
    COARSE_AGG // ASTM C127
}

/**
 * Updated data class for ASTM D854 inputs.
 * Uses the four primary mass measurements as required by the standard.
 * W1: Mass of Pycnometer
 * W2: Mass of Pycnometer + Dry Soil
 * W3: Mass of Pycnometer + Soil + Water
 * W4: Mass of Pycnometer + Water (at test temperature T)
 */
@Serializable
data class GsFineSoilData(
    val massPycnometer: String = "",           // W1
    val massPycnometerSoil: String = "",       // W2
    val massPycnometerSoilWater: String = "",  // W3
    val massPycnometerWater: String = "",      // W4
    val temperature: Double = 20.0
)

@Serializable
data class GsCoarseSoilData(
    var massDry: String = "",
    var massSSD: String = "",
    var massSubmerged: String = ""
)

/**
 * Expanded result model for transparency and validation.
 * Includes intermediate calculations and a list of validation warnings.
 */
@Serializable
data class GsResult(
    // Final Corrected Result
    val specificGravityAt20C: Double,

    // Intermediate values
    val massOfSoil: Double,                   // Ws = W2 - W1
    val specificGravityAtTempT: Double,
    val testTemperature: Double,
    val correctionFactorK: Double,

    // Validation
    val warnings: List<String> = emptyList()
)

@Entity(
    tableName = "gs_reports",
    indices = [Index(value = ["boreholeId"])],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class SpecificGravityReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Changed to nullable to avoid FK constraint on "new" or empty strings
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: GsTestType = GsTestType.FINE_SOIL,
    var fineData: GsFineSoilData? = GsFineSoilData(),
    var coarseData: GsCoarseSoilData? = null,
    var result: GsResult? = null
)
