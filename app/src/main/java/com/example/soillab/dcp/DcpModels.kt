@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.dcp

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.*
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- نماذج اختبار الاختراق الديناميكي (DCP) (ASTM D6951) ---
@Entity(
    tableName = "dcp_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class DcpReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // يُستخدم كنقطة مرجعية
    @Embedded var testInfo: TestInfo = TestInfo(), // لتخزين الموقع، التاريخ
    var readings: List<DcpReadingPoint> = listOf(DcpReadingPoint(cumulativeBlows = "0", cumulativePenetration = "0")),
    var result: DcpResult? = null
)

@Serializable
data class DcpReadingPoint(
    var id: Int = (Math.random() * 10000).toInt(),
    var cumulativeBlows: String = "",
    var cumulativePenetration: String = "" // (mm)
)

@Serializable
data class DcpResult(
    val startDepth: Double,
    val endDepth: Double,
    val dcpIndex: Double, // (mm/blow)
    val estimatedCbr: Double, // (%),
    val layers: List<DcpLayerResult> = emptyList()
)

@Serializable
data class DcpLayerResult(
    val startDepth: Double,
    val endDepth: Double,
    val dcpIndex: Double, // (mm/blow)
    val estimatedCbr: Double // (%)
)