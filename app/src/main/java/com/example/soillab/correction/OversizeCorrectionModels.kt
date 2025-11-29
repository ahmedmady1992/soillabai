@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.correction

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- NEW Structured Entity ---

@Entity(
    tableName = "oversize_correction_tests",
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
data class OversizeCorrectionTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded(prefix = "data_") var data: OversizeCorrectionData = OversizeCorrectionData(),
    @Embedded(prefix = "result_") var result: OversizeCorrectionResult? = null
)

// --- Embedded Data Classes ---

@Serializable
data class OversizeCorrectionData(
    var percentFine: String = "",
    var fineDryDensity: String = "",
    var fineWaterContent: String = "",
    var coarseSpecGravity: String = "2.65",
    var coarseWaterContent: String = "1.0",
    var unitWeightWater: String = "1.0"
)

@Serializable
data class OversizeCorrectionResult(
    val percentFine: Double,
    val percentCoarse: Double,
    val correctedDryDensity: Double,
    val correctedWaterContent: Double
)

// --- POJO for grouping ---
data class OversizeCorrectionTestWithDetails(
    @Embedded
    val test: OversizeCorrectionTest
)

data class OversizeCorrectionReport(
    val id: String,
    val boreholeId: String,
    val testInfo: TestInfo,
    val data: OversizeCorrectionData,
    val result: OversizeCorrectionResult?
)
