@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.liquidlimittest

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.*
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.util.UUID

// --- نماذج بيانات حدود أتربرج ---
@Entity(tableName = "atterberg_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class AtterbergReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    var llSamples: List<LiquidLimitSample> = emptyList(),
    var plSamples: List<PlasticLimitSample> = emptyList(),
    var calculationResult: CalculationResult? = null
) {
    @Ignore
    @Transient
    val summary: AtterbergReportSummary = AtterbergReportSummary(
        id = id,
        boreholeNo = testInfo.boreholeNo,
        sampleNo = testInfo.sampleNo,
        testDate = testInfo.testDate,
        liquidLimit = calculationResult?.liquidLimit,
        plasticityIndex = calculationResult?.plasticityIndex,
        soilClassification = calculationResult?.soilClassification ?: "N/A"
    )
}

@Serializable
data class LiquidLimitSample(
    var id: Int = 0,
    var blows: String = "",
    var waterContent: String = ""
)

@Serializable
data class PlasticLimitSample(
    var id: Int = 0,
    var waterContent: String = ""
)

@Serializable
data class DataPoint(
    var blows: Float = 0f,
    var waterContent: Float = 0f
)

@Serializable
data class CalculationResult(
    var liquidLimit: Float? = null,
    var plasticLimit: Float? = null,
    var plasticityIndex: Float? = null,
    var points: List<DataPoint> = emptyList(),
    // 🟢 (التصحيح) استخدام DataPoint بدلاً من Entry
    var bestFitLine: List<DataPoint> = emptyList(),
    var isNonPlastic: Boolean = false,
    var soilClassification: String = "N/A",
    var advancedAnalysis: AdvancedClassificationResult? = null,
    var calculationMethod: String = "Standard Flow Curve",
    var correlationCoefficient: Float? = null
)

@Serializable
data class AtterbergReportSummary(
    var id: String = "",
    var boreholeNo: String = "",
    var sampleNo: String = "",
    var testDate: String = "",
    var liquidLimit: Float? = null,
    var plasticityIndex: Float? = null,
    var soilClassification: String = ""
)

data class ExampleAtterbergData(
    val descriptionResId: Int,
    val llSamples: List<LiquidLimitSample>,
    val plSamples: List<PlasticLimitSample>
)