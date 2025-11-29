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
    // الفهرس يعمل لأن العمود projectId سيتم إنشاؤه من داخل testInfo
    indices = [Index(value = ["projectId"])]
)
@Serializable
data class FwdReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),

    // 🟢 (تصحيح) تم حذف projectId لأنه موجود بالفعل داخل testInfo
    // val projectId: String = "", <--- تم الحذف

    // نبقي على boreholeId لأنه المفتاح الخارجي للربط، و TestInfo يحتوي على boreholeNo (نصي) وليس المعرف
    val boreholeId: String = "",

    @Embedded val testInfo: TestInfo = TestInfo(),
    val data: FwdData = FwdData(),
    val readings: List<FwdSensorReading> = emptyList(),
    val result: FwdResult? = null
) {
    // خاصية مساعدة للوصول السريع لـ projectId من داخل testInfo
    val projectId: String get() = testInfo.projectId
}