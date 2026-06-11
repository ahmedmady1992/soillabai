@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.aggregate

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// =====================================================================================
// --- Aggregate Specific Gravity (ASTM C127 / C128) ---
// =====================================================================================

@Serializable
enum class AggregateSgTestType {
    COARSE, // ASTM C127
    FINE    // ASTM C128
}

@Entity(
    tableName = "aggregate_sg_tests",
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
data class AggregateSgTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    var data: AggregateSgData = AggregateSgData(),
    var result: AggregateSgResult? = null,
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class AggregateSgTrial(
    val id: String = UUID.randomUUID().toString(),
    var dryMass: String = "",           // A
    var ssdMass: String = "",           // B (Coarse) / S (Fine)
    var submergedMass: String = "",     // C (Coarse)
    var pycWaterMass: String = "",      // B (Fine)
    var pycSampleWaterMass: String = "" // C (Fine)
)

@Serializable
data class AggregateSgData(
    var trials: List<AggregateSgTrial> = listOf(AggregateSgTrial()),
    @ColumnInfo(name = "data_nmas")
    var nmas: String = "19.0 mm (3/4 in.)",
    @ColumnInfo(name = "data_testTemperature")
    var testTemperature: String = "23.0"
) {
    companion object {
        fun getMinimumSampleMass(nmas: String): String {
            return when (nmas) {
                "12.5 mm (1/2 in.)" -> "2 kg (2000 g)"
                "19.0 mm (3/4 in.)" -> "3 kg (3000 g)"
                "25.0 mm (1 in.)" -> "4 kg (4000 g)"
                "37.5 mm (1 1/2 in.)" -> "5 kg (5000 g)"
                else -> "3 kg (3000 g)"
            }
        }
    }
}

@Serializable
data class TrialCalculations(
    val bulkDryGs: Double,
    val bulkSsdGs: Double,
    val apparentGs: Double,
    val absorption: Double
)

@Serializable
data class AggregateSgResult(
    val avgBulkDryGs: Double,
    val avgBulkSsdGs: Double,
    val avgApparentGs: Double,
    val avgAbsorption: Double,
    val trialResults: List<TrialCalculations>
)

@Serializable
data class AggregateSgTestWithDetails(
    @Embedded val test: AggregateSgTest
)
