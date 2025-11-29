@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.aggregate

import androidx.room.*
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

@Entity(
    tableName = "aggregate_sg_tests",
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class AggregateSgTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    @Embedded var data: AggregateSgData = AggregateSgData(),
    @Embedded var result: AggregateSgResult? = null
)

@Serializable
data class AggregateSgData(
    var coarseDryMass: String = "",
    var coarseSsdMass: String = "",
    var coarseSubmergedMass: String = "",
    var fineDryMass: String = "",
    var pycnometerWaterMass: String = "",
    var pycnometerSampleWaterMass: String = "",
    var fineSsdMass: String = ""
)

@Serializable
data class AggregateSgResult(
    val bulkDryGs: Double = 0.0,
    val bulkSsdGs: Double = 0.0,
    val apparentGs: Double = 0.0,
    val absorption: Double = 0.0
)

data class AggregateSgTestWithDetails(
    @Embedded val test: AggregateSgTest
)

// ==========================================
// 2. Unit Weight & Voids (ASTM C29)
// ==========================================

@Entity(
    tableName = "unit_weight_tests",
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class UnitWeightTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: UnitWeightData = UnitWeightData(),
    @Embedded var result: UnitWeightResult? = null
)

@Serializable
data class UnitWeightData(
    var measureMass: String = "",
    var measurePlusAggMass: String = "",
    var measureVolume: String = "",
    var bulkDrySpecificGravity: String = ""
)

@Serializable
data class UnitWeightResult(
    val unitWeight: Double = 0.0,
    val voidsPercent: Double? = null
)

data class UnitWeightTestWithDetails(
    @Embedded val test: UnitWeightTest
)

data class UnitWeightReport(
    val id: String,
    val boreholeId: String,
    val testInfo: TestInfo,
    val data: UnitWeightData,
    val result: UnitWeightResult?
)
