package com.example.soillab.liquidlimittest

import com.example.soillab.R
import com.example.soillab.data.AdvancedClassificationResult
import com.example.soillab.data.Compressibility
import com.example.soillab.data.ConstructionRecommendation
import com.example.soillab.data.EngineeringProperties
import com.example.soillab.data.FrostSusceptibility
import com.example.soillab.data.LiquidLimitSample
import com.example.soillab.data.Permeability
import com.example.soillab.data.PlasticLimitSample
import com.example.soillab.data.SeverityLevel
import com.example.soillab.data.ShearStrength
import com.example.soillab.data.SoilBehaviorAnalysis
import com.example.soillab.data.SwellPotential
import com.example.soillab.data.USCSClassification
import com.example.soillab.data.ValidationError
import com.example.soillab.data.ValidationResult
import com.example.soillab.data.*
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random
import kotlin.math.atan
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.exp
import kotlin.math.min

class AISoilDataValidator {
    // التحقق من صحة عينة حد السيولة
    fun validateLiquidLimitSample(sample: LiquidLimitSample): ValidationResult {
        val errors = mutableListOf<ValidationError>()
        val warnings = mutableListOf<ValidationWarning>()
        val blows = sample.blows.toIntOrNull() // عدد الضربات
        val waterContent = sample.waterContent.toFloatOrNull() // المحتوى المائي
        // التحقق من عدد الضربات
        if (blows == null || blows <= 0) errors.add(
            ValidationError(
                "INVALID_BLOWS",
                "يجب أن يكون عدد الضربات رقمًا صحيحًا موجبًا.",
                "blows"
            )
        )
        else {
            // تحذيرات حول نطاق عدد الضربات
            if (blows < 10) warnings.add(
                ValidationWarning(
                    "BLOWS_LOW",
                    "عدد الضربات منخفض جدًا، قد يؤثر على دقة المنحنى.",
                    SeverityLevel.LOW
                )
            )
            if (blows > 50) warnings.add(
                ValidationWarning(
                    "BLOWS_HIGH",
                    "عدد الضربات مرتفع جدًا، قد يؤثر على دقة المنحنى.",
                    SeverityLevel.LOW
                )
            )
        }
        // التحقق من المحتوى المائي
        if (waterContent == null || waterContent <= 0) errors.add(
            ValidationError(
                "INVALID_WC",
                "يجب أن يكون المحتوى المائي رقمًا موجبًا.",
                "waterContent"
            )
        )
        return ValidationResult(errors.isEmpty(), warnings, errors)
    }

    // التحقق من صحة عينة حد اللدونة
    fun validatePlasticLimitSample(sample: PlasticLimitSample): ValidationResult {
        val errors = mutableListOf<ValidationError>()
        val warnings = mutableListOf<ValidationWarning>()
        val waterContent = sample.waterContent.toFloatOrNull() // المحتوى المائي
        // التحقق من المحتوى المائي
        if (waterContent == null || waterContent <= 0) errors.add(
            ValidationError(
                "INVALID_WC",
                "يجب أن يكون المحتوى المائي رقمًا موجبًا.",
                "waterContent"
            )
        )
        else if (waterContent > 150) { // حد افتراضي للتحذير
            warnings.add(
                ValidationWarning(
                    "WC_HIGH",
                    "قيمة المحتوى المائي تبدو مرتفعة بشكل غير عادي.",
                    SeverityLevel.MEDIUM
                )
            )
        }
        return ValidationResult(errors.isEmpty(), warnings, errors)
    }
}

// فئة لتصنيف التربة بشكل متقدم بناءً على نتائج أتربرج ومنحنى الانسياب
class AdvancedSoilClassifier {
    // الدالة الرئيسية للتصنيف المتقدم
    fun classifySoilAdvanced(
        ll: Float?, pl: Float?, pi: Float?,
        uscsSymbol: String,
        correlation: Float?, // معامل الارتباط R^2 لمنحنى الانسياب
        numPoints: Int // عدد نقاط منحنى الانسياب
    ): AdvancedClassificationResult {
        val behavior = analyzeSoilBehavior(uscsSymbol)
        val properties = estimateEngineeringProperties(uscsSymbol)
        val recommendations = generateConstructionRecommendations(uscsSymbol)
        val quality = assessDataQuality(correlation, numPoints, ll, pl)

        // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
        val uscsNameResId = when (uscsSymbol) {
            "CH" -> 0 // R.string.uscs_ch_name
            "CL" -> 0 // R.string.uscs_cl_name
            "MH" -> 0 // R.string.uscs_mh_name
            "ML" -> 0 // R.string.uscs_ml_name
            "CL-ML" -> 0 // R.string.uscs_cl_ml_name
            else -> 0 // R.string.uscs_unknown_name
        }
        val uscsDescResId = when (uscsSymbol) {
            "CH" -> 0 // R.string.uscs_ch_desc
            "CL" -> 0 // R.string.uscs_cl_desc
            "MH" -> 0 // R.string.uscs_mh_desc
            "ML" -> 0 // R.string.uscs_ml_desc
            "CL-ML" -> 0 // R.string.uscs_cl_ml_desc
            else -> 0 // R.string.uscs_unknown_desc
        }

        // إرجاع نتيجة التصنيف المتقدمة كاملة
        return AdvancedClassificationResult(
            basicClassification = USCSClassification(
                nameResId = uscsNameResId,
                descriptionResId = uscsDescResId,
                symbol = uscsSymbol,
                confidence = quality.calculationReliability.ordinal / 4.0f // تقدير الثقة
            ),
            behaviorAnalysis = behavior,
            engineeringProperties = properties,
            constructionRecommendations = recommendations,
            qualityAssessment = quality
        )
    }

    // تحليل السلوك الهندسي المتوقع بناءً على رمز التصنيف (مثال مبسط)
    private fun analyzeSoilBehavior(symbol: String): SoilBehaviorAnalysis {
        // قيم افتراضية
        var swell = SwellPotential.LOW
        var comp = Compressibility.LOW
        var perm = Permeability.LOW
        var frost = FrostSusceptibility.LOW
        var strength = ShearStrength.LOW

        when (symbol) {
            "CH" -> {
                swell = SwellPotential.HIGH
                comp = Compressibility.HIGH
                perm = Permeability.VERY_LOW
                frost = FrostSusceptibility.NONE
                strength = ShearStrength.MEDIUM
            }
            "CL" -> {
                swell = SwellPotential.MEDIUM
                comp = Compressibility.MEDIUM
                perm = Permeability.LOW
                frost = FrostSusceptibility.LOW
                strength = ShearStrength.MEDIUM
            }
            "MH" -> {
                swell = SwellPotential.LOW
                comp = Compressibility.HIGH
                perm = Permeability.MEDIUM
                frost = FrostSusceptibility.HIGH
                strength = ShearStrength.LOW
            }
            "ML" -> {
                swell = SwellPotential.VERY_LOW
                comp = Compressibility.MEDIUM
                perm = Permeability.MEDIUM
                frost = FrostSusceptibility.MEDIUM
                strength = ShearStrength.LOW
            }
            "CL-ML" -> {
                swell = SwellPotential.LOW
                comp = Compressibility.MEDIUM
                perm = Permeability.LOW
                frost = FrostSusceptibility.MEDIUM
                strength = ShearStrength.LOW
            }
        }

        return SoilBehaviorAnalysis(
            swellPotential = swell,
            compressibility = comp,
            permeability = perm,
            frostSusceptibility = frost,
            shearStrength = strength
        )
    }

    // تقدير نطاقات الخصائص الهندسية (مثال مبسط)
    private fun estimateEngineeringProperties(symbol: String): EngineeringProperties {
        // نطاقات تقديرية (يجب أن تكون أكثر تعقيدًا في الواقع)
        var frictionAngle: ClosedRange<Float> = 28f..34f
        var cohesion: ClosedRange<Float> = 5f..20f // (kPa)
        var compressionIndex: ClosedRange<Float> = 0.15f..0.30f
        var elasticModulus: ClosedRange<Float> = 5f..15f // (MPa)

        when (symbol) {
            "CH" -> {
                frictionAngle = 18f..25f; cohesion = 30f..100f
                compressionIndex = 0.30f..0.60f; elasticModulus = 3f..10f
            }
            "CL" -> {
                frictionAngle = 22f..28f; cohesion = 15f..40f
                compressionIndex = 0.15f..0.35f; elasticModulus = 5f..15f
            }
            "MH" -> {
                frictionAngle = 25f..32f; cohesion = 0f..10f
                compressionIndex = 0.25f..0.50f; elasticModulus = 4f..12f
            }
            "ML" -> {
                frictionAngle = 28f..34f; cohesion = 0f..5f
                compressionIndex = 0.10f..0.25f; elasticModulus = 7f..20f
            }
            "CL-ML" -> {
                frictionAngle = 24f..30f; cohesion = 5f..15f
                compressionIndex = 0.12f..0.30f; elasticModulus = 6f..18f
            }
        }
        return EngineeringProperties(frictionAngle, cohesion, compressionIndex, elasticModulus)
    }

    // إنشاء توصيات إنشائية أولية بناءً على رمز التصنيف
    private fun generateConstructionRecommendations(symbol: String): List<ConstructionRecommendation> {
        // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
        val foundationRec = ConstructionRecommendation(
            0, // R.string.rec_cat_foundation,
            when (symbol) {
                "CH" -> 0 // R.string.rec_found_ch
                "MH" -> 0 // R.string.rec_found_mh
                else -> 0 // R.string.rec_found_default
            },
            Priority.HIGH
        )
        val compactionRec = ConstructionRecommendation(
            R.string.rec_cat_compaction, // هذا موجود في strings.xml
            when (symbol) {
                "CH", "MH" -> 0 // R.string.rec_comp_ch_mh
                "CL-ML" -> 0 // R.string.rec_comp_cl_ml
                else -> 0 // R.string.rec_comp_default
            },
            Priority.MEDIUM
        )
        val drainageRec = ConstructionRecommendation(
            0, // R.string.rec_cat_drainage,
            when (symbol) {
                "ML", "MH" -> 0 // R.string.rec_drain_ml_mh
                else -> 0 // R.string.rec_drain_default
            },
            Priority.LOW
        )

        return when (symbol) {
            "CH" -> listOf(foundationRec, compactionRec)
            "MH" -> listOf(foundationRec, compactionRec, drainageRec)
            else -> listOf(foundationRec, compactionRec, drainageRec)
        }
    }

    // تقييم جودة البيانات (مثال مبسط)
    private fun assessDataQuality(
        correlation: Float?,
        numPoints: Int,
        ll: Float?,
        pl: Float?
    ): QualityAssessment {
        var dataQuality: DataQuality = DataQuality.FAIR
        var reliability: ReliabilityLevel = ReliabilityLevel.MEDIUM
        val improvements = mutableListOf<Int>()

        if (numPoints < 3) {
            dataQuality = DataQuality.POOR
            reliability = ReliabilityLevel.LOW
            improvements.add(0) // 🟢 (تصحيح) R.string.improve_add_points
        } else if (numPoints >= 4) {
            dataQuality = DataQuality.GOOD
            reliability = ReliabilityLevel.HIGH
        }

        if (correlation != null) {
            if (correlation < 0.95f) {
                // 🟢 (تصحيح) خطأ maxOf
                reliability = ReliabilityLevel.values()[maxOf(ReliabilityLevel.LOW.ordinal, reliability.ordinal - 1)]
                // 🟢 (تصحيح) خطأ 'warnings' + R.string
                improvements.add(0) // R.string.improve_check_correlation
            } else if (correlation > 0.99f) {
                // 🟢 (تصحيح) خطأ minOf
                reliability = ReliabilityLevel.values()[min(ReliabilityLevel.VERY_HIGH.ordinal, reliability.ordinal + 1)]
            }
        } else {
            reliability = ReliabilityLevel.VERY_LOW
        }

        if (pl != null && ll != null && pl > ll) {
            dataQuality = DataQuality.UNACCEPTABLE
            reliability = ReliabilityLevel.VERY_LOW
            improvements.add(0) // 🟢 (تصحيح) R.string.improve_pl_gt_ll
        }

        return QualityAssessment(
            dataQuality = dataQuality,
            calculationReliability = reliability,
            complianceWithStandards = if (numPoints >= 3) ComplianceLevel.FULL else ComplianceLevel.PARTIAL,
            recommendationsForImprovement = improvements
        )
    }
}

/**
 * يقوم بإنشاء بيانات مثال واقعية لاختبار حدود السيولة واللدونة.
 */
object AtterbergExampleDataGenerator {
    // تعريف أنواع التربة الشائعة مع نطاقات LL و PI المتوقعة
    private enum class SoilProfile(
        val descriptionResId: Int,
        val llRange: ClosedRange<Int>,
        val piRange: ClosedRange<Int>
    ) {
        // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
        LEAN_CLAY_CL(0, 30..50, 10..25), // R.string.example_cl
        FAT_CLAY_CH(0, 50..80, 25..50), // R.string.example_ch
        SILT_ML(0, 30..50, 4..10), // R.string.example_ml
        HIGH_PLASTIC_SILT_MH(0, 50..90, 10..25) // R.string.example_mh
    }

    // دالة إنشاء بيانات المثال
    fun generate(): ExampleAtterbergData {
        val profile = SoilProfile.values().random() // اختيار نوع تربة عشوائي
        val targetLL = Random.nextInt(profile.llRange.start, profile.llRange.endInclusive)
        val targetPI = Random.nextInt(profile.piRange.start, profile.piRange.endInclusive)
        val targetPL = targetLL - targetPI

        // إنشاء نقاط منحنى الانسياب (LL)
        val llSamples = mutableListOf<LiquidLimitSample>()
        val blows = listOf(15, 20, 25, 30, 35).shuffled() // خلط ترتيب الضربات
        // إنشاء ميل عشوائي طفيف لمنحنى الانسياب (Flow Index)
        val flowIndex = Random.nextDouble(8.0, 15.0)

        for (i in 0..2) { // إنشاء 3 نقاط
            val currentBlows = blows[i]
            // حساب المحتوى المائي المقابل بناءً على LL و Flow Index
            // LL = WC_N * (N / 25)^ (1 / FI)  =>  WC_N = LL / (N / 25)^(1 / FI)
            // بديل أبسط (خطي على مقياس لوغاريتمي): WC = LL - (log10(N) - log10(25)) * FI
            var wc = targetLL - (log10(currentBlows.toFloat()) - log10(25f)) * flowIndex
            // إضافة تشويش (noise) طفيف لتبدو البيانات واقعية
            wc += Random.nextDouble(-0.5, 0.5)

            llSamples.add(
                LiquidLimitSample(
                    id = i + 1,
                    blows = currentBlows.toString(),
                    waterContent = String.format(Locale.US, "%.1f", wc)
                )
            )
        }

        // إنشاء نقاط حد اللدونة (PL)
        val plSamples = (1..2).map {
            // إضافة تشويش طفيف حول القيمة المستهدفة
            val wc = targetPL + Random.nextDouble(-0.8, 0.8)
            PlasticLimitSample(
                id = it,
                waterContent = String.format(Locale.US, "%.1f", wc)
            )
        }

        // إرجاع بيانات المثال المنشأة
        return ExampleAtterbergData(
            descriptionResId = profile.descriptionResId,
            llSamples = llSamples,
            plSamples = plSamples
        )
    }
}