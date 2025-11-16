@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.specificgravity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.*
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- نماذج الوزن النوعي ---
enum class GsTestType { FINE_SOIL, COARSE_AGG }

@Serializable
data class GsFineSoilData(
    var pycnometerNumber: String = "",
    var massPycnometer: String = "",
    var massPycnometerDrySoil: String = "",
    var massPycnometerSoilWater: String = "",
    var massPycnometerWater: String = "",
    var temperature: String = "20"
)

@Serializable
data class GsCoarseSoilData(
    var massDry: String = "",
    var massSSD: String = "",
    var massSubmerged: String = ""
)

@Serializable
data class GsResult(
    var specificGravity: Double = 0.0,
    var specificGravitySSD: Double? = null,
    var absorption: Double? = null
)

@Entity(tableName = "gs_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class SpecificGravityReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    var testType: GsTestType = GsTestType.FINE_SOIL,
    var fineSoilData: GsFineSoilData? = null,
    var coarseSoilData: GsCoarseSoilData? = null,
    var result: GsResult? = null
)

data class ExampleGsFineData(
    val data: GsFineSoilData,
    val descriptionResId: Int
)

data class ExampleGsCoarseData(
    val data: GsCoarseSoilData,
    val descriptionResId: Int
)