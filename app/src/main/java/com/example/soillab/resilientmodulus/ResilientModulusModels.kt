@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.resilientmodulus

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

// --- نماذج معامل المرونة (Resilient Modulus) ---
@Serializable
enum class ModulusTestType { SUBGRADE, BASE_AGGREGATE }

@Serializable
data class ModulusTestPoint(
    val sequenceNo: Int, // رقم التسلسل (1-15)
    val confiningStress: Double, // (kPa) الإجهاد الحاصر
    val cyclicStress: Double, // (kPa) الإجهاد الدوري
    var resilientDeformation_mm: String = "" // (mm) التشوه المرن (مدخل من المستخدم)
)

@Serializable
data class CalculatedMrPoint(
    val bulkStress_kPa: Double, // الإجهاد الكلي (Theta = 3*σ_c + σ_d)
    val mr_MPa: Double // معامل المرونة المحسوب (Mr)
)

@Serializable
data class ResilientModulusResult(
    val calculatedPoints: List<CalculatedMrPoint>, // النقاط المحسوبة (لرسم Log-Log)
    val k1: Double, // معامل K1 (من الانحدار)
    val k2: Double, // معامل K2 (من الانحدار)
    val rSquared: Double // معامل التحديد R²
)

@Entity(
    tableName = "resilient_modulus_reports",
    indices = [Index(value = ["boreholeId"])], // فهرس للبحث السريع باستخدام معرف الجسّة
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
data class ResilientModulusReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to avoid FK errors
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: ModulusTestType = ModulusTestType.SUBGRADE,
    var data: List<ModulusTestPoint> = emptyList(),
    var result: ResilientModulusResult? = null
)
