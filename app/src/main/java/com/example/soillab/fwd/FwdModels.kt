@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.fwd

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

@Serializable
data class FwdData(
    var plateRadius: String = "300", // القيمة الافتراضية
    var appliedLoad: String = "40"   // القيمة الافتراضية (kN)
)

@Serializable
data class FwdSensorReading(
    var offsetMm: String = "",
    var deflectionMicrons: String = ""
)

@Serializable
data class FwdResult(
    val elasticModulus: Double = 0.0, // MPa
    val subgradeModulus: Double = 0.0 // MPa (اختياري)
)

@Entity(
    tableName = "fwd_reports",
    indices = [Index(value = ["boreholeId"])], // 🟢 تعديل الفهرس ليتطابق مع المفتاح الخارجي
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
data class FwdReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boreholeId: String = "",
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val data: FwdData = FwdData(),
    val readings: List<FwdSensorReading> = emptyList(),
    val result: FwdResult? = null
)
