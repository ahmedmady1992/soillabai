@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.fwd

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo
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
    indices = [Index(value = ["projectId"])] // FWD عادة يرتبط بالمشروع (الطريق) وليس بجسّة محددة، أو يمكن ربطه بجسّة
)
@Serializable
data class FwdReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String = "", // أو boreholeId حسب التصميم، سنستخدم projectId هنا للطرق
    val boreholeId: String = "", // للإبقاء على التوافق مع الواجهات الأخرى
    @Embedded val testInfo: TestInfo = TestInfo(),
    val data: FwdData = FwdData(),
    val readings: List<FwdSensorReading> = emptyList(),
    val result: FwdResult? = null
)