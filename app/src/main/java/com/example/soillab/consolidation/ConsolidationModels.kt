@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.consolidation

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- (إضافة جديدة) نماذج اختبار الانضغاط (ASTM D2435) ---
@Entity(
    tableName = "consolidation_test_reports",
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
data class ConsolidationTestReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to avoid FK errors
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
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
) {
    companion object {
        fun getExampleData(): ConsolidationData {
            return ConsolidationData(
                sampleHeight = "25.4",
                sampleDiameter = "63.5",
                specificGravity = "2.70",
                initialMoisture = "25.0",
                finalMoisture = "20.0",
                readings = listOf(
                    ConsolidationReading(pressure = "10", finalDialReading = "10.00"),
                    ConsolidationReading(pressure = "20", finalDialReading = "9.80"),
                    ConsolidationReading(pressure = "40", finalDialReading = "9.50"),
                    ConsolidationReading(pressure = "80", finalDialReading = "9.00"),
                    ConsolidationReading(pressure = "160", finalDialReading = "8.20"),
                    ConsolidationReading(pressure = "320", finalDialReading = "7.00"),
                    ConsolidationReading(pressure = "640", finalDialReading = "5.50"),
                    ConsolidationReading(pressure = "1280", finalDialReading = "4.00"),
                    ConsolidationReading(pressure = "640", finalDialReading = "4.20"), // Unloading
                    ConsolidationReading(pressure = "320", finalDialReading = "4.50"),
                    ConsolidationReading(pressure = "160", finalDialReading = "4.90")
                )
            )
        }
    }
}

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
