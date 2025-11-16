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

// --- (إضافة جديدة) نماذج اختبار الانحراف الساقط (FWD) ---
@Entity(
    tableName = "fwd_reports",
    indices = [Index(value = ["projectId"])] // FWD عادة ما يكون على مستوى المشروع
)
@Serializable
data class FwdReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var projectId: String = "", // مربوط بالمشروع
    @Embedded var testInfo: TestInfo = TestInfo(), // للموقع، التاريخ
    var data: FwdData = FwdData()
    // النتائج يمكن أن تكون معقدة (Back-calculation)، لذا نكتفي بالبيانات الخام الآن
)

@Serializable
data class FwdData(
    var load: String = "40", // (kN)
    var plateRadius: String = "150", // (mm)
    var sensorReadings: List<FwdSensorReading> = listOf(
        FwdSensorReading(distance = "0"), FwdSensorReading(distance = "200"),
        FwdSensorReading(distance = "300"), FwdSensorReading(distance = "450"),
        FwdSensorReading(distance = "600"), FwdSensorReading(distance = "900")
    )
)

@Serializable
data class FwdSensorReading(
    var id: Int = (Math.random() * 10000).toInt(),
    var distance: String = "",
    var deflection: String = "" // (microns)
)
// --- (نهاية الإضافة) ---