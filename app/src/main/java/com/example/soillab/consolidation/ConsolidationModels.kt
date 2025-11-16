@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.consolidation

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.*
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- (إضافة جديدة) نماذج اختبار الانضغاط (ASTM D2435) ---
@Entity(
    tableName = "consolidation_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class ConsolidationTestReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: ConsolidationData = ConsolidationData(),
    var result: ConsolidationResult? = null
)

@Serializable
data class ConsolidationData(
    var sampleHeight: String = "25.4", // mm
    var sampleDiameter: String = "63.5", // mm
    var specificGravity: String = "2.70",
    var initialMoisture: String = "", // %
    var finalMoisture: String = "", // %
    var readings: List<ConsolidationReading> = listOf(
        ConsolidationReading(pressure = "25"),
        ConsolidationReading(pressure = "50"),
        ConsolidationReading(pressure = "100"),
        ConsolidationReading(pressure = "200"),
        ConsolidationReading(pressure = "400"),
        ConsolidationReading(pressure = "800")
    )
)

@Serializable
data class ConsolidationReading(
    var pressure: String = "", // kPa
    var finalDialReading: String = "" // mm
)

@Serializable
data class ConsolidationResult(
    var initialVoidRatio: Double = 0.0,
    var compressionIndex: Double = 0.0, // Cc
    var recompressionIndex: Double = 0.0, // Cr
    var preconsolidationPressure: Double = 0.0, // Pc
    var logPressureVoidRatioPoints: List<FloatPair> = emptyList() // (x=log(P), y=e)
)
// --- (نهاية الإضافة) ---