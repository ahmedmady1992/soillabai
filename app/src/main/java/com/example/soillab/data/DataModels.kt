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

// --- نماذج بيانات حدود أتربرج ---
@Entity(tableName = "atterberg_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class AtterbergReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    var llSamples: List<LiquidLimitSample> = emptyList(),
    var plSamples: List<PlasticLimitSample> = emptyList(),
    var calculationResult: CalculationResult? = null
) {
    @Ignore
    @Transient
    val summary: AtterbergReportSummary = AtterbergReportSummary(
        id = id,
        boreholeNo = testInfo.boreholeNo,
        sampleNo = testInfo.sampleNo,
        testDate = testInfo.testDate,
        liquidLimit = calculationResult?.liquidLimit,
        plasticityIndex = calculationResult?.plasticityIndex,
        soilClassification = calculationResult?.soilClassification ?: "N/A"
    )
}

@Serializable
data class LiquidLimitSample(
    var id: Int = 0,
    var blows: String = "",
    var waterContent: String = ""
)

@Serializable
data class PlasticLimitSample(
    var id: Int = 0,
    var waterContent: String = ""
)

@Serializable
data class DataPoint(
    var blows: Float = 0f,
    var waterContent: Float = 0f
)

@Serializable
data class CalculationResult(
    var liquidLimit: Float? = null,
    var plasticLimit: Float? = null,
    var plasticityIndex: Float? = null,
    var points: List<DataPoint> = emptyList(),
    // 🟢 (التصحيح) استخدام DataPoint بدلاً من Entry
    var bestFitLine: List<DataPoint> = emptyList(),
    var isNonPlastic: Boolean = false,
    var soilClassification: String = "N/A",
    var advancedAnalysis: AdvancedClassificationResult? = null,
    var calculationMethod: String = "Standard Flow Curve",
    var correlationCoefficient: Float? = null
)

@Serializable
data class AtterbergReportSummary(
    var id: String = "",
    var boreholeNo: String = "",
    var sampleNo: String = "",
    var testDate: String = "",
    var liquidLimit: Float? = null,
    var plasticityIndex: Float? = null,
    var soilClassification: String = ""
)

data class ExampleAtterbergData(
    val descriptionResId: Int,
    val llSamples: List<LiquidLimitSample>,
    val plSamples: List<PlasticLimitSample>
)

// --- نماذج بيانات اختبار CBR ---
enum class TestPurpose(val displayNameResId: Int) {
    SUBGRADE(R.string.purpose_subgrade),
    SUBBASE(R.string.purpose_subbase),
    BASE_COURSE(R.string.purpose_base_course)
}

@Entity(tableName = "cbr_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class CBRReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testParameters: CBRTestParameters = CBRTestParameters(),
    var points: List<CBRDataPoint> = emptyList(),
    var correctedPoints: List<CBRDataPoint>? = null,
    var result: CBRCalculationResult? = null
)

@Serializable
data class CBRTestParameters(
    @Embedded var testInfo: TestInfo = TestInfo(),
    var moistureContent: String = "",
    var dryDensity: String = "",
    var surchargeWeight: String = "2.27",
    var soakingTime: String = "4",
    var refLoad25: String = "13.34",
    var refLoad50: String = "20.01",
    var provingRingFactor: String = "",
    var testPurpose: TestPurpose = TestPurpose.SUBGRADE
)

@Serializable
data class CBRDataPoint(
    var penetration: Double = 0.0,
    var load: Double = 0.0
)

@Serializable
data class CBRCalculationResult(
    var loadAt2_5: Double = 0.0,
    var loadAt5_0: Double = 0.0,
    var cbrAt2_5: Double = 0.0,
    var cbrAt5_0: Double = 0.0,
    var finalCbrValue: Double = 0.0,
    var isCorrected: Boolean = false,
    var messageResId: Int = 0,
    var insights: CBRInsights? = null,
    var predictedKValue: Double? = null
)

@Serializable
data class CBRInsights(
    var qualityRatingResId: Int = 0,
    var ratingColorHex: String = "",
    var curveInterpretationResId: Int = 0,
    var estimatedResilientModulus: String = "",
    var estimatedShearStrength: String = "",
    var primaryRecommendationResId: Int = 0
)

data class ExampleCBRData(val points: List<CBRDataPoint>, val descriptionResId: Int)

// --- نماذج بيانات التحليل المنخلي ---
@Entity(tableName = "sieve_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class SieveAnalysisReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var parameters: ClassificationParameters = ClassificationParameters(),
    @Embedded var testInfo: TestInfo = TestInfo(),
    var sieves: List<Sieve> = emptyList(),
    var result: SieveAnalysisResult? = null
)

@Serializable
data class ClassificationParameters(
    var liquidLimit: String = "",
    var plasticLimit: String = "",
    var initialWeight: String = ""
)

enum class SampleType(val displayNameResId: Int) {
    SOIL(R.string.sample_type_soil),
    AGGREGATE(R.string.sample_type_aggregate)
}

@Serializable
data class Sieve(
    var name: String = "",
    var opening: Double = 0.0,
    var retainedWeight: String = "",
    @Transient var cumulativeRetained: Double = 0.0,
    @Transient var percentPassing: Double = 0.0
) {
    companion object {
        fun standardSet(): List<Sieve> = listOf(
            Sieve("3\"", 75.0), Sieve("2\"", 50.0), Sieve("1.5\"", 37.5), Sieve("1\"", 25.0),
            Sieve("3/4\"", 19.0), Sieve("1/2\"", 12.5), Sieve("3/8\"", 9.5),
            Sieve("No. 4", 4.75), Sieve("No. 10", 2.00), Sieve("No. 20", 0.850),
            Sieve("No. 40", 0.425), Sieve("No. 60", 0.250), Sieve("No. 100", 0.150),
            Sieve("No. 200", 0.075), Sieve("Pan", 0.0)
        )
        fun aggregateSet(): List<Sieve> = listOf(
            Sieve("3\"", 75.0), Sieve("2.5\"", 63.0), Sieve("2\"", 50.0), Sieve("1.5\"", 37.5),
            Sieve("1\"", 25.0), Sieve("3/4\"", 19.0), Sieve("1/2\"", 12.5), Sieve("3/8\"", 9.5),
            Sieve("No. 4", 4.75), Sieve("No. 8", 2.36), Sieve("No. 16", 1.18),
            Sieve("No. 30", 0.600), Sieve("No. 50", 0.300), Sieve("No. 100", 0.150),
            Sieve("No. 200", 0.075), Sieve("Pan", 0.0)
        )
    }
}

@Serializable
data class PredictedProperties(
    var predictedMdd: Float? = null,
    var predictedOmc: Float? = null,
    var predictedCbr: Float? = null
)

@Serializable
data class SieveAnalysisResult(
    @Ignore @Transient var sieves: List<Sieve> = emptyList(),
    var percentGravel: Float = 0f,
    var percentSand: Float = 0f,
    var percentFines: Float = 0f,
    var d10: Double? = null,
    var d30: Double? = null,
    var d60: Double? = null,
    var cu: Double? = null,
    var cc: Double? = null,
    var finenessModulus: Float = 0f,
    var materialLossPercentage: Float? = null,
    var classification: SoilClassificationResult? = null,
    var estimatedPermeability: Double? = null,
    var frostSusceptibility: FrostSusceptibilityResult? = null,
    var predictedProperties: PredictedProperties? = null
)

@Serializable
data class SoilClassificationResult(
    var aashto: AASHTOResult = AASHTOResult(),
    var uscs: USCSResult = USCSResult(),
    var aiCommentaryResId: Int = 0,
    var recommendationResId: Int = 0
)

@Serializable
data class FrostSusceptibilityResult(
    var resId: Int = 0,
    var colorHex: String = ""
)

@Serializable
data class AASHTOResult(
    var groupName: String = "",
    var groupIndex: String = ""
)

@Serializable
data class USCSResult(
    var groupName: String = "",
    var groupDescriptionResId: Int = 0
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

// --- نماذج اختبار بروكتور ---
enum class ProctorTestType(val displayNameResId: Int) {
    STANDARD(R.string.proctor_standard),
    MODIFIED(R.string.proctor_modified)
}

@Entity(tableName = "proctor_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class ProctorReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var parameters: ProctorTestParameters = ProctorTestParameters(),
    var result: ProctorResult? = null
)

@Serializable
data class ProctorTestParameters(
    @Embedded var testInfo: TestInfo = TestInfo(),
    var testType: ProctorTestType = ProctorTestType.STANDARD,
    var moldWeight: String = "",
    var moldVolume: String = "",
    var specificGravity: String = "2.70"
)

@Serializable
data class ProctorDataPoint(
    var moistureContent: Double = 0.0,
    var wetDensity: Double = 0.0,
    var dryDensity: Double = 0.0
)

@Serializable
data class ProctorResult(
    var points: List<ProctorDataPoint> = emptyList(),
    var maxDryDensity: Float = 0f,
    var optimumMoistureContent: Float = 0f,
    var fittedCurvePoints: List<FloatPair> = emptyList(),
    var zavCurvePoints: List<FloatPair> = emptyList(),
    var ninetyFivePercentMDD: Float = 0f,
    // 🟢 (تصحيح) إضافة قيم افتراضية للمُنشئ
    var achievableDryDensity: Float? = null,
    var compactionBand: MoistureRange? = null,
    var predictedSoakedCBR: Float? = null,
    var swellPotential: SwellPotential? = null
)

data class ExampleProctorData(
    val parameters: ProctorTestParameters,
    val points: List<ProctorDataPoint>,
    val descriptionResId: Int
)

// --- نماذج الوزن النوعي ---
enum class GsTestType { FINE_SOIL, COARSE_AGG }

@Serializable
data class GsFineSoilData(
    var pycnometerNumber: String = "",
    var massPycnometer: String = "",
    var massPycnometerDrySoil: String = "",
    var massPycnometerSoilWater: String = "",
    var massPycnometerWater: String = "",
    var temperature: String = "20"
)

@Serializable
data class GsCoarseSoilData(
    var massDry: String = "",
    var massSSD: String = "",
    var massSubmerged: String = ""
)

@Serializable
data class GsResult(
    var specificGravity: Double = 0.0,
    var specificGravitySSD: Double? = null,
    var absorption: Double? = null
)

@Entity(tableName = "gs_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class SpecificGravityReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    var testType: GsTestType = GsTestType.FINE_SOIL,
    var fineSoilData: GsFineSoilData? = null,
    var coarseSoilData: GsCoarseSoilData? = null,
    var result: GsResult? = null
)

data class ExampleGsFineData(
    val data: GsFineSoilData,
    val descriptionResId: Int
)

data class ExampleGsCoarseData(
    val data: GsCoarseSoilData,
    val descriptionResId: Int
)

// --- نماذج اختبار الكثافة الحقلية (Sand Cone) ---
@Serializable
data class SandConeCalibrationData(
    var sandDensity: String = "",
    var coneWeight: String = ""
)

@Serializable
data class SandConeFieldData(
    var initialWeight: String = "",
    var finalWeight: String = "",
    var wetSoilWeight: String = "",
    var moistureContent: String = "",
    var requiredCompaction: String = "95"
)

@Serializable
data class SandConeResult(
    var sandInHoleWeight: Double = 0.0,
    var holeVolume: Double = 0.0,
    var wetDensity: Double = 0.0,
    var dryDensity: Double = 0.0,
    var proctorMDD: Double? = null,
    var compactionPercentage: Double? = null,
    @Ignore @Transient var requiredCompaction: Double = 95.0
)

@Entity(tableName = "sand_cone_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class SandConeReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    @Embedded var calibrationData: SandConeCalibrationData = SandConeCalibrationData(),
    @Embedded var fieldTestData: SandConeFieldData = SandConeFieldData(),
    var selectedProctorId: String? = null,
    var result: SandConeResult? = null
)

data class ExampleSandConeData(
    val calibrationData: SandConeCalibrationData,
    val fieldTestData: SandConeFieldData,
    val descriptionResId: Int
)

// --- نماذج جودة الركام (Aggregate Quality) ---
// --- LA Abrasion ---
@Serializable
data class LAAbrasionData(
    var grading: String = "A",
    var initialWeight: String = "",
    var finalWeight: String = "",
    var specLimit: String = "40"
)

@Serializable
data class LAAbrasionResult(
    var lossWeight: Double = 0.0,
    var percentLoss: Double = 0.0
)

@Entity(tableName = "la_abrasion_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class LAAbrasionReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    @Embedded var data: LAAbrasionData = LAAbrasionData(),
    var result: LAAbrasionResult? = null
)

data class ExampleLAAbrasionData(val data: LAAbrasionData, val descriptionResId: Int)

// --- Particle Shape ---
@Serializable
enum class ParticleShapeType(val displayResId: Int) {
    FLAT(R.string.particle_type_flat),
    ELONGATED(R.string.particle_type_elongated),
    FLAT_AND_ELONGATED(R.string.particle_type_flat_elongated)
}

@Serializable
data class ParticleShapeData(
    var initialWeight: String = "",
    var ratio: String = "3:1",
    var particleType: ParticleShapeType = ParticleShapeType.FLAT_AND_ELONGATED,
    var weightExceedingRatio: String = "",
    var specLimit: String = "15"
)

@Serializable
data class ParticleShapeResult(
    var percentExceedingRatio: Double = 0.0
)

@Entity(tableName = "particle_shape_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class ParticleShapeReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    @Embedded var data: ParticleShapeData = ParticleShapeData(),
    var result: ParticleShapeResult? = null
)

data class ExampleParticleShapeData(val data: ParticleShapeData, val descriptionResId: Int)

// --- نماذج الكتل الطينية (Clay Lumps) ---
@Serializable
data class ClayLumpsData(
    var initialWeight: String = "",
    var finalWeight: String = "",
    var specLimit: String = "3.0"
)

@Serializable
data class ClayLumpsResult(
    var weightLoss: Double = 0.0,
    var percentLoss: Double = 0.0
)

@Entity(tableName = "clay_lumps_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class ClayLumpsReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    @Embedded var data: ClayLumpsData = ClayLumpsData(),
    var result: ClayLumpsResult? = null
)

data class ClayLumpsExampleData(val data: ClayLumpsData, val descriptionResId: Int)

// --- نماذج المكافئ الرملي (Sand Equivalent) ---
@Serializable
data class SandEquivalentReading(
    var id: Int = 0,
    var clayReading: String = "",
    var sandReading: String = ""
)

@Serializable
data class SandEquivalentData(
    var readings: List<SandEquivalentReading> = listOf(SandEquivalentReading(id = 1)),
    var specLimit: String = "75"
)

@Serializable
data class SandEquivalentResult(
    var individualResults: List<Double> = emptyList(),
    var averageResult: Double = 0.0
)

@Entity(tableName = "sand_equivalent_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class SandEquivalentReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    @Embedded var data: SandEquivalentData = SandEquivalentData(),
    var result: SandEquivalentResult? = null
)

data class SandEquivalentExampleData(val data: SandEquivalentData, val descriptionResId: Int)

// --- نماذج الأصالة (Soundness) ---
@Serializable
enum class SoundnessSolutionType(val displayResId: Int) {
    SODIUM_SULFATE(R.string.soundness_sodium_sulfate),
    MAGNESIUM_SULFATE(R.string.soundness_magnesium_sulfate)
}

@Serializable
data class SoundnessFraction(
    var sieveSize: String = "",
    var initialWeight: String = "",
    var finalWeight: String = ""
)

@Serializable
data class SoundnessData(
    var solutionType: SoundnessSolutionType = SoundnessSolutionType.SODIUM_SULFATE,
    var fractions: List<SoundnessFraction> = standardFractions(),
    var specLimit: String = "12"
) {
    companion object {
        fun standardFractions(): List<SoundnessFraction> = listOf(
            SoundnessFraction("1 1/2\" - 1\""),
            SoundnessFraction("1\" - 3/4\""),
            SoundnessFraction("3/4\" - 1/2\""),
            SoundnessFraction("1/2\" - 3/8\""),
            SoundnessFraction("3/8\" - No. 4"),
            SoundnessFraction("No. 4 - No. 8")
        )
    }
}

@Serializable
data class SoundnessTestResult(
    var individualLosses: List<Double> = emptyList(),
    var weightedAverageLoss: Double = 0.0
)

@Entity(tableName = "soundness_reports", indices = [Index(value = ["boreholeId"])]) // 🟢 إضافة فهرس
@Serializable
data class SoundnessReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    @Embedded var data: SoundnessData = SoundnessData(),
    var result: SoundnessTestResult? = null
)

data class SoundnessExampleData(val data: SoundnessData, val descriptionResId: Int)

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
    val rSquared: Double // معامل التحديد R²)
)

@Entity(
    tableName = "resilient_modulus_reports",
    indices = [Index(value = ["boreholeId"])] // 🟢 إضافة فهرس
)
@Serializable
data class ResilientModulusReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // 🟢 إضافة المفتاح الخارجي
    @Embedded var testInfo: TestInfo = TestInfo(),
    var sampleHeight: Double = 0.0,
    var sampleDiameter: Double = 0.0,
    var testType: ModulusTestType = ModulusTestType.SUBGRADE,
    var sequences: List<ModulusTestPoint> = emptyList(), // بيانات الإدخال
    var result: ResilientModulusResult? = null // النتائج
)
// --- نهاية الإضافات الجديدة ---

// --- (إضافة جديدة) نماذج تصحيح الحجم الزائد (ASTM D4718) ---
@Serializable
data class OversizeCorrectionData(
    var percentFine: String = "",       // Pf (e.g., "70")
    var fineDryDensity: String = "",    // γd,f
    var fineWaterContent: String = "",  // wf %
    var coarseSpecGravity: String = "2.65", // Gs,c
    var coarseWaterContent: String = "1.0",   // wc %
    var unitWeightWater: String = "1.0" // γw (g/cm³)
    // percentCoarse (Pc) will be calculated as (100 - percentFine)
)

@Serializable
data class OversizeCorrectionResult(
    val percentFine: Double,
    val percentCoarse: Double,
    val correctedDryDensity: Double,    // γd,T
    val correctedWaterContent: Double // wT %
)

@Entity(
    tableName = "oversize_correction_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class OversizeCorrectionReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: OversizeCorrectionData = OversizeCorrectionData(), // لا نستخدم @Embedded هنا، سنستخدم TypeConverter
    var result: OversizeCorrectionResult? = null
)
// --- (نهاية الإضافة) ---


// --- (إضافة جديدة) نماذج اختبار القص المباشر (ASTM D3080) ---
@Entity(
    tableName = "direct_shear_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class DirectShearReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: DirectShearData = DirectShearData(),
    var result: DirectShearResult? = null
)

@Serializable
data class DirectShearData(
    var sampleType: String = "Undisturbed", // "Undisturbed" or "Remolded"
    var sampleDiameter: String = "63.5", // mm
    var sampleHeight: String = "25.4", // mm
    var specimens: List<DirectShearSpecimenPoint> = listOf(
        DirectShearSpecimenPoint(id = 1),
        DirectShearSpecimenPoint(id = 2),
        DirectShearSpecimenPoint(id = 3)
    )
)

@Serializable
data class DirectShearSpecimenPoint(
    var id: Int = 0,
    var normalStress: String = "", // (kPa)
    var peakShearStress: String = "", // (kPa)
    var residualShearStress: String = "" // (kPa) - optional
)

@Serializable
data class DirectShearResult(
    var peakFrictionAngle: Float = 0f,
    var peakCohesion: Float = 0f,
    var residualFrictionAngle: Float? = null,
    var residualCohesion: Float? = null,
    var peakRegressionPoints: List<FloatPair> = emptyList(), // (x=NormalStress, y=ShearStress)
    var residualRegressionPoints: List<FloatPair>? = null
)
// --- (نهاية الإضافة) ---

// --- (إضافة جديدة) نماذج اختبار الضغط غير المحصور (ASTM D2166) ---
@Entity(
    tableName = "unconfined_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class UnconfinedTestReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: UnconfinedTestData = UnconfinedTestData(),
    var result: UnconfinedTestResult? = null
)

@Serializable
data class UnconfinedTestData(
    var sampleDiameter: String = "71", // mm
    var sampleHeight: String = "140", // mm
    var peakLoad: String = "", // N
    var strainAtFailure: String = "" // %
)

@Serializable
data class UnconfinedTestResult(
    var sampleArea: Double = 0.0, // m²
    var strainAtFailure: Double = 0.0, // decimal
    var correctedArea: Double = 0.0, // m²
    var unconfinedCompressiveStrength: Double = 0.0, // Qu (kPa)
    var shearStrength: Double = 0.0 // Su (kPa)
)
// --- (نهاية الإضافة) ---

// --- (إضافة جديدة) نماذج اختبار الثلاثي المحاور (ASTM D2850 - UU) ---
@Entity(
    tableName = "triaxial_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class TriaxialTestReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: TriaxialTestData = TriaxialTestData(),
    var result: TriaxialTestResult? = null
)

@Serializable
data class TriaxialTestData(
    var sampleDiameter: String = "71", // mm
    var sampleHeight: String = "140", // mm
    var specimens: List<TriaxialSpecimenPoint> = listOf(
        TriaxialSpecimenPoint(id = 1),
        TriaxialSpecimenPoint(id = 2),
        TriaxialSpecimenPoint(id = 3)
    )
)

@Serializable
data class TriaxialSpecimenPoint(
    var id: Int = 0,
    var confiningStress: String = "", // (Sigma 3) kPa
    var deviatorStress: String = "" // (Delta Sigma) kPa
)

@Serializable
data class TriaxialTestResult(
    var cohesion: Float = 0f, // (c)
    var frictionAngle: Float = 0f, // (phi)
    var regressionPoints: List<FloatPair> = emptyList() // (x = (s1+s3)/2, y = (s1-s3)/2)
)
// --- (نهاية الإضافة) ---

// --- (إضافة جديدة) نماذج اختبار الانضغاط (ASTM D2435) ---
@Entity(
    tableName = "consolidation_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class ConsolidationTestReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: ConsolidationData = ConsolidationData(),
    var result: ConsolidationResult? = null
)

@Serializable
data class ConsolidationData(
    var sampleHeight: String = "25.4", // mm
    var sampleDiameter: String = "63.5", // mm
    var specificGravity: String = "2.70",
    var initialMoisture: String = "", // %
    var finalMoisture: String = "", // %
    var readings: List<ConsolidationReading> = listOf(
        ConsolidationReading(pressure = "25"),
        ConsolidationReading(pressure = "50"),
        ConsolidationReading(pressure = "100"),
        ConsolidationReading(pressure = "200"),
        ConsolidationReading(pressure = "400"),
        ConsolidationReading(pressure = "800")
    )
)

@Serializable
data class ConsolidationReading(
    var pressure: String = "", // kPa
    var finalDialReading: String = "" // mm
)

@Serializable
data class ConsolidationResult(
    var initialVoidRatio: Double = 0.0,
    var compressionIndex: Double = 0.0, // Cc
    var recompressionIndex: Double = 0.0, // Cr
    var preconsolidationPressure: Double = 0.0, // Pc
    var logPressureVoidRatioPoints: List<FloatPair> = emptyList() // (x=log(P), y=e)
)
// --- (نهاية الإضافة) ---


// ==================================================================
// --- 🟢 إضافات النماذج الجديدة من المراحل السابقة (تم التعديل ليناسب الهيكل) ---
// ==================================================================

// --- (إضافة جديدة) نماذج اختبار الهيدروميتر (ASTM D7928) ---
// 🟢 (جديد) نوع الهيدروميتر
@Serializable
enum class HydrometerType { H151, H152 }

@Entity(
    tableName = "hydrometer_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class HydrometerReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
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


// --- (إضافة جديدة) نماذج اختبار النفاذية (ASTM D2434 / D5084) ---
@Serializable
enum class PermeabilityTestType { CONSTANT_HEAD, FALLING_HEAD }

@Entity(
    tableName = "permeability_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class PermeabilityReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var testType: PermeabilityTestType = PermeabilityTestType.CONSTANT_HEAD,
    var data: PermeabilityData = PermeabilityData(),
    var result: PermeabilityResult? = null
)

@Serializable
data class PermeabilityData(
    // Constant Head
    var constHeadSampleLength: String = "",
    var constHeadSampleArea: String = "",
    var constHeadHeadDiff: String = "",
    var constHeadTime: String = "",
    var constHeadQuantity: String = "",
    // Falling Head
    var fallHeadSampleLength: String = "",
    var fallHeadSampleArea: String = "",
    var fallHeadStandpipeArea: String = "",
    var fallHeadInitialHead: String = "",
    var fallHeadFinalHead: String = "",
    var fallHeadTime: String = ""
)

@Serializable
data class PermeabilityResult(
    val permeability: Double = 0.0 // K (cm/s)
)
// --- (نهاية الإضافة) ---


// --- (إضافة جديدة) نماذج اختبار الاختراق الديناميكي (DCP) (ASTM D6951) ---
@Entity(
    tableName = "dcp_reports",
    indices = [Index(value = ["boreholeId"])] // أو projectId إذا كان الاختبار على مستوى الموقع
)
@Serializable
data class DcpReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "", // يُستخدم كنقطة مرجعية
    @Embedded var testInfo: TestInfo = TestInfo(), // لتخزين الموقع، التاريخ
    var readings: List<DcpReadingPoint> = listOf(DcpReadingPoint(cumulativeBlows = "0", cumulativePenetration = "0")),
    var result: DcpResult? = null
)

@Serializable
data class DcpReadingPoint(
    var id: Int = (Math.random() * 10000).toInt(),
    var cumulativeBlows: String = "",
    var cumulativePenetration: String = "" // (mm)
)

@Serializable
data class DcpResult(
    val layers: List<DcpLayerResult> = emptyList()
)

@Serializable
data class DcpLayerResult(
    val startDepth: Double,
    val endDepth: Double,
    val dcpIndex: Double, // (mm/blow)
    val estimatedCbr: Double // (%)
)
// --- (نهاية الإضافة) ---


// --- (إضافة جديدة) نماذج اختبار مقاومة المواد (UCS/ITS) ---
@Serializable
enum class StrengthTestType { UCS, ITS }

@Entity(
    tableName = "material_strength_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class MaterialStrengthReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var testType: StrengthTestType = StrengthTestType.UCS,
    var data: MaterialStrengthData = MaterialStrengthData(),
    var result: MaterialStrengthResult? = null
)

@Serializable
data class MaterialStrengthData(
    var sampleDiameter: String = "",
    var sampleHeight: String = "",
    var peakLoad: String = "", // (kN)
    var deformationAtPeak: String = "" // (mm) - فقط لـ UCS
)

@Serializable
data class MaterialStrengthResult(
    val calculatedStress: Double,
    val resultUnit: String // "MPa" or "kPa"
)
// --- (نهاية الإضافة) ---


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


// --- (إضافة جديدة) نماذج الوزن النوعي للركام (C127 / C128) ---
@Serializable
enum class AggregateSgTestType { COARSE, FINE }

@Entity(
    tableName = "aggregate_sg_reports",
    indices = [Index(value = ["boreholeId"])] // أو sampleId
)
@Serializable
data class AggregateSgReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    var data: AggregateSgData = AggregateSgData(),
    var result: AggregateSgResult? = null
)

@Serializable
data class AggregateSgData(
    // Coarse (C127)
    var coarseDryMass: String = "", // A
    var coarseSsdMass: String = "", // B
    var coarseSubmergedMass: String = "", // C
    // Fine (C128)
    var fineDryMass: String = "", // A
    var pycnometerWaterMass: String = "", // B
    var pycnometerSampleWaterMass: String = "", // C
    var fineSsdMass: String = "" // S
)

@Serializable
data class AggregateSgResult(
    val bulkDryGs: Double,
    val bulkSsdGs: Double,
    val apparentGs: Double,
    val absorption: Double // (%)
)
// --- (نهاية الإضافة) ---


// --- (إضافة جديدة) نماذج الوزن الحجمي للركام (C29) ---
@Entity(
    tableName = "unit_weight_reports",
    indices = [Index(value = ["boreholeId"])] // أو sampleId
)
@Serializable
data class UnitWeightReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: UnitWeightData = UnitWeightData(),
    var result: UnitWeightResult? = null
)

@Serializable
data class UnitWeightData(
    var measureMass: String = "", // (kg)
    var measurePlusAggMass: String = "", // (kg)
    var measureVolume: String = "", // (m³)
    var bulkDrySpecificGravity: String = "" // (من اختبار Agg SG)
)

@Serializable
data class UnitWeightResult(
    val unitWeight: Double, // (kg/m³)
    val voidsPercent: Double? // (%)
)
// --- (نهاية الإضافة) ---