package com.example.soillab.sieveanalysis

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.soillab.data.RoomConverters
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * نموذج البيانات الكامل لاختبار التدرج الحبيبي
 * المهندس أحمد: تم اعتماد الهيكل الذي طلبته لدعم التصنيف والمواصفات
 */
@Entity(
    tableName = "sieve_reports",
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
@TypeConverters(RoomConverters::class)
@Serializable
data class SieveAnalysisReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null, // Made nullable

    @Embedded(prefix = "info_")
    val testInfo: TestInfo = TestInfo(),

    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<Sieve> = emptyList(),
    val result: SieveCalculationResult? = null,
    val selectedSpecId: String? = null,

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class Sieve(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val sizeMm: Double = 0.0,
    val retainedWeight: String = "", // إدخال نصي لتسهيل التعامل في الواجهة
    val isPan: Boolean = false,

    // النتائج المحسوبة
    val cumulativeRetained: Double = 0.0,
    val percentRetained: Double = 0.0,
    val percentPassing: Double = 0.0
) {
    fun getRetainedDouble(): Double = retainedWeight.toDoubleOrNull() ?: 0.0
}

@Serializable
data class ClassificationParameters(
    val initialWeight: String = "",
    val isWashed: Boolean = false,
    val dryWeightAfterWash: String = "",
    val sampleType: SampleType = SampleType.SOIL,
    val weighingMethod: WeighingMethod = WeighingMethod.INDIVIDUAL,

    // ضرورية جداً للتصنيف (USCS/AASHTO)
    val liquidLimit: String = "",
    val plasticLimit: String = ""
) {
    fun getInitialWeightDouble(): Double = initialWeight.toDoubleOrNull() ?: 0.0
    fun getDryWeightAfterWashDouble(): Double = dryWeightAfterWash.toDoubleOrNull() ?: 0.0

    fun getLL(): Double = liquidLimit.toDoubleOrNull() ?: 0.0
    fun getPI(): Double {
        val ll = getLL()
        val pl = plasticLimit.toDoubleOrNull() ?: 0.0
        return if (ll > 0 && pl > 0) (ll - pl).coerceAtLeast(0.0) else 0.0
    }
}

@Serializable
enum class SampleType { SOIL, AGGREGATE }

@Serializable
enum class WeighingMethod { INDIVIDUAL, CUMULATIVE }

@Serializable
data class SieveCalculationResult(
    val totalWeightOriginal: Double = 0.0,
    val totalWeightRetained: Double = 0.0,
    val washLoss: Double = 0.0,
    val errorPercent: Double = 0.0, // للفحص الفني (يجب أن يكون < 0.3% للركام)
    val sieves: List<Sieve> = emptyList(),

    val percentGravel: Double = 0.0,
    val percentSand: Double = 0.0,
    val percentFines: Double = 0.0,

    // المعاملات الهندسية
    val d10: Double? = null,
    val d30: Double? = null,
    val d60: Double? = null,
    val cu: Double? = null,
    val cc: Double? = null,
    val finenessModulus: Double? = null,

    val classification: SoilClassificationResult? = null,
    val specCheck: SpecificationCheckResult? = null,
    val isPassingQualityControl: Boolean = true
)

@Serializable
data class SoilClassificationResult(
    val uscs: USCSResult = USCSResult(),
    val aashto: AASHTOResult = AASHTOResult(),
    val customCommentary: String = ""
)

@Serializable
data class USCSResult(
    val groupSymbol: String = "N/A", // مثل GW, CL, SW-SM
    val groupNameResId: Int = 0,
    val groupNameFallback: String = "" // مثل Well-graded Gravel
)

@Serializable
data class AASHTOResult(
    val groupName: String = "N/A", // مثل A-1-a
    val groupIndex: Double = 0.0,
    val descriptionResId: Int = 0,
    val descriptionFallback: String = ""
)

@Serializable
data class SieveSpecification(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val limits: List<SpecLimit>,
    val category: String = "General",
    val isCustom: Boolean = false
)

@Serializable
data class SpecLimit(
    val sizeMm: Double,
    val minPassing: Double,
    val maxPassing: Double
)

@Serializable
data class SpecificationCheckResult(
    val isPassing: Boolean,
    val failedSieves: List<String> // قائمة بالمناخل التي فشلت
)
