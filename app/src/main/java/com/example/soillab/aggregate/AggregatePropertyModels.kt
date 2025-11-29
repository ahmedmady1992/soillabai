@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.aggregate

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

// ==========================================
// 1. Aggregate Specific Gravity (ASTM C127 / C128)
// ==========================================

@Serializable
enum class AggregateSgTestType {
    COARSE, // ASTM C127
    FINE    // ASTM C128
}

@Serializable
data class AggregateSgData(
    var coarseDryMass: String = "",       // A
    var coarseSsdMass: String = "",       // B
    var coarseSubmergedMass: String = "", // C
    var fineDryMass: String = "",           // A
    var pycnometerWaterMass: String = "",   // B
    var pycnometerSampleWaterMass: String = "", // C
    var fineSsdMass: String = ""            // S
)

@Serializable
data class AggregateSgResult(
    val bulkDryGs: Double = 0.0,
    val bulkSsdGs: Double = 0.0,
    val apparentGs: Double = 0.0,
    val absorption: Double = 0.0
)

@Entity(
    tableName = "aggregate_sg_reports",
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
data class AggregateSgReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Changed to nullable to avoid FK constraint on "new" or empty strings
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    var data: AggregateSgData = AggregateSgData(),
    var result: AggregateSgResult? = null
)

// ==========================================
// 2. Unit Weight & Voids (ASTM C29)
// ==========================================

@Serializable
data class UnitWeightData(
    var measureMass: String = "",          // M
    var measurePlusAggMass: String = "",   // S
    var measureVolume: String = "",        // V
    var bulkDrySpecificGravity: String = "" // Gs
)

// 🟢 (تصحيح) جعل voidsPercent قابلاً لأن يكون null
@Serializable
data class UnitWeightResult(
    val unitWeight: Double = 0.0,    // kg/m³
    val voidsPercent: Double? = null // % (قد لا يُحسب)
)

@Entity(
    tableName = "unit_weight_reports",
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
data class UnitWeightReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Changed to nullable
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var data: UnitWeightData = UnitWeightData(),
    var result: UnitWeightResult? = null
)
