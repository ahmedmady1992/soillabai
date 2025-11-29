@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.hydrometer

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

// --- (إضافة جديدة) نماذج اختبار الهيدروميتر (ASTM D7928) ---
// 🟢 (جديد) نوع الهيدروميتر
@Serializable
enum class HydrometerType { H151, H152 }

@Entity(
    tableName = "hydrometer_reports",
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
data class HydrometerReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to avoid FK errors
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var data: HydrometerData = HydrometerData(),
    var result: HydrometerResult? = null
)

@Serializable
data class HydrometerData(
    // 🟢 (جديد) إضافة الحقول من ViewModel القديم
    var hydrometerType: HydrometerType = HydrometerType.H152,
    var soilWeight: String = "", // Ws
    var specificGravity: String = "2.65", // Gs
    var hygroscopicMoisture: String = "0.0", // w
    var dispersingAgentCorrection: String = "0.0", // Cd (أو a)
    var meniscusCorrection: String = "0.0", // Cm
    var zeroCorrection: String = "0.0", // Cz
    var testTemperature: String = "20.0", // درجة حرارة المعايرة
    // 🟢 (تصحيح) تغيير اسم القائمة
    var hydrometerReadings: List<HydrometerReadingPoint> = emptyList()
)

@Serializable
data class HydrometerReadingPoint(
    var id: Int = (Math.random() * 10000).toInt(),
    var elapsedTime: String = "", // t (in minutes)
    var hydrometerReading: String = "", // R
    var temperature: String = "" // T (°C)
)

@Serializable
data class HydrometerResult(
    // 🟢 (تصحيح) تغيير اسم القائمة
    var hydrometerResultPoints: List<HydrometerResultPoint> = emptyList()
)

@Serializable
data class HydrometerResultPoint(
    // 🟢 (تصحيح) يجب أن يكون نوع القراءة هو HydrometerReadingPoint
    val reading: HydrometerReadingPoint,
    val correctedReading: Double, // Rc
    val effectiveDepth: Double, // L
    val particleDiameter: Double, // D (mm)
    val percentFiner: Double, // P (%)
    val viscosity: Double, // إتا (لحساب K)
    val K: Double // ثابت (لحساب D)
)
// --- (نهاية الإضافة) ---
