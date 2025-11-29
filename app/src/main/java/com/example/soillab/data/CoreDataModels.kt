@file:OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)

package com.example.soillab.data

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.R
import kotlinx.serialization.Contextual
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.encoding.encodeStructure
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// =========================================================================
// 🏗️ 1. Main Database Entities (الجداول الرئيسية)
// =========================================================================

@Entity(tableName = "projects")
@Serializable
data class Project(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var client: String = "",
    var location: String = "",
    var consultant: String = "",
    var contractor: String = "",
    var description: String = "",
    var startDate: String = "", // Added back for compatibility
    var dateCreated: String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date()),
    val createdAt: Long = System.currentTimeMillis() // Added back for compatibility
)

@Entity(
    tableName = "boreholes",
    indices = [Index(value = ["projectId"])],
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class Borehole(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    var name: String = "",
    var depth: Double = 0.0,
    var waterLevel: Double? = null,
    var latitude: Double? = null, // Changed default to null for compatibility
    var longitude: Double? = null, // Changed default to null for compatibility
    var elevation: Double = 0.0,
    var notes: String = "", // Added back for compatibility
    var dateCreated: String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
)

@Entity(tableName = "custom_specifications")
@Serializable
data class Specification(
    @PrimaryKey
    var id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var nameResId: Int = 0,
    var limits: List<SpecificationLimit> = emptyList(),
    var isCustom: Boolean = false
)

// =========================================================================
// 📝 2. Shared Data Models (نماذج البيانات المشتركة)
// =========================================================================

@Serializable
data class TestInfo(
    val projectId: String = "", // Added back
    val sampleId: String = "", // Added back
    var boreholeNo: String = "",
    var sampleNo: String = "",
    var sampleDescription: String = "",
    var depth: String = "",          // النص المدخل (مثلاً: "1.5 - 3.0m")
    var description: String = "",    // الوصف الهندسي
    var date: String = "", // Added back
    var testDate: String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date()),
    var testedBy: String = "",
    var checkedBy: String = "",
    // حقول إضافية للمنطق الهندسي (اختياري)
    var depthFrom: Double = 0.0,
    var depthTo: Double = 0.0
)

@Serializable
data class SpecificationLimit(
    var name: String = "", // Added back for compatibility
    var min: Double? = null, // Added back for compatibility
    var max: Double? = null, // Added back for compatibility
    var unit: String = "", // Added back for compatibility
    var sieveOpening: Double = 0.0,
    var minPassing: Float = 0f,
    var maxPassing: Float = 100f
)

/**
 * النموذج الموحد للمنخل المستخدم في جميع أنحاء التطبيق.
 */
@Serializable
data class Sieve(
    val name: String,
    val opening: Double, // الحجم بالملم
    val retainedWeight: String = "", // الإدخال كنص
    val cumulativeRetained: Double = 0.0, // نتيجة
    val percentPassing: Double = 0.0, // نتيجة
    val percentRetained: Double = 0.0, // نتيجة
    val specMin: Double? = null, // للمقارنة بالمواصفات
    val specMax: Double? = null
) {
    companion object {
        fun standardSet(): List<Sieve> = listOf(
            Sieve("3\"", 75.0), Sieve("2\"", 50.0), Sieve("1 1/2\"", 37.5),
            Sieve("1\"", 25.0), Sieve("3/4\"", 19.0), Sieve("1/2\"", 12.5),
            Sieve("3/8\"", 9.5), Sieve("No. 4", 4.75), Sieve("No. 10", 2.00),
            Sieve("No. 40", 0.425), Sieve("No. 200", 0.075), Sieve("Pan", 0.0)
        )
        fun aggregateSet(): List<Sieve> = listOf(
            Sieve("1 1/2\"", 37.5), Sieve("1\"", 25.0), Sieve("3/4\"", 19.0),
            Sieve("1/2\"", 12.5), Sieve("3/8\"", 9.5), Sieve("No. 4", 4.75),
            Sieve("No. 8", 2.36), Sieve("Pan", 0.0)
        )
    }
}

@Serializable
data class FloatPair(
    var mc: Float = 0f,
    var dd: Float = 0f
)

@Serializable
data class DataPoint(val x: Double, val y: Double) // Added back

@Serializable
data class MoistureRange(
    var minMc: Float = 0f,
    var maxMc: Float = 0f,
    val min: Float = 0f, // Added back
    val max: Float = 0f  // Added back
)

// =========================================================================
// 🧠 3. Advanced Analysis Models (نماذج التحليل الذكي)
// =========================================================================

@Serializable
data class AdvancedClassificationResult(
    var basicClassification: USCSClassification = USCSClassification(),
    var behaviorAnalysis: SoilBehaviorAnalysis = SoilBehaviorAnalysis(),
    var engineeringProperties: EngineeringProperties = EngineeringProperties(),
    var constructionRecommendations: List<ConstructionRecommendation> = emptyList(),
    var qualityAssessment: QualityAssessment = QualityAssessment(),
    // Legacy fields for compatibility
    val mainClassification: String = "",
    val secondaryClassification: String? = null,
    val description: String = "",
    val swellPotential: SwellPotential = SwellPotential.LOW,
    val frostSusceptibility: FrostSusceptibility = FrostSusceptibility.NONE,
    val compressibility: Compressibility = Compressibility.LOW,
    val drainageCharacteristics: String = "",
    val suitabilityForRoads: String = ""
)

@Serializable
data class USCSClassification(
    var nameResId: Int = 0,
    var descriptionResId: Int = 0,
    var symbol: String = "",
    var confidence: Float = 0f
)

@Serializable
data class SoilBehaviorAnalysis(
    var swellPotential: SwellPotential = SwellPotential.LOW,
    var compressibility: Compressibility = Compressibility.LOW,
    var permeability: Permeability = Permeability.LOW,
    var frostSusceptibility: FrostSusceptibility = FrostSusceptibility.NONE,
    var shearStrength: ShearStrength = ShearStrength.LOW
)

@Serializable
data class EngineeringProperties(
    @Contextual var estimatedFrictionAngle: ClosedRange<Float> = 0f..0f,
    @Contextual var estimatedCohesion: ClosedRange<Float> = 0f..0f,
    @Contextual var compressionIndex: ClosedRange<Float> = 0f..0f,
    @Contextual var elasticModulus: ClosedRange<Float> = 0f..0f
)

@Serializable
data class ConstructionRecommendation(
    var categoryResId: Int = 0,
    var recommendationResId: Int = 0,
    var priority: Priority = Priority.LOW,
    var technicalBasis: String = "",
    val category: String = "", // Added back
    val recommendation: String = "" // Added back
)

@Serializable
data class QualityAssessment(
    var dataQuality: DataQuality = DataQuality.FAIR,
    var calculationReliability: ReliabilityLevel = ReliabilityLevel.MEDIUM,
    var complianceWithStandards: ComplianceLevel = ComplianceLevel.PARTIAL,
    var recommendationsForImprovement: List<Int> = emptyList()
)

// =========================================================================
// 🏷️ 4. Enums (التعدادات)
// =========================================================================

@Serializable
enum class SwellPotential { VERY_LOW, LOW, MEDIUM, HIGH, VERY_HIGH }

@Serializable
enum class Compressibility { NEGLIGIBLE, VERY_LOW, LOW, MEDIUM, HIGH, VERY_HIGH } // Merged

@Serializable
enum class Permeability { VERY_LOW, LOW, MEDIUM, HIGH, VERY_HIGH }

enum class SampleType(val displayNameResId: Int) {
    SOIL(R.string.sample_type_soil),
    AGGREGATE(R.string.sample_type_aggregate)
}

@Serializable
enum class FrostSusceptibility { NONE, VERY_LOW, LOW, MEDIUM, HIGH, VERY_HIGH }

@Serializable
enum class ShearStrength { VERY_SOFT, VERY_LOW, SOFT, LOW, FIRM, MEDIUM, STIFF, HIGH, VERY_STIFF, HARD, VERY_HIGH } // Merged

@Serializable
enum class Priority { LOW, MEDIUM, HIGH, CRITICAL }

@Serializable
enum class DataQuality { EXCELLENT, GOOD, FAIR, POOR, UNACCEPTABLE, UNUSABLE } // Merged

@Serializable
enum class ReliabilityLevel { VERY_HIGH, HIGH, MEDIUM, LOW, VERY_LOW }

@Serializable
enum class ComplianceLevel { PASS, FAIL, FULL, PARTIAL, MINIMAL, NON_COMPLIANT, UNKNOWN } // Merged

@Serializable
enum class SeverityLevel { LOW, MEDIUM, HIGH, CRITICAL }

// =========================================================================
// ✅ 5. Validation Models (التحقق من الصحة)
// =========================================================================

@Serializable
data class ValidationResult(
    var isValid: Boolean = false,
    var warnings: List<ValidationWarning> = emptyList(),
    var errors: List<ValidationError> = emptyList(),
    val qualityScore: Int = 100, // Added back
    val dataQuality: DataQuality = DataQuality.GOOD // Added back
)

@Serializable
data class ValidationWarning(
    var code: String = "",
    var message: String = "",
    var severity: SeverityLevel = SeverityLevel.LOW
)

@Serializable
data class ValidationError(
    var code: String = "",
    var message: String = "",
    var field: String? = "" // Changed to nullable string for compatibility
)

// =========================================================================
// 🛠️ 6. Helpers & Serializers (المساعدات والمسلسلات)
// =========================================================================

object ClosedFloatRangeSerializer : KSerializer<ClosedRange<Float>> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("ClosedFloatRange") {
        element<Float>("start")
        element<Float>("endInclusive")
    }

    override fun serialize(encoder: Encoder, value: ClosedRange<Float>) {
        encoder.encodeStructure(descriptor) {
            encodeFloatElement(descriptor, 0, value.start)
            encodeFloatElement(descriptor, 1, value.endInclusive)
        }
    }

    override fun deserialize(decoder: Decoder): ClosedRange<Float> {
        var start = 0f
        var end = 0f
        decoder.decodeStructure(descriptor) {
            while (true) {
                when (val index = decodeElementIndex(descriptor)) {
                    0 -> start = decodeFloatElement(descriptor, 0)
                    1 -> end = decodeFloatElement(descriptor, 1)
                    -1 -> break
                    else -> error("Unexpected index: $index")
                }
            }
        }
        return start..end
    }
}

// ---------------- UI Extension Functions ----------------

@Composable
fun SwellPotential.displayString(): String {
    val resId = when (this) {
        SwellPotential.VERY_LOW -> R.string.swell_very_low
        SwellPotential.LOW -> R.string.swell_low
        SwellPotential.MEDIUM -> R.string.swell_medium
        SwellPotential.HIGH -> R.string.swell_high
        SwellPotential.VERY_HIGH -> R.string.swell_very_high
    }
    return stringResource(id = resId)
}

@Composable
fun Compressibility.displayString(): String {
    val resId = when (this) {
        Compressibility.VERY_LOW -> R.string.comp_very_low
        Compressibility.LOW -> R.string.comp_low
        Compressibility.MEDIUM -> R.string.comp_medium
        Compressibility.HIGH -> R.string.comp_high
        Compressibility.VERY_HIGH -> R.string.comp_very_high
        Compressibility.NEGLIGIBLE -> R.string.comp_very_low // Fallback
    }
    return stringResource(id = resId)
}

// ---------------- Repository for Predefined Specs ----------------

object SpecificationRepository {
    fun getPredefinedSpecs(): List<Specification> {
        return listOf(saudiBaseCourseA, saudiSubbase, astmC33Fine, astmC33Size57, astmC33Size67, superpave19)
    }

    private val saudiBaseCourseA = Specification(
        nameResId = R.string.spec_saudi_base_a,
        limits = listOf(
            SpecificationLimit(sieveOpening = 50.0, minPassing = 100f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 37.5, minPassing = 70f, maxPassing = 95f),
            SpecificationLimit(sieveOpening = 25.0, minPassing = 55f, maxPassing = 85f),
            SpecificationLimit(sieveOpening = 4.75, minPassing = 30f, maxPassing = 55f),
            SpecificationLimit(sieveOpening = 2.00, minPassing = 20f, maxPassing = 40f),
            SpecificationLimit(sieveOpening = 0.425, minPassing = 10f, maxPassing = 25f),
            SpecificationLimit(sieveOpening = 0.075, minPassing = 5f, maxPassing = 12f)
        )
    )
    private val saudiSubbase = Specification(
        nameResId = R.string.spec_saudi_subbase,
        limits = listOf(
            SpecificationLimit(sieveOpening = 50.0, minPassing = 100f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 25.0, minPassing = 60f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 4.75, minPassing = 35f, maxPassing = 70f),
            SpecificationLimit(sieveOpening = 0.425, minPassing = 10f, maxPassing = 30f),
            SpecificationLimit(sieveOpening = 0.075, minPassing = 5f, maxPassing = 15f)
        )
    )
    private val astmC33Fine = Specification(
        nameResId = R.string.spec_astm_c33_fine,
        limits = listOf(
            SpecificationLimit(sieveOpening = 9.5, minPassing = 100f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 4.75, minPassing = 95f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 2.36, minPassing = 80f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 1.18, minPassing = 50f, maxPassing = 85f),
            SpecificationLimit(sieveOpening = 0.600, minPassing = 25f, maxPassing = 60f),
            SpecificationLimit(sieveOpening = 0.300, minPassing = 5f, maxPassing = 30f),
            SpecificationLimit(sieveOpening = 0.150, minPassing = 0f, maxPassing = 10f)
        )
    )
    private val astmC33Size57 = Specification(
        nameResId = R.string.spec_astm_c33_57,
        limits = listOf(
            SpecificationLimit(sieveOpening = 37.5, minPassing = 100f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 25.0, minPassing = 95f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 12.5, minPassing = 25f, maxPassing = 60f),
            SpecificationLimit(sieveOpening = 4.75, minPassing = 0f, maxPassing = 10f),
            SpecificationLimit(sieveOpening = 2.36, minPassing = 0f, maxPassing = 5f)
        )
    )
    private val astmC33Size67 = Specification(
        nameResId = R.string.spec_astm_c33_67,
        limits = listOf(
            SpecificationLimit(sieveOpening = 25.0, minPassing = 100f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 19.0, minPassing = 90f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 9.5, minPassing = 20f, maxPassing = 55f),
            SpecificationLimit(sieveOpening = 4.75, minPassing = 0f, maxPassing = 10f),
            SpecificationLimit(sieveOpening = 2.36, minPassing = 0f, maxPassing = 5f)
        )
    )
    private val superpave19 = Specification(
        nameResId = R.string.spec_superpave_19,
        limits = listOf(
            SpecificationLimit(sieveOpening = 25.0, minPassing = 100f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 19.0, minPassing = 90f, maxPassing = 100f),
            SpecificationLimit(sieveOpening = 12.5, minPassing = 90f, maxPassing = 90f),
            SpecificationLimit(sieveOpening = 2.36, minPassing = 23f, maxPassing = 49f),
            SpecificationLimit(sieveOpening = 0.075, minPassing = 2f, maxPassing = 8f)
        )
    )
}