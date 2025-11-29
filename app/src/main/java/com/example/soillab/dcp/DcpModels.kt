@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.dcp

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// 🟢 تم تعديل أسماء المتغيرات لتوضيح أنها تراكمية (كما يتوقعها ملف Logic)
@Serializable
data class DcpReadingPoint(
    var cumulativeBlows: String = "",          // عدد الضربات التراكمي
    var cumulativePenetration: String = "",    // الاختراق التراكمي (مم)
    var cumulativeDepth: Double = 0.0          // (اختياري) للتخزين الإضافي
)

@Serializable
data class DcpLayerResult(
    val depthStart: Double = 0.0,
    val depthEnd: Double = 0.0,
    val avgDcpIndex: Double = 0.0, // mm/blow
    val estimatedCbr: Double = 0.0 // نسبة CBR التقديرية
)

@Serializable
data class DcpResult(
    val layers: List<DcpLayerResult> = emptyList(),
    val totalDepth: Double = 0.0
)

@Entity(
    tableName = "dcp_reports",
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
data class DcpReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null, // Made nullable to avoid FK errors
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val readings: List<DcpReadingPoint> = emptyList(),
    val result: DcpResult? = null
)
