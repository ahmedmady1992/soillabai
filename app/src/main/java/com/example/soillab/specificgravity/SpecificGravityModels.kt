@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.specificgravity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// 🟢 تعريف نوع الاختبار
@Serializable
enum class GsTestType {
    FINE_SOIL, // ASTM D854 (Pycnometer)
    COARSE_AGG // ASTM C127
}

// 🟢 نموذج بيانات التربة الناعمة (Pycnometer)
@Serializable
data class GsFineSoilData(
    var massPycnometer: String = "",        // M1
    var massPycnometerWater: String = "",   // M2
    var massPycnometerSoilWater: String = "", // M3
    var massDrySoil: String = "",           // Mo
    var temperature: Double = 20.0          // C
)

// 🟢 نموذج بيانات الركام الخشن (اختياري للمستقبل)
@Serializable
data class GsCoarseSoilData(
    var massDry: String = "",
    var massSSD: String = "",
    var massSubmerged: String = ""
)

// 🟢 نموذج النتائج
@Serializable
data class GsResult(
    val specificGravity: Double = 0.0,
    val specificGravitySSD: Double? = null,
    val absorption: Double? = null,
    val waterTemp: Double = 20.0,
    val kFactor: Double = 1.0
)

// 🟢 كيان قاعدة البيانات
@Entity(
    tableName = "gs_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class SpecificGravityReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var testType: GsTestType = GsTestType.FINE_SOIL,

    // يمكن أن يحتوي التقرير على بيانات ناعمة أو خشنة
    var fineData: GsFineSoilData? = GsFineSoilData(),
    var coarseData: GsCoarseSoilData? = null,

    var result: GsResult? = null
)