@file:OptIn(InternalSerializationApi::class) // 🟢 تطبيق التصريح على مستوى الملف بالكامل

package com.example.soillab.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.soillab.R
import kotlinx.serialization.Contextual
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.serialization.InternalSerializationApi

// ---  🟢  (إضافة جديدة) جداول المشاريع والجسّات ---
/**
 * يمثل المشروع الرئيسي (مستوى أعلى)
 */
@Entity(tableName = "projects")
@Serializable
data class Project(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var client: String = "",
    var location: String = "",
    var dateCreated: String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
)

/**
 * يمثل الجسّة أو نقطة الاختبار (Borehole / Test Pit)
 * مرتبط بمشروع واحد.
 */
@Entity(
    tableName = "boreholes",
    // فهرس لـ projectId لتسريع عمليات البحث
    indices = [Index(value = ["projectId"])],
    // مفتاح خارجي لضمان سلامة البيانات (اختياري ولكنه موصى به)
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE // إذا تم حذف المشروع، احذف الجسّات
        )
    ]
)
@Serializable
data class Borehole(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String, // المفتاح الخارجي للربط بـ Project
    var name: String = "", // (مثل BH-01)
    var depth: Double = 0.0,
    // 🟢 (إضافة جديدة) إحداثيات الموقع
    var latitude: Double? = 0.0,
    var longitude: Double? = 0.0,
    var dateCreated: String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
)
// --- (نهاية الإضافة) ---

// --- مسلسلات (Serializers) لأنواع بيانات مخصصة ---
object ClosedFloatRangeSerializer : KSerializer<ClosedRange<Float>> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("ClosedFloatRange") {
        element<Float>("start"); element<Float>("endInclusive")
    }
    override fun serialize(encoder: Encoder, value: ClosedRange<Float>) {
        encoder.beginStructure(descriptor).apply {
            encodeFloatElement(descriptor, 0, value.start)
            encodeFloatElement(descriptor, 1, value.endInclusive)
            endStructure(descriptor)
        }
    }
    override fun deserialize(decoder: Decoder): ClosedRange<Float> {
        var start = 0f; var end = 0f
        decoder.beginStructure(descriptor).apply {
            while (true) {
                when (val index = decodeElementIndex(descriptor)) {
                    0 -> start = decodeFloatElement(descriptor, index)
                    1 -> end = decodeFloatElement(descriptor, index)
                    -1 -> break
                    else -> error("Unexpected index: $index")
                }
            }
            endStructure(descriptor)
        }
        return start..end
    }
}

// --- نماذج البيانات العامة (تستخدم في معظم الاختبارات) ---
@Serializable
data class TestInfo(
    var boreholeNo: String = "",
    var sampleNo: String = "",
    var sampleDescription: String = "",
    var testDate: String = SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date()),
    var testedBy: String = "",
    var checkedBy: String = ""
)

@Serializable
data class FloatPair(
    var mc: Float = 0f, // Moisture Content
    var dd: Float = 0f  // Dry Density
)

@Serializable
data class MoistureRange(
    var minMc: Float = 0f,
    var maxMc: Float = 0f
)


// --- نماذج الذكاء الاصطناعي والتحقق المشتركة ---
@Serializable
data class ValidationResult(
    var isValid: Boolean = false,
    var warnings: List<ValidationWarning> = emptyList(),
    var errors: List<ValidationError> = emptyList()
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
    var field: String = ""
)

@Serializable
enum class SeverityLevel { LOW, MEDIUM, HIGH, CRITICAL }

@Serializable
data class AdvancedClassificationResult(
    var basicClassification: USCSClassification = USCSClassification(),
    var behaviorAnalysis: SoilBehaviorAnalysis = SoilBehaviorAnalysis(),
    var engineeringProperties: EngineeringProperties = EngineeringProperties(),
    var constructionRecommendations: List<ConstructionRecommendation> = emptyList(),
    var qualityAssessment: QualityAssessment = QualityAssessment()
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
    var technicalBasis: String = ""
)

@Serializable
data class QualityAssessment(
    var dataQuality: DataQuality = DataQuality.FAIR,
    var calculationReliability: ReliabilityLevel = ReliabilityLevel.MEDIUM,
    var complianceWithStandards: ComplianceLevel = ComplianceLevel.PARTIAL,
    var recommendationsForImprovement: List<Int> = emptyList()
)

@Serializable
enum class SwellPotential { VERY_LOW, LOW, MEDIUM, HIGH, VERY_HIGH }

@Serializable
enum class Compressibility { VERY_LOW, LOW, MEDIUM, HIGH, VERY_HIGH }

@Serializable
enum class Permeability { VERY_LOW, LOW, MEDIUM, HIGH, VERY_HIGH }

@Serializable
enum class FrostSusceptibility { NONE, VERY_LOW, LOW, MEDIUM, HIGH, VERY_HIGH }

@Serializable
enum class ShearStrength { VERY_LOW, LOW, MEDIUM, HIGH, VERY_HIGH }

@Serializable
enum class Priority { LOW, MEDIUM, HIGH, CRITICAL }

@Serializable
enum class DataQuality { EXCELLENT, GOOD, FAIR, POOR, UNACCEPTABLE }

@Serializable
enum class ReliabilityLevel { VERY_HIGH, HIGH, MEDIUM, LOW, VERY_LOW }

@Serializable
enum class ComplianceLevel { FULL, PARTIAL, MINIMAL, NON_COMPLIANT }

// --- دوال العرض ---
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
    }
    return stringResource(id = resId)
}

// --- نماذج المواصفات (Specifications) ---
@Entity(tableName = "custom_specifications")
@Serializable
data class Specification(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var nameResId: Int = 0,
    var limits: List<SpecificationLimit> = emptyList(),
    var isCustom: Boolean = false
)

@Serializable
data class SpecificationLimit(
    var sieveOpening: Double = 0.0,
    var minPassing: Float = 0f,
    var maxPassing: Float = 100f
)

object SpecificationRepository {
    fun getPredefinedSpecs(): List<Specification> {
        return listOf(
            saudiBaseCourseA, saudiSubbase, astmC33Fine, astmC33Size57, astmC33Size67, superpave19
        )
    }

    private val saudiBaseCourseA = Specification(
        nameResId = R.string.spec_saudi_base_a,
        limits = listOf(
            SpecificationLimit(50.0, 100f, 100f), // 2"
            SpecificationLimit(37.5, 70f, 95f),  // 1.5"
            SpecificationLimit(25.0, 55f, 85f),  // 1"
            SpecificationLimit(4.75, 30f, 55f),  // No. 4
            SpecificationLimit(2.00, 20f, 40f),  // No. 10
            SpecificationLimit(0.425, 10f, 25f), // No. 40
            SpecificationLimit(0.075, 5f, 12f)   // No. 200
        )
    )

    private val saudiSubbase = Specification(
        nameResId = R.string.spec_saudi_subbase,
        limits = listOf(
            SpecificationLimit(50.0, 100f, 100f), // 2"
            SpecificationLimit(25.0, 60f, 100f), // 1"
            SpecificationLimit(4.75, 35f, 70f),  // No. 4
            SpecificationLimit(0.425, 10f, 30f), // No. 40
            SpecificationLimit(0.075, 5f, 15f)   // No. 200
        )
    )

    private val astmC33Fine = Specification(
        nameResId = R.string.spec_astm_c33_fine,
        limits = listOf(
            SpecificationLimit(9.5, 100f, 100f),   // 3/8"
            SpecificationLimit(4.75, 95f, 100f),  // No. 4
            SpecificationLimit(2.36, 80f, 100f),  // No. 8
            SpecificationLimit(1.18, 50f, 85f),   // No. 16
            SpecificationLimit(0.600, 25f, 60f),  // No. 30
            SpecificationLimit(0.300, 5f, 30f),   // No. 50
            SpecificationLimit(0.150, 0f, 10f)    // No. 100
        )
    )

    private val astmC33Size57 = Specification(
        nameResId = R.string.spec_astm_c33_57,
        limits = listOf(
            SpecificationLimit(37.5, 100f, 100f), // 1.5"
            SpecificationLimit(25.0, 95f, 100f),  // 1"
            SpecificationLimit(12.5, 25f, 60f),   // 1/2"
            SpecificationLimit(4.75, 0f, 10f),   // No. 4
            SpecificationLimit(2.36, 0f, 5f)     // No. 8
        )
    )

    private val astmC33Size67 = Specification(
        nameResId = R.string.spec_astm_c33_67,
        limits = listOf(
            SpecificationLimit(25.0, 100f, 100f), // 1"
            SpecificationLimit(19.0, 90f, 100f),  // 3/4"
            SpecificationLimit(9.5, 20f, 55f),   // 3/8"
            SpecificationLimit(4.75, 0f, 10f),   // No. 4
            SpecificationLimit(2.36, 0f, 5f)     // No. 8
        )
    )

    private val superpave19 = Specification(
        nameResId = R.string.spec_superpave_19,
        limits = listOf(
            SpecificationLimit(25.0, 100f, 100f),       // 1"
            SpecificationLimit(19.0, 90f, 100f),       // 3/4"
            SpecificationLimit(12.5, 90f, 90f),        // 1/2"
            SpecificationLimit(2.36, 23f, 49f),        // No. 8
            SpecificationLimit(0.075, 2f, 8f) //
        )
    )
}