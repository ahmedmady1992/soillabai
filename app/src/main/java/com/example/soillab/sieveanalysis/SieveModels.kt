@file:OptIn(InternalSerializationApi::class)

package com.example.soillab.sieveanalysis

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.soillab.data.RoomConverters
// 🟢 استيراد TestInfo الموحد من data
import com.example.soillab.data.TestInfo
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// =========================================================================
// 🗃️ 1. Room Entity
// =========================================================================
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
    val testInfo: TestInfo = TestInfo(), // نستخدم الكلاس الموحد

    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<Sieve> = emptyList(),
    val result: SieveCalculationResult? = null,
    val isSyncPending: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// =========================================================================
// 🟢 2. Sieve Definition (التعريف الوحيد والمعتمد)
// =========================================================================
@Serializable
data class Sieve(
    val id: String = UUID.randomUUID().toString(),
    val sizeMm: Double,          // قطر فتحة المنخل
    val name: String,            // اسم المنخل
    val retainedWeight: String = "", // الوزن المحجوز (String للإدخال)
    val cumulativeRetained: Double = 0.0,
    val percentRetained: Double = 0.0,
    val percentPassing: Double = 0.0,
    val isPan: Boolean = false   // هل هو الوعاء؟
) {
    fun getRetainedDouble(): Double = retainedWeight.toDoubleOrNull() ?: 0.0
}

// =========================================================================
// ⚙️ 3. Configuration
// =========================================================================
@Serializable
data class ClassificationParameters(
    val initialWeight: String = "1000",
    val weighingMethod: WeighingMethod = WeighingMethod.CUMULATIVE,
    val isWashed: Boolean = false,
    val dryWeightAfterWash: String = "",
    val liquidLimit: String = "",
    val plasticLimit: String = ""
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

// =========================================================================
// 📤 4. Results
// =========================================================================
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
    val validationWarnings: List<String> = emptyList(),
    val isPassingQualityControl: Boolean = true
)

@Serializable
data class SoilClassificationResult(
    val aashto: AASHTOResult = AASHTOResult(),
    val uscs: USCSResult = USCSResult(),
    val aiCommentaryResId: Int = 0,
    val customCommentary: String = ""
)

@Serializable
data class AASHTOResult(
    val group: String = "N/A",
    val groupIndex: Double = 0.0,
    val description: String = ""
) {
    val groupIndexDisplay: Int get() = if (groupIndex < 0) 0 else kotlin.math.round(groupIndex).toInt()
    val groupName: String get() = if (group != "N/A") "$group(${groupIndexDisplay})" else group
}

@Serializable
data class USCSResult(
    val groupSymbol: String = "N/A",
    val groupName: String = "Unclassified"
)

// =========================================================================
// 📏 5. Specifications (حل مشكلة Unresolved Reference)
// =========================================================================
@Serializable
data class SieveSpecification(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val limits: List<SieveSpecLimit>,
    val isCustom: Boolean = true,
    val description: String = ""
)

@Serializable
data class SieveSpecLimit(
    val sieveOpening: Double, // حجم فتحة المنخل
    val minPassing: Double,   // الحد الأدنى للمرور
    val maxPassing: Double    // الحد الأقصى للمرور
)