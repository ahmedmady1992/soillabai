@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.proctor

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.R
import com.example.soillab.data.*
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- نماذج اختبار بروكتور ---
enum class ProctorTestType(val displayNameResId: Int) {
    STANDARD(R.string.proctor_standard),
    MODIFIED(R.string.proctor_modified)
}

@Entity(tableName = "proctor_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class ProctorReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var parameters: ProctorTestParameters = ProctorTestParameters(),
    var result: ProctorResult? = null
)

@Serializable
data class ProctorTestParameters(
    @Embedded var testInfo: TestInfo = TestInfo(),
    var testType: ProctorTestType = ProctorTestType.STANDARD,
    var moldWeight: String = "",
    var moldVolume: String = "",
    var specificGravity: String = "2.70"
)

@Serializable
data class ProctorDataPoint(
    var moistureContent: Double = 0.0,
    var wetDensity: Double = 0.0,
    var dryDensity: Double = 0.0
)

@Serializable
data class ProctorResult(
    var points: List<ProctorDataPoint> = emptyList(),
    var maxDryDensity: Float = 0f,
    var optimumMoistureContent: Float = 0f,
    var fittedCurvePoints: List<FloatPair> = emptyList(),
    var zavCurvePoints: List<FloatPair> = emptyList(),
    var ninetyFivePercentMDD: Float = 0f,
    // 🟢 (تصحيح) إضافة قيم افتراضية للمُنشئ
    var achievableDryDensity: Float? = null,
    var compactionBand: MoistureRange? = null,
    var predictedSoakedCBR: Float? = null,
    var swellPotential: SwellPotential? = null
)

data class ExampleProctorData(
    val parameters: ProctorTestParameters,
    val points: List<ProctorDataPoint>,
    val descriptionResId: Int
)