@file:OptIn(InternalSerializationApi::class)

package com.example.soillab.sieveanalysis

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.soillab.data.RoomConverters
import com.example.soillab.data.TestInfo
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(
    tableName = "sieve_reports",
    indices = [Index(value = ["boreholeId"])]
)
@TypeConverters(RoomConverters::class)
@Serializable
data class SieveAnalysisReport(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val boreholeId: String,
    @Embedded
    val testInfo: TestInfo = TestInfo(),
    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<Sieve> = emptyList(),
    val result: SieveCalculationResult? = null,
    val selectedSpecId: String? = null, // ID للمواصفة المختارة
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class Sieve(
    val id: String = UUID.randomUUID().toString(),
    val sizeMm: Double,
    val name: String,
    val retainedWeight: String = "",
    val cumulativeRetained: Double = 0.0,
    val percentRetained: Double = 0.0,
    val percentPassing: Double = 0.0,
    val isPan: Boolean = false
) {
    fun getRetainedDouble(): Double = retainedWeight.toDoubleOrNull() ?: 0.0
}

@Serializable
data class ClassificationParameters(
    val initialWeight: String = "1000",
    val weighingMethod: WeighingMethod = WeighingMethod.CUMULATIVE,
    val isWashed: Boolean = false,
    val dryWeightAfterWash: String = "",
    val liquidLimit: String = "",
    val plasticLimit: String = "",
    val sampleType: SampleType = SampleType.SOIL // 🟢 جديد: نوع العينة
) {
    fun getInitialWeightDouble(): Double = initialWeight.toDoubleOrNull() ?: 0.0
    fun getWashWeightDouble(): Double = dryWeightAfterWash.toDoubleOrNull() ?: 0.0
    fun getLL(): Double = liquidLimit.toDoubleOrNull() ?: 0.0
    fun getPL(): Double = plasticLimit.toDoubleOrNull() ?: 0.0
    fun getPI(): Double = if (getLL() > 0 && getPL() > 0) (getLL() - getPL()).coerceAtLeast(0.0) else 0.0
}

@Serializable
enum class WeighingMethod { CUMULATIVE, INDIVIDUAL }

@Serializable
enum class SampleType { SOIL, AGGREGATE }

@Serializable
data class SieveCalculationResult(
    val totalWeightOriginal: Double = 0.0,
    val totalWeightRetained: Double = 0.0,
    val washLoss: Double = 0.0,
    val errorPercent: Double = 0.0,
    val sieves: List<Sieve> = emptyList(),
    val percentGravel: Double = 0.0,
    val percentSand: Double = 0.0,
    val percentFines: Double = 0.0,
    val d10: Double? = null,
    val d30: Double? = null,
    val d60: Double? = null,
    val cu: Double? = null,
    val cc: Double? = null,
    val finenessModulus: Double? = null,
    val classification: SoilClassificationResult? = null,
    val specCheck: SpecificationCheckResult? = null, // 🟢 جديد: نتيجة فحص المواصفة
    val validationWarnings: List<String> = emptyList(),
    val isPassingQualityControl: Boolean = true
)

@Serializable
data class SoilClassificationResult(
    val aashto: AASHTOResult = AASHTOResult(),
    val uscs: USCSResult = USCSResult(),
    val customCommentary: String = ""
)

@Serializable
data class AASHTOResult(
    val group: String = "N/A",
    val groupIndex: Double = 0.0,
    val descriptionResId: Int = 0,
    val descriptionFallback: String = ""
) {
    val groupIndexDisplay: Int get() = if (groupIndex < 0) 0 else kotlin.math.round(groupIndex).toInt()
    val groupName: String get() = if (group != "N/A") "$group(${groupIndexDisplay})" else group
}

@Serializable
data class USCSResult(
    val groupSymbol: String = "N/A",
    val groupNameResId: Int = 0,
    val groupNameFallback: String = "Unclassified"
)

// --- Specifications Models ---

@Serializable
data class SieveSpecification(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val limits: List<SpecLimit>,
    val isCustom: Boolean = false,
    val category: String = "General" // e.g., ASTM, AASHTO, Custom
)

@Serializable
data class SpecLimit(
    val sizeMm: Double,
    val minPassing: Double, // الحد الأدنى للمار (مثلاً 80%)
    val maxPassing: Double  // الحد الأقصى للمار (مثلاً 100%)
)

@Serializable
data class SpecificationCheckResult(
    val isPassing: Boolean,
    val failedSieves: List<String> // أسماء المناخل التي فشلت
)