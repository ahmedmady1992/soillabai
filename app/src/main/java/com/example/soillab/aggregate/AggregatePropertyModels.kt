@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.aggregate

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- (إضافة جديدة) نماذج الوزن النوعي للركام (C127 / C128) ---
@Serializable
enum class AggregateSgTestType { COARSE, FINE }

@Entity(
    tableName = "aggregate_sg_reports",
    indices = [Index(value = ["boreholeId"])] // أو sampleId
)
@Serializable
data class AggregateSgReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    var data: AggregateSgData = AggregateSgData(),
    var result: AggregateSgResult? = null
)

@Serializable
data class AggregateSgData(
    // Coarse (C127)
    var coarseDryMass: String = "", // A
    var coarseSsdMass: String = "", // B
    var coarseSubmergedMass: String = "", // C
    // Fine (C128)
    var fineDryMass: String = "", // A
    var pycnometerWaterMass: String = "", // B
    var pycnometerSampleWaterMass: String = "", // C
    var fineSsdMass: String = "" // S
)

@Serializable
data class AggregateSgResult(
    val bulkDryGs: Double,
    val bulkSsdGs: Double,
    val apparentGs: Double,
    val absorption: Double // (%)
)
// --- (نهاية الإضافة) ---


// --- (إضافة جديدة) نماذج الوزن الحجمي للركام (C29) ---
@Entity(
    tableName = "unit_weight_reports",
    indices = [Index(value = ["boreholeId"])] // أو sampleId
)
@Serializable
data class UnitWeightReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: UnitWeightData = UnitWeightData(),
    var result: UnitWeightResult? = null
)

@Serializable
data class UnitWeightData(
    var measureMass: String = "", // (kg)
    var measurePlusAggMass: String = "", // (kg)
    var measureVolume: String = "", // (m³)
    var bulkDrySpecificGravity: String = "" // (من اختبار Agg SG)
)

@Serializable
data class UnitWeightResult(
    val unitWeight: Double, // (kg/m³)
    val voidsPercent: Double? // (%)
)
// --- (نهاية الإضافة) ---