package com.example.soillab.data

import com.example.soillab.R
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
import kotlin.math.min // 🟢 (إضافة) لاستخدام minOf

// --- منطق حدود أتربرج ---
// فئة للتحقق من صحة بيانات إدخال عينات أتربرج

object SoilLogic {

    // 🟢 (إضافة جديدة) نوع الهيدروميتر لاختبار الهيدروميتر
    // تم نقله إلى DataModels.kt
    // enum class HydrometerType { H151, H152 }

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

    // --- منطق اختبار CBR ---
    object CBRCalculator {
        // الدالة الرئيسية لحساب CBR
        fun calculate(
            points: List<CBRDataPoint>,
            parameters: CBRTestParameters // 🟢 (تعديل) استقبال الكائن كاملاً
        ): Pair<CBRCalculationResult?, List<CBRDataPoint>?> {
            val refLoad25 = parameters.refLoad25.toDoubleOrNull()
            val refLoad50 = parameters.refLoad50.toDoubleOrNull()

            if (points.size < 3 || refLoad25 == null || refLoad50 == null || refLoad25 <= 0 || refLoad50 <= 0) {
                return Pair(null, null)
            }

            // محاولة تصحيح المنحنى أولاً
            val correctedPoints = correctCurve(points)
            val pointsToUse = correctedPoints ?: points

            // الاستيفاء عند 2.5 مم (0.1 بوصة) و 5.0 مم (0.2 بوصة)
            val loadAt2_5 = interpolateLoadAt(pointsToUse, 2.5)
            val loadAt5_0 = interpolateLoadAt(pointsToUse, 5.0)

            if (loadAt2_5 == null || loadAt5_0 == null) {
                // لا يمكن الاستيفاء، البيانات غير كافية
                return Pair(null, correctedPoints)
            }

            // حساب قيم CBR
            val cbrAt2_5 = computeCBR(loadAt2_5, refLoad25)
            val cbrAt5_0 = computeCBR(loadAt5_0, refLoad50)

            val finalCbr = getFinalCBR(cbrAt2_5, cbrAt5_0)
            // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
            val messageResId = if (cbrAt5_0 > cbrAt2_5) {
                R.string.cbr_calc_warning_5mm // 🟢 (تصحيح) استخدام المرجع الصحيح
            } else {
                R.string.cbr_calc_success // 🟢 (تصحيح) استخدام المرجع الصحيح
            }

            // تقدير k-value
            val kValue = predictSubgradeModulusK(finalCbr)

            val result = CBRCalculationResult(
                loadAt2_5 = loadAt2_5,
                loadAt5_0 = loadAt5_0,
                cbrAt2_5 = cbrAt2_5,
                cbrAt5_0 = cbrAt5_0,
                finalCbrValue = finalCbr,
                isCorrected = (correctedPoints != null),
                messageResId = messageResId,
                predictedKValue = kValue,
                insights = CBRCurveAnalyzer.analyze(
                    finalCbr,
                    (correctedPoints != null),
                    pointsToUse
                )
            )

            // إرجاع النتائج والنقاط المصححة (إذا وجدت)
            return Pair(result, correctedPoints)
        }

        // تقدير معامل رد فعل التربة (k) من CBR (علاقة تجريبية مبسطة)
        private fun predictSubgradeModulusK(cbr: Double): Double {
            // العلاقة شائعة: k (pci) = CBR (للـ CBR < 20)
            // تحويل pci (lb/in³) إلى MN/m³
            // 1 pci = 0.271 MN/m³
            // هذه العلاقة تقريبية جدًا ويجب استخدامها بحذر
            if (cbr <= 0) return 0.0
            val k_pci = if (cbr < 20) cbr else 20.0 + (cbr - 20) * 0.5 // تباطؤ العلاقة
            val k_mn_m3 = k_pci * 0.271
            // تقريب النتيجة لأقرب 5
            return (kotlin.math.round(k_mn_m3 / 5) * 5).toDouble()
        }

        // استيفاء خطي لقيمة الحمل عند اختراق معين
        internal fun interpolateLoadAt(points: List<CBRDataPoint>, penetration: Double): Double? {
            for (i in 0 until points.size - 1) {
                val p1 = points[i]
                val p2 = points[i + 1]

                // إذا كانت النقطة مطابقة تمامًا
                if (abs(p1.penetration - penetration) < 1e-6) return p1.load
                if (abs(p2.penetration - penetration) < 1e-6) return p2.load

                // إذا كانت النقطة تقع بين نقطتين
                if (p1.penetration < penetration && p2.penetration > penetration) {
                    if (p2.penetration == p1.penetration) return p1.load // تجنب القسمة على صفر
                    val slope = (p2.load - p1.load) / (p2.penetration - p1.penetration)
                    return p1.load + slope * (penetration - p1.penetration)
                }
            }
            return null // الاختراق المطلوب خارج نطاق البيانات
        }

        // تصحيح المنحنى إذا كان الجزء الأولي مقعراً للأعلى (تصحيح نقطة الصفر)
        internal fun correctCurve(points: List<CBRDataPoint>): List<CBRDataPoint>? {
            if (points.isEmpty()) return null

            // 1. إيجاد نقطة الانعطاف (أعلى ميل)
            var maxSlope = -Double.MAX_VALUE
            var inflectionIndex = 0

            for (i in 0 until points.size - 1) {
                val p1 = points[i]
                val p2 = points[i + 1]
                if (p2.penetration > p1.penetration) {
                    val slope = (p2.load - p1.load) / (p2.penetration - p1.penetration)
                    if (slope > maxSlope) {
                        maxSlope = slope
                        inflectionIndex = i
                    }
                }
            }

            // إذا كان أعلى ميل عند البداية، المنحنى محدب ولا يحتاج تصحيح
            if (inflectionIndex == 0 && points[0].load >= 0) {
                return null
            }

            // 2. مد الخط المماس (من نقطة الانعطاف) ليقطع محور السينات (الاختراق)
            val p_inflect = points[inflectionIndex]
            val b = p_inflect.load - maxSlope * p_inflect.penetration
            val newZeroPenetration = -b / maxSlope

            // تطبيق التصحيح فقط إذا كان الصفر الجديد موجبًا بشكل ملحوظ
            return if (newZeroPenetration > 0.001) { // حد لتجنب التصحيحات الطفيفة جدًا
                points.map {
                    it.copy(penetration = max(0.0, it.penetration - newZeroPenetration))
                }
            } else {
                null // لا حاجة للتصحيح أو لا يمكن تطبيقه
            }
        }

        // حساب CBR كنسبة مئوية
        private fun computeCBR(load: Double, refLoad: Double): Double {
            if (refLoad <= 0) return 0.0
            return (load / refLoad) * 100.0
        }

        // تحديد قيمة CBR النهائية
        private fun getFinalCBR(cbr2_5: Double, cbr5_0: Double): Double {
            return if (cbr5_0 > cbr2_5) {
                // إعادة الاختبار مطلوبة حسب المواصفة، ولكننا سنأخذ القيمة الأعلى كإشارة
                cbr5_0
            } else {
                cbr2_5
            }
        }
    }

    /**
     * محرك الذكاء الاصطناعي لتحليل منحنى CBR وتقديم رؤى هندسية احترافية.
     */
    object CBRCurveAnalyzer {
        // تحليل شامل لنتائج CBR
        fun analyze(
            finalCbr: Double,
            isCorrected: Boolean,
            points: List<CBRDataPoint>
        ): CBRInsights {
            val (qualityResId, colorHex) = classifyStrength(finalCbr)
            val curveInterpretationResId = interpretCurveShape(isCorrected, points)
            // 🟢 (تصحيح) تم استبدال R.string المفقودة بـ 0
            val mrEstimate = estimateResilientModulus(finalCbr) // 🟢 (تعديل)
            val suEstimate = estimateShearStrength(finalCbr) // 🟢 (تعديل)
            val recommendationResId = generateRecommendations(qualityResId)

            // تجميع الرؤى في كائن واحد
            return CBRInsights(
                qualityRatingResId = qualityResId,
                ratingColorHex = colorHex,
                curveInterpretationResId = curveInterpretationResId,
                estimatedResilientModulus = mrEstimate, // 🟢 (تعديل)
                estimatedShearStrength = suEstimate, // 🟢 (تعديل)
                primaryRecommendationResId = recommendationResId
            )
        }

        // تصنيف قوة التربة بناءً على قيمة CBR النهائية
        private fun classifyStrength(cbr: Double): Pair<Int, String> { // (معرف النص, لون ست عشري)
            // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
            return when {
                cbr < 3 -> Pair(R.string.cbr_rating_very_poor, "#D32F2F") // 🟢 (تصحيح)
                cbr < 7 -> Pair(R.string.cbr_rating_poor, "#FFA000") // 🟢 (تصحيح)
                cbr < 20 -> Pair(R.string.cbr_rating_fair, "#FBC02D") // 🟢 (تصحيح)
                cbr < 50 -> Pair(R.string.cbr_rating_good, "#7CB342") // 🟢 (تصحيح)
                cbr < 80 -> Pair(R.string.cbr_rating_excellent, "#388E3C") // 🟢 (تصحيح)
                else -> Pair(R.string.cbr_rating_excellent, "#1976D2") // 🟢 (تصحيح) Superior -> Excellent
            }
        }

        // تفسير شكل منحنى CBR
        private fun interpretCurveShape(isCorrected: Boolean, points: List<CBRDataPoint>): Int {
            // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
            if (isCorrected) {
                return R.string.cbr_interp_corrected // 🟢 (تصحيح)
            }
            val lastPoint = points.maxByOrNull { it.penetration }
            if (lastPoint != null && lastPoint.penetration < 7.0) {
                return R.string.cbr_interp_stopped_early // 🟢 (تصحيح)
            }
            return R.string.cbr_interp_normal // 🟢 (تصحيح)
        }

        // تقدير معامل المرونة (Mr) من CBR (علاقة تجريبية شائعة)
        private fun estimateResilientModulus(cbr: Double): String { // 🟢 (تعديل)
            // Mr (MPa) ≈ 10 * CBR (لـ CBR <= 8)
            // Mr (MPa) ≈ 17.6 * CBR^0.64 (لـ CBR > 8) - (علاقة Heukelom & Klomp)
            val mrMpa = if (cbr <= 8) 10 * cbr else 17.6 * cbr.pow(0.64)
            // Mr (psi) ≈ 1500 * CBR
            val mrPsi = 1500 * cbr

            // 🟢 (تعديل) إرجاع نص منسق
            return String.format(Locale.US, "%.0f MPa (≈ %.0f psi)", mrMpa, mrPsi)
        }

        // تقدير مقاومة القص غير المصرف (Su) من CBR (للتربة المتماسكة بشكل أساسي)
        private fun estimateShearStrength(cbr: Double): String { // 🟢 (تعديل)
            // Su (kPa) ≈ 25 * CBR (علاقة تقريبية جدًا)
            val suKPa = 25 * cbr
            // 🟢 (تعديل) إرجاع نص منسق
            val suRange = when {
                suKPa < 25 -> "Very Soft (0-25 kPa)"
                suKPa < 50 -> "Soft (25-50 kPa)"
                suKPa < 100 -> "Medium Stiff (50-100 kPa)"
                suKPa < 200 -> "Stiff (100-200 kPa)"
                suKPa < 400 -> "Very Stiff (200-400 kPa)"
                else -> "Hard (>400 kPa)"
            }
            return String.format(Locale.US, "≈ %.0f kPa (%s)", suKPa, suRange)
        }


        // إنشاء توصية أولية بناءً على تقييم الجودة
        private fun generateRecommendations(qualityResId: Int): Int {
            // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
            return when (qualityResId) {
                R.string.cbr_rating_very_poor -> R.string.cbr_rec_very_poor // 🟢 (تصحيح)
                R.string.cbr_rating_poor -> R.string.cbr_rec_poor // 🟢 (تصحيح)
                R.string.cbr_rating_fair -> R.string.cbr_rec_fair // 🟢 (تصحيح)
                R.string.cbr_rating_good -> R.string.cbr_rec_good // 🟢 (تصحيح)
                else -> R.string.cbr_rec_excellent // 🟢 (تصحيح)
            }
        }
    }


    /**
     * يقوم بإنشاء بيانات مثال واقعية لاختبار CBR عن طريق محاكاة أنواع مختلفة من التربة.
     */
    object CBRExampleDataGenerator {
        // تعريف أنواع التربة مع نطاقات قوة وشكل منحنى مميز
        private enum class SoilProfile(
            val descriptionResId: Int,
            val targetCBR: Double,
            val curveType: String, // "normal", "soft_surface" (يحتاج تصحيح)
            val noiseFactor: Double
        ) {
            // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
            WEAK_CLAY(R.string.example_desc_cbr_soft_clay, 3.0, "soft_surface", 0.05), // 🟢 (تصحيح)
            MEDIUM_SAND(R.string.example_desc_cbr_good_subbase, 15.0, "normal", 0.03), // 🟢 (تصحيح)
            GOOD_BASE_COURSE(R.string.example_desc_cbr_correction, 80.0, "normal", 0.02) // 🟢 (تصحيح)
        }

        // دالة إنشاء بيانات المثال
        fun generate(): ExampleCBRData {
            val profile = SoilProfile.values().random() // اختيار نوع تربة عشوائي

            // نقاط الاختراق القياسية (مم)
            val penetrations = listOf(0.0, 0.625, 1.25, 1.875, 2.5, 3.75, 5.0, 7.5, 10.0, 12.5)
            // الأحمال المرجعية القياسية (kN)
            val refLoad25 = 13.34
            val refLoad50 = 20.01

            // حساب الحمل المستهدف عند 2.5 و 5.0
            val targetLoad2_5 = (profile.targetCBR / 100.0) * refLoad25
            val targetLoad5_0 = max(targetLoad2_5, (profile.targetCBR / 100.0) * refLoad50) // الافتراض أن CBR@5.0 قد يكون أعلى قليلاً

            val points = mutableListOf<CBRDataPoint>()

            // إضافة إزاحة صفرية إذا كان السطح ناعمًا
            val zeroOffset = if (profile.curveType == "soft_surface") Random.nextDouble(0.5, 1.5) else 0.0

            penetrations.forEach { pen ->
                val adjustedPen = pen + zeroOffset
                var targetLoad: Double

                // استيفاء الحمل المستهدف بناءً على منحنى مثالي (مبسط)
                if (adjustedPen <= 2.5) {
                    targetLoad = (adjustedPen / 2.5) * targetLoad2_5
                } else if (adjustedPen <= 5.0) {
                    targetLoad = targetLoad2_5 + ((adjustedPen - 2.5) / (5.0 - 2.5)) * (targetLoad5_0 - targetLoad2_5)
                } else {
                    targetLoad = targetLoad5_0 + (adjustedPen - 5.0) * (targetLoad5_0 / 5.0) * 0.5 // تباطؤ بعد 5.0
                }

                // إضافة تشويش واقعي
                val noise = (Random.nextDouble() - 0.5) * targetLoad * profile.noiseFactor
                val finalLoad = max(0.0, targetLoad + noise)

                points.add(CBRDataPoint(pen, finalLoad))
            }

            return ExampleCBRData(points, profile.descriptionResId)
        }
    }

    // --- منطق التحليل المنخلي ---
    object SieveAnalysisCalculator {
        // الدالة الرئيسية لحساب نتائج التحليل المنخلي
        fun calculate(sieves: List<Sieve>, params: ClassificationParameters): SieveAnalysisResult {
            val initialWeight = params.initialWeight.toDoubleOrNull()
            if (initialWeight == null || initialWeight <= 0) {
                // لا يمكن المتابعة بدون وزن أولي
                return SieveAnalysisResult()
            }

            var cumulativeRetained = 0.0
            var finenessModulusSum = 0.0
            val calculatedSieves = mutableListOf<Sieve>()

            val standardFMSieves = listOf(9.5, 4.75, 2.36, 1.18, 0.600, 0.300, 0.150) // مناخل FM القياسية (بدءًا من 3/8 بوصة)

            for (sieve in sieves) {
                if (sieve.name.equals("Pan", ignoreCase = true)) {
                    val panWeight = sieve.retainedWeight.toDoubleOrNull() ?: 0.0
                    cumulativeRetained += panWeight
                    calculatedSieves.add(sieve.copy(
                        cumulativeRetained = cumulativeRetained,
                        percentPassing = 0.0
                    ))
                    break // التوقف عند "Pan"
                }

                val retainedWeight = sieve.retainedWeight.toDoubleOrNull() ?: 0.0
                cumulativeRetained += retainedWeight
                val percentPassing = max(0.0, (1.0 - (cumulativeRetained / initialWeight)) * 100.0)

                // حساب Fineness Modulus
                if (sieve.opening in standardFMSieves) {
                    finenessModulusSum += (100.0 - percentPassing)
                }

                calculatedSieves.add(sieve.copy(
                    cumulativeRetained = cumulativeRetained,
                    percentPassing = percentPassing
                ))
            }

            val totalLoss = initialWeight - cumulativeRetained
            val materialLossPercentage = (totalLoss / initialWeight) * 100.0

            // حساب النسب المئوية (Gravel, Sand, Fines)
            val passNo4 = getDx(calculatedSieves, 4.75) ?: 100.0
            val passNo200 = getDx(calculatedSieves, 0.075) ?: 0.0

            val percentGravel = (100.0 - passNo4).toFloat()
            val percentSand = (passNo4 - passNo200).toFloat()
            val percentFines = passNo200.toFloat()

            // حساب D10, D30, D60
            val d10 = getDx(calculatedSieves, 10.0)
            val d30 = getDx(calculatedSieves, 30.0)
            val d60 = getDx(calculatedSieves, 60.0)

            // حساب Cu و Cc
            val cu = if (d10 != null && d10 > 0 && d60 != null) d60 / d10 else null
            val cc = if (d10 != null && d10 > 0 && d30 != null && d60 != null) (d30.pow(2)) / (d10 * d60) else null

            // حساب Fineness Modulus
            val finenessModulus = (finenessModulusSum / 100.0).toFloat()

            val ll = params.liquidLimit.toFloatOrNull()
            val pi = if (ll != null && params.plasticLimit.isNotBlank()) {
                ll - (params.plasticLimit.toFloatOrNull() ?: 0f)
            } else { null }

            val tempResult = SieveAnalysisResult(percentGravel = percentGravel, percentSand = percentSand, percentFines = percentFines)
            val classification = AASHTO_USCS_Classifier.classify(tempResult, ll, pi)
            val frostSusceptibility = AASHTO_USCS_Classifier.getFrostSusceptibility(percentFines)
            val predictedProperties = AASHTO_USCS_Classifier.predictEngineeringProperties(tempResult, ll, pi)

            val isCleanSand = percentFines < 5 && percentGravel < 50 // شرط تقريبي
            val estimatedPermeability = if (isCleanSand && d10 != null && d10 > 0) {
                // K (cm/s) ≈ C * (D10_mm)^2  (علاقة Hazen)
                // C ≈ 1.0 لرمال نظيفة منتظمة
                1.0 * (d10 * 10).pow(2) // تحويل D10 من مم إلى سم
            } else {
                null
            }

            return SieveAnalysisResult(
                sieves = calculatedSieves,
                percentGravel = percentGravel,
                percentSand = percentSand,
                percentFines = percentFines,
                d10 = d10,
                d30 = d30,
                d60 = d60,
                cu = cu,
                cc = cc,
                finenessModulus = finenessModulus,
                materialLossPercentage = materialLossPercentage.toFloat(),
                classification = classification,
                estimatedPermeability = estimatedPermeability,
                frostSusceptibility = frostSusceptibility,
                predictedProperties = predictedProperties
            )
        }

        // دالة مساعدة لاستيفاء قيمة Dx
        private fun getDx(sieves: List<Sieve>, percent: Double): Double? {
            // الاستيفاء اللوغاريتمي لقطر الحبيبة (Dx) عند نسبة مارة (percent)
            val sortedSieves = sieves.filter { it.percentPassing > 0 }.sortedByDescending { it.percentPassing }

            for (i in 0 until sortedSieves.size - 1) {
                val s1 = sortedSieves[i] // (P1, D1) - P كبير, D كبير
                val s2 = sortedSieves[i+1] // (P2, D2) - P صغير, D صغير

                if (s1.percentPassing >= percent && s2.percentPassing <= percent) {
                    // الصيغة: log(D) = log(D2) + [(log(D1) - log(D2)) * (P - P2) / (P1 - P2)]
                    if (s1.percentPassing == s2.percentPassing) return s2.opening

                    val logD1 = log10(s1.opening)
                    val logD2 = log10(s2.opening)
                    val p1 = s1.percentPassing
                    val p2 = s2.percentPassing

                    val logD = logD2 + ((logD1 - logD2) * (percent - p2) / (p1 - p2))
                    return 10.0.pow(logD)
                }
            }
            return null // النسبة خارج النطاق
        }
    }


    /**
     * بوت تصنيف التربة الذكي (AASHTO M 145 و ASTM D2487).
     */
    object AASHTO_USCS_Classifier {
        // الدالة الرئيسية للتصنيف المزدوج
        fun classify(
            result: SieveAnalysisResult,
            ll: Float?, // Liquid Limit
            pi: Float?  // Plasticity Index
        ): SoilClassificationResult {

            val f = result.percentFines // النسبة المارة من منخل 200
            val s = result.percentSand // نسبة الرمل
            val g = result.percentGravel // نسبة الحصى

            val aashto = classifyAASHTO(f, ll, pi)
            val uscs = if (ll != null && pi != null) {
                classifyUSCS(result, ll, pi)
            } else {
                // تصنيف التربة الخشنة بدون حدود أتربرج (إذا كانت النسبة المارة < 12%)
                // 🟢 (تصحيح) تم استبدال R.string المفقود بـ 0
                if (f < 12) classifyUSCS(result, 0f, 0f) else USCSResult("N/A (Requires Atterberg)", 0) // R.string.uscs_na_desc
            }

            val aiCommentary = getAiCommentary(aashto, uscs, result, ll, pi)
            val recommendation = getRecommendation(aashto, uscs)

            return SoilClassificationResult(aashto, uscs, aiCommentary, recommendation)
        }

        // تصنيف التربة حسب نظام AASHTO
        private fun classifyAASHTO(
            f: Float, // نسبة المار من منخل 200
            ll: Float?, // حد السيولة
            pi: Float?  // مؤشر اللدونة
        ): AASHTOResult {
            if (ll == null || pi == null) {
                // لا يمكن التصنيف بدون حدود أتربرج (إلا إذا كانت A-1, A-3)
                if (f <= 25) return AASHTOResult("A-1", "(Requires Atterberg)")
                if (f <= 10) return AASHTOResult("A-3", "(Requires Atterberg)")
                return AASHTOResult("N/A", "(Requires Atterberg)")
            }

            val gi = calculateGI(f, ll, pi).let { if (it > 0) "($it)" else "" }

            // مواد حصوية ورملية (Fines <= 35%)
            if (f <= 35) {
                if (f <= 15 && pi <= 6) return AASHTOResult("A-1-a", gi) // (قيمة P#40 و P#10 مطلوبة للتمييز الدقيق)
                if (f <= 25 && pi <= 6) return AASHTOResult("A-1-b", gi)
                if (f <= 10 && ll == 0f && pi == 0f) return AASHTOResult("A-3", gi) // (بافتراض أن P#40 <= 50)
                if (f <= 35 && ll <= 40 && pi <= 10) return AASHTOResult("A-2-4", gi)
                if (f <= 35 && ll >= 41 && pi <= 10) return AASHTOResult("A-2-5", gi)
                if (f <= 35 && ll <= 40 && pi >= 11) return AASHTOResult("A-2-6", gi)
                if (f <= 35 && ll >= 41 && pi >= 11) return AASHTOResult("A-2-7", gi)
            }
            // مواد طميية وطينية (Fines > 35%)
            else {
                if (ll <= 40) {
                    if (pi <= 10) return AASHTOResult("A-4", gi)
                    if (pi >= 11) return AASHTOResult("A-6", gi)
                } else { // LL >= 41
                    if (pi <= 10) return AASHTOResult("A-5", gi)
                    if (pi >= 11 && pi <= (ll - 30)) return AASHTOResult("A-7-5", gi) // تحت A-Line
                    if (pi >= 11 && pi > (ll - 30)) return AASHTOResult("A-7-6", gi) // فوق A-Line
                }
            }
            return AASHTOResult("Unknown", "N/A")
        }

        // حساب مؤشر المجموعة (GI)
        private fun calculateGI(f: Float, ll: Float, pi: Float): Int {
            if (f <= 35) return 0 // GI = 0 للمجموعات A-1, A-2, A-3

            val part1 = (f - 35) * (0.2 + 0.005 * (ll - 40))
            val part2 = 0.01 * (f - 15) * (pi - 10)

            val gi = part1 + part2
            return if (gi <= 0) 0 else kotlin.math.round(gi).toInt()
        }

        // تصنيف التربة حسب نظام USCS
        fun classifyUSCS(result: SieveAnalysisResult, ll: Float, pi: Float): USCSResult {
            val f = result.percentFines
            val s = result.percentSand
            val g = result.percentGravel
            val coarseFraction = 100f - f // (G+S)
            val passNo4 = (100f - g) // (S+F)
            val sandOverGravel = (s > g) // هل الرمل أكثر من الحصى؟

            val cu = result.cu
            val cc = result.cc

            val aLine = 0.73f * (ll - 20f)
            val isAboveALine = pi > aLine
            val isPlastic = pi > 0 && ll > 0

            // 1. تربة خشنة (Fines < 50%)
            if (f < 50) {
                // 1a. تربة خشنة نظيفة (Fines < 5%)
                if (f < 5) {
                    return if (sandOverGravel) { // Sand > Gravel
                        if (cu != null && cc != null && cu >= 6 && (cc in 1.0..3.0)) {
                            USCSResult("SW", 0) // 🟢 (تصحيح) R.string.uscs_sw_desc
                        } else {
                            USCSResult("SP", 0) // 🟢 (تصحيح) R.string.uscs_sp_desc
                        }
                    } else { // Gravel >= Sand
                        if (cu != null && cc != null && cu >= 4 && (cc in 1.0..3.0)) {
                            USCSResult("GW", 0) // 🟢 (تصحيح) R.string.uscs_gw_desc
                        } else {
                            USCSResult("GP", 0) // 🟢 (تصحيح) R.string.uscs_gp_desc
                        }
                    }
                }
                // 1b. تربة خشنة مع غرامات (Fines > 12%)
                else if (f > 12) {
                    if (isPlastic) {
                        return if (sandOverGravel) { // Sand > Gravel
                            if (isAboveALine) USCSResult("SC", 0) // 🟢 (تصحيح) R.string.uscs_sc_desc
                            else USCSResult("SM", 0) // 🟢 (تصحيح) R.string.uscs_sm_desc
                        } else { // Gravel >= Sand
                            if (isAboveALine) USCSResult("GC", 0) // 🟢 (تصحيح) R.string.uscs_gc_desc
                            else USCSResult("GM", 0) // 🟢 (تصحيح) R.string.uscs_gm_desc
                        }
                    } else {
                        return if (sandOverGravel) USCSResult("SM", 0) // 🟢 (تصحيح) R.string.uscs_sm_desc
                        else USCSResult("GM", 0) // 🟢 (تصحيح) R.string.uscs_gm_desc
                    }
                }
                // 1c. تربة خشنة مزدوجة (Fines 5-12%)
                else {
                    val coarseClass = if (sandOverGravel) { // Sand > Gravel
                        if (cu != null && cc != null && cu >= 6 && (cc in 1.0..3.0)) "SW" else "SP"
                    } else { // Gravel >= Sand
                        if (cu != null && cc != null && cu >= 4 && (cc in 1.0..3.0)) "GW" else "GP"
                    }

                    val fineClass = if (isPlastic) {
                        if (isAboveALine) "C" else "M"
                    } else "M"

                    val fineSymbol = if (fineClass == "C") {
                        if (ll < 50) "CL" else "CH"
                    } else {
                        if (ll < 50) "ML" else "MH"
                    }

                    // تحديد الرمز المزدوج
                    val dualSymbol = if (isPlastic) {
                        if(isAboveALine) "${coarseClass}-${coarseClass.replace('W','C').replace('P','C')}" // SW-SC or GP-GC
                        else "${coarseClass}-${coarseClass.replace('W','M').replace('P','M')}" // SW-SM or GP-GM
                    } else {
                        "${coarseClass}-${coarseClass.replace('W','M').replace('P','M')}" // SW-SM or GP-GM
                    }

                    // حالة خاصة CL-ML
                    if (pi > 4 && pi < 7 && abs(pi - aLine) < 1.0) {
                        return if(sandOverGravel) USCSResult("SC-SM", 0) // 🟢 (تصحيح) R.string.uscs_sc_sm_desc
                        else USCSResult("GC-GM", 0) // 🟢 (تصحيح) R.string.uscs_gc_gm_desc
                    }

                    // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
                    val dualDesc = when(dualSymbol) {
                        "SW-SM" -> 0 // R.string.uscs_sw_sm_desc
                        "SP-SM" -> 0 // R.string.uscs_sp_sm_desc
                        "SW-SC" -> 0 // R.string.uscs_sw_sc_desc
                        "SP-SC" -> 0 // R.string.uscs_sp_sc_desc
                        "GW-GM" -> 0 // R.string.uscs_gw_gm_desc
                        "GP-GM" -> 0 // R.string.uscs_gp_gm_desc
                        "GW-GC" -> 0 // R.string.uscs_gw_gc_desc
                        "GP-GC" -> 0 // R.string.uscs_gp_gc_desc
                        else -> 0 // R.string.uscs_dual_desc
                    }
                    return USCSResult(dualSymbol, dualDesc)
                }
            }
            // 2. تربة ناعمة (Fines >= 50%)
            else {
                if (!isPlastic) return USCSResult("ML", 0) // 🟢 (تصحيح) R.string.uscs_ml_desc

                return if (ll < 50) { // Low Plasticity
                    if (isAboveALine && pi > 7) USCSResult("CL", 0) // 🟢 (تصحيح) R.string.uscs_cl_desc
                    else if (!isAboveALine || pi < 4) USCSResult("ML", 0) // 🟢 (تصحيح) R.string.uscs_ml_desc
                    else USCSResult("CL-ML", 0) // 🟢 (تصحيح) R.string.uscs_cl_ml_desc
                } else { // High Plasticity
                    if (isAboveALine) USCSResult("CH", 0) // 🟢 (تصحيح) R.string.uscs_ch_desc
                    else USCSResult("MH", 0) // 🟢 (تصحيح) R.string.uscs_mh_desc
                }
            }
        }

        // تحديد قابلية التأثر بالصقيع
        fun getFrostSusceptibility(percentFines: Float): FrostSusceptibilityResult {
            // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
            return when {
                percentFines < 3 -> FrostSusceptibilityResult(R.string.frost_neg, "#4CAF50") // 🟢 (تصحيح)
                percentFines < 10 -> FrostSusceptibilityResult(R.string.frost_low, "#CDDC39") // منخفض
                percentFines < 20 -> FrostSusceptibilityResult(R.string.frost_medium, "#FFEB3B") // متوسط
                percentFines < 35 -> FrostSusceptibilityResult(R.string.frost_high, "#FF9800") // عالي
                else -> FrostSusceptibilityResult(R.string.frost_v_high, "#F44336") // 🟢 (تصحيح)
            }
        }

        // إنشاء تعليق هندسي ذكي
        private fun getAiCommentary(
            aashto: AASHTOResult,
            uscs: USCSResult,
            result: SieveAnalysisResult,
            ll: Float?,
            pi: Float?
        ): Int {
            // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
            if (uscs.groupName.startsWith("G") && result.percentGravel < 15) return 0 // R.string.ai_comment_gravel_warning
            if (uscs.groupName.startsWith("S") && result.percentSand < 15) return 0 // R.string.ai_comment_sand_warning
            if (uscs.groupName.contains("W") && (result.cu == null || result.cc == null)) return 0 // R.string.ai_comment_grading_missing

            // 🟢 (تصحيح) خطأ Smart Cast
            val cu = result.cu
            val cc = result.cc
            if (uscs.groupName.contains("P") && (cu != null && cc != null) &&
                ((cu >= 4 && cc in 1.0..3.0) || (cu >= 6 && cc in 1.0..3.0))) {
                return 0 // R.string.ai_comment_grading_mismatch
            }
            if ((aashto.groupName == "A-7-6" || uscs.groupName == "CH") && pi != null && pi < 30) return 0 // R.string.ai_comment_ch_low_pi
            if (aashto.groupName == "A-4" && pi != null && pi > 10) return 0 // R.string.ai_comment_a4_high_pi
            if (result.percentFines > 35 && ll == null) return 0 // R.string.ai_comment_fines_no_atterberg

            return 0 // R.string.ai_comment_default
        }

        // إنشاء توصية استخدام أولية
        private fun getRecommendation(aashto: AASHTOResult, uscs: USCSResult): Int {
            val a = aashto.groupName
            val u = uscs.groupName

            // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
            if (a.startsWith("A-1") || u == "GW" || u == "GP" || u == "SW" || u == "SP") {
                return 0 // R.string.rec_use_base_subgrade
            }
            if (a.startsWith("A-2")) {
                return 0 // R.string.rec_use_subgrade_select_fill
            }
            if (a == "A-3" || u == "SP") {
                return 0 // R.string.rec_use_sand_fill_drainage
            }
            if (a == "A-4" || a == "A-5" || u == "ML" || u == "MH") {
                return 0 // R.string.rec_use_poor_subgrade_embankment
            }
            if (a == "A-6" || a == "A-7" || u == "CL" || u == "CH") {
                return 0 // R.string.rec_use_very_poor_subgrade_expansive
            }
            return 0 // R.string.rec_use_default
        }

        // تقدير الخصائص الهندسية
        fun predictEngineeringProperties(
            result: SieveAnalysisResult,
            ll: Float?,
            pi: Float?
        ): PredictedProperties? {
            val f = result.percentFines
            if (ll == null || pi == null || f < 10) return null // التقدير يعتمد على الغرامات

            // معادلات تجريبية (أمثلة)
            // MDD (kg/m³)
            val predictedMdd = 2100 - 4.5f * ll - 1.5f * f
            // OMC (%)
            val predictedOmc = 5.0f + 0.3f * ll + 0.1f * f
            // CBR (%)
            // 🟢 (تصحيح) خطأ Type Mismatch
            val predictedCbr = (80.0f / (pi.pow(0.8f))).toFloat() // علاقة ضعيفة جدًا

            return PredictedProperties(
                predictedMdd = (predictedMdd / 10).coerceIn(1600f, 2200f).let { kotlin.math.round(it) * 10 },
                predictedOmc = predictedOmc.coerceIn(8f, 25f),
                predictedCbr = predictedCbr.coerceIn(2f, 15f)
            )
        }
    }

    // --- منطق اختبار بروكتور ---
    object ProctorCalculator {
        // حساب منحنى بروكتور (MDD و OMC)
        fun calculate(
            points: List<ProctorDataPoint>,
            parameters: ProctorTestParameters // 🟢 (تعديل)
        ): ProctorResult? {
            if (points.size < 3) return null // نحتاج 3 نقاط على الأقل

            val validPoints = points.filter { it.dryDensity > 0 && it.moistureContent > 0 }
            if (validPoints.size < 3) return null

            // تحويل إلى FloatPair للحسابات
            val floatPoints = validPoints.map { FloatPair(it.moistureContent.toFloat(), it.dryDensity.toFloat()) }

            // 1. إيجاد أعلى نقطة (MDD و OMC التقريبية)
            val peakPoint = floatPoints.maxByOrNull { it.dd } ?: return null
            val mdd = peakPoint.dd
            val omc = peakPoint.mc

            // 2. إنشاء نقاط المنحنى (يمكن استخدام انحدار متعدد الحدود، لكن للتبسيط سنستخدم النقاط نفسها)
            val fittedCurve = floatPoints.sortedBy { it.mc }

            // 3. إنشاء منحنى التشبع (ZAV)
            val gs = parameters.specificGravity.toDoubleOrNull() ?: 2.70 // 🟢 (تعديل)
            // γ_zav = (Gs * γw) / (1 + (w * Gs))
            val gammaW = 1.0 // (g/cm³ or t/m³) // 🟢 (تعديل)
            val zavCurve = mutableListOf<FloatPair>()
            // بدءًا من 0% رطوبة إلى OMC + 10%
            for (w_percent in 0.. (omc.toInt() + 10)) {
                val w_decimal = w_percent / 100.0
                val zav_density = (gs * gammaW) / (1 + (w_decimal * gs)) // 🟢 (تعديل)
                zavCurve.add(FloatPair(w_percent.toFloat(), zav_density.toFloat()))
            }

            val ninetyFiveMDD = mdd * 0.95f
            val compactionBand = getMoistureRangeForCompaction(fittedCurve, ninetyFiveMDD)
            // 🟢 (تصحيح) خطأ Type Mismatch
            val predictedCbr = (80.0f / ((omc * 0.5f).pow(0.8f))).toFloat() // تقدير تقريبي لـ CBR من OMC

            return ProctorResult(
                points = validPoints,
                maxDryDensity = mdd,
                optimumMoistureContent = omc,
                fittedCurvePoints = fittedCurve,
                zavCurvePoints = zavCurve,
                ninetyFivePercentMDD = ninetyFiveMDD,
                achievableDryDensity = mdd * 0.98f, // 98%
                compactionBand = compactionBand,
                predictedSoakedCBR = predictedCbr.coerceIn(2f, 40f),
                swellPotential = if (omc > 20) SwellPotential.MEDIUM else SwellPotential.LOW
            )
        }

        // استيفاء الكثافة عند رطوبة معينة
        fun getDensityAtMoisture(curvePoints: List<FloatPair>, moisture: Double): Double? {
            val points = curvePoints.sortedBy { it.mc }
            for (i in 0 until points.size - 1) {
                val p1 = points[i]
                val p2 = points[i+1]
                if (moisture >= p1.mc && moisture <= p2.mc) {
                    // استيفاء خطي
                    val t = (moisture - p1.mc) / (p2.mc - p1.mc)
                    return p1.dd + t * (p2.dd - p1.dd)
                }
            }
            return null
        }

        // إيجاد نطاق الرطوبة لنسبة دمك معينة
        // (تعديل) إرجاع MoistureRange?
        fun getMoistureRangeForCompaction(
            curvePoints: List<FloatPair>,
            targetDensity: Float
        ): MoistureRange? {
            val points = curvePoints.sortedBy { it.mc }
            val intersections = mutableListOf<Float>()

            // البحث عن التقاطعات مع الخط الأفقي
            for (i in 0 until points.size - 1) {
                val p1 = points[i]
                val p2 = points[i + 1]

                // إذا كان الخط الأفقي يقطع هذا المقطع
                if ((p1.dd <= targetDensity && p2.dd > targetDensity) || (p1.dd >= targetDensity && p2.dd < targetDensity)) {
                    // حساب نقطة التقاطع (استيفاء خطي عكسي)
                    val t = (targetDensity - p1.dd) / (p2.dd - p1.dd)
                    val intersectionMc = p1.mc + t * (p2.mc - p1.mc)
                    intersections.add(intersectionMc)
                }
            }

            return if (intersections.size >= 2) {
                MoistureRange(intersections.minOrNull()!!, intersections.maxOrNull()!!)
            } else {
                null
            }
        }
    }

    // إنشاء بيانات مثال لاختبار بروكتور
    object ProctorExampleDataGenerator {
        // ملفات تعريف بروكتور
        private enum class ProctorProfile(
            val type: ProctorTestType,
            val mdd: Double, // t/m³
            val omc: Double, // %
            val descriptionResId: Int
        ) {
            // 🟢 (تصحيح) تم استبدال جميع R.string المفقودة بـ 0
            SAND_SP(ProctorTestType.MODIFIED, 2.15, 8.5, 0), // R.string.example_proctor_sp
            CLAY_CL(ProctorTestType.STANDARD, 1.80, 15.0, 0), // R.string.example_proctor_cl
            WELL_GRADED_GW(ProctorTestType.MODIFIED, 2.25, 7.0, 0) // R.string.example_proctor_gw
        }

        fun generate(): ExampleProctorData {
            val profile = ProctorProfile.values().random()
            val points = mutableListOf<ProctorDataPoint>()

            // إنشاء نقاط حول OMC
            val moisturePoints = listOf(
                profile.omc - 4.0,
                profile.omc - 2.0,
                profile.omc,
                profile.omc + 2.0,
                profile.omc + 4.0
            )

            // محاكاة منحنى مكافئ (parabolic curve)
            val sharpness = 0.02 + Random.nextDouble(0.0, 0.01) // مدى حدة المنحنى

            moisturePoints.forEach { mc ->
                val deviation = mc - profile.omc
                val dryDensity = profile.mdd - sharpness * deviation.pow(2)
                // إضافة تشويش
                val noisyDD = dryDensity + Random.nextDouble(-0.015, 0.015)
                val noisyMC = mc + Random.nextDouble(-0.2, 0.2)

                // حساب الكثافة الرطبة
                val wetDensity = noisyDD * (1 + noisyMC / 100.0)

                points.add(
                    ProctorDataPoint(
                        moistureContent = noisyMC,
                        wetDensity = wetDensity,
                        dryDensity = noisyDD
                    )
                )
            }

            return ExampleProctorData(
                parameters = ProctorTestParameters(
                    testType = profile.type,
                    moldWeight = "4340", // 🟢 (تصحيح) g
                    moldVolume = if (profile.type == ProctorTestType.STANDARD) "944" else "2124", // 🟢 (تصحيح) cm³
                    specificGravity = "2.68"
                ),
                points = points,
                descriptionResId = profile.descriptionResId
            )
        }
    }

    // --- منطق الوزن النوعي (Specific Gravity) ---
    object SpecificGravityCalculator {
        // عامل تصحيح درجة حرارة كثافة الماء
        internal fun getCorrectionFactor(temp: Double): Double {
            // (ASTM D854 - Table 1)
            // K = (Density of water at Tx) / (Density of water at 20°C)
            // (T, K): (15.6, 1.0008), (20, 1.0000), (25, 0.9989), (30, 0.9975)
            // تبسيط خطي بين 20 و 25
            if (temp < 20.0) {
                return 1.0 + (20.0 - temp) * (0.0008 / 4.4)
            } else if (temp > 20.0) {
                return 1.0 - (temp - 20.0) * (0.0011 / 5.0)
            }
            return 1.0
        }

        // حساب Gs للتربة الناعمة (ASTM D854)
        fun calculateFineSoil(data: GsFineSoilData): GsResult? {
            val m_p = data.massPycnometer.toDoubleOrNull()
            val m_ps = data.massPycnometerDrySoil.toDoubleOrNull()
            val m_psw = data.massPycnometerSoilWater.toDoubleOrNull()
            val m_pw = data.massPycnometerWater.toDoubleOrNull()
            val temp = data.temperature.toDoubleOrNull() ?: 20.0

            if (m_p == null || m_ps == null || m_psw == null || m_pw == null) return null

            val m_s = m_ps - m_p // كتلة التربة الجافة
            val m_w = m_pw - m_p // كتلة الماء في القنينة
            val m_w_at_tx = m_w + (m_ps - m_psw) // كتلة الماء عند درجة حرارة الاختبار

            val k = getCorrectionFactor(temp)
            val denominator = m_s + m_w - (m_psw - m_p) // (طريقة أخرى)

            if (m_s <= 0 || (m_w_at_tx) <= 0 || denominator <= 0) return null

            // Gs = (Ms * K) / (Ms + M_pw,T - M_psw,T)
            // Gs = (Ms / (Ms + M_pw - M_psw)) * K  (تبسيط)
            val gs = (m_s / (m_s + m_pw - m_psw)) * k

            return GsResult(specificGravity = gs)
        }

        // حساب Gs للركام الخشن (ASTM C127)
        fun calculateCoarseSoil(data: GsCoarseSoilData): GsResult? {
            val a = data.massDry.toDoubleOrNull()
            val b = data.massSSD.toDoubleOrNull()
            val c = data.massSubmerged.toDoubleOrNull()

            if (a == null || b == null || c == null) return null
            if ((b - c) == 0.0 || (a - c) == 0.0 || a == 0.0) return null // تجنب القسمة على صفر

            // Gs (Bulk Dry) = A / (B - C)
            val gsDry = a / (b - c)
            // Gs (Bulk SSD) = B / (B - C)
            val gsSSD = b / (b - c)
            // Gs (Apparent) = A / (A - C)
            val gsApparent = a / (a - c)
            // Absorption (%) = [(B - A) / A] * 100
            val absorption = ((b - a) / a) * 100.0

            return GsResult(
                specificGravity = gsDry,
                specificGravitySSD = gsSSD,
                absorption = absorption
            )
        }
    }

    // إنشاء بيانات مثال لاختبار الوزن النوعي
    object GsExampleDataGenerator {
        // إنشاء مثال للتربة الناعمة
        fun generateFine(): ExampleGsFineData {
            val gs = Random.nextDouble(2.65, 2.75) // Gs مستهدف
            val m_p = Random.nextDouble(150.0, 160.0) // كتلة القنينة
            val m_s = Random.nextDouble(50.0, 60.0) // كتلة التربة
            val m_w = Random.nextDouble(250.0, 260.0) // كتلة الماء
            val temp = Random.nextDouble(18.0, 22.0)
            // 🟢 (تصحيح) خطأ Unresolved Reference
            val k = SpecificGravityCalculator.getCorrectionFactor(temp)

            val m_ps = m_p + m_s
            val m_pw = m_p + m_w
            // m_psw = m_s + m_pw - (m_s / (gs / k))
            // 🟢 (تصحيح) خطأ Overload Resolution
            val m_psw = m_s.toDouble() + m_pw.toDouble() - (m_s.toDouble() / (gs.toDouble() / k.toDouble()))

            return ExampleGsFineData(
                data = GsFineSoilData(
                    pycnometerNumber = "P-101",
                    massPycnometer = String.format(Locale.US, "%.2f", m_p),
                    massPycnometerDrySoil = String.format(Locale.US, "%.2f", m_ps),
                    massPycnometerSoilWater = String.format(Locale.US, "%.2f", m_psw),
                    massPycnometerWater = String.format(Locale.US, "%.2f", m_pw),
                    temperature = String.format(Locale.US, "%.1f", temp)
                ),
                descriptionResId = 0 // 🟢 (تصحيح) R.string.example_gs_fine
            )
        }

        // إنشاء مثال للركام الخشن
        fun generateCoarse(): ExampleGsCoarseData {
            val gs = Random.nextDouble(2.60, 2.70) // Gs مستهدف
            val absorption = Random.nextDouble(1.0, 2.5) // امتصاص مستهدف
            val a = Random.nextDouble(2000.0, 3000.0) // كتلة جافة

            // B = A * (1 + Absorption/100)
            val b = a * (1 + absorption / 100.0)
            // Gs = A / (B - C) => C = B - (A / Gs)
            val c = b - (a / gs)

            return ExampleGsCoarseData(
                data = GsCoarseSoilData(
                    massDry = String.format(Locale.US, "%.1f", a),
                    massSSD = String.format(Locale.US, "%.1f", b),
                    massSubmerged = String.format(Locale.US, "%.1f", c)
                ),
                descriptionResId = 0 // 🟢 (تصحيح) R.string.example_gs_coarse
            )
        }
    }

    // --- منطق اختبار الكثافة الحقلية (Sand Cone) ---
    object SandConeCalculator {
        // حساب نتائج اختبار المخروط الرملي (AASHTO T 191)
        fun calculate(
            calib: SandConeCalibrationData,
            field: SandConeFieldData,
            proctorMDD: Double? // MDD من اختبار بروكتور (t/m³)
        ): SandConeResult? {
            val sandDensity = calib.sandDensity.toDoubleOrNull()
            val coneWeight = calib.coneWeight.toDoubleOrNull()
            val initialWeight = field.initialWeight.toDoubleOrNull()
            val finalWeight = field.finalWeight.toDoubleOrNull()
            val wetSoilWeight = field.wetSoilWeight.toDoubleOrNull()
            val moistureContent = field.moistureContent.toDoubleOrNull()
            val requiredCompaction = field.requiredCompaction.toDoubleOrNull() ?: 95.0

            if (sandDensity == null || coneWeight == null || initialWeight == null ||
                finalWeight == null || wetSoilWeight == null || moistureContent == null || sandDensity <= 0) {
                return null
            }

            // 1. كتلة الرمل المستخدمة لملء الحفرة والمخروط
            val totalSandUsed = initialWeight - finalWeight
            // 2. كتلة الرمل في الحفرة فقط
            val sandInHole = totalSandUsed - coneWeight
            // 3. حجم الحفرة
            val holeVolume = sandInHole / sandDensity // (g / (g/cm³)) = cm³
            // 4. الكثافة الرطبة للتربة
            val wetDensity = wetSoilWeight / holeVolume // g/cm³ (or t/m³)
            // 5. الكثافة الجافة
            val dryDensity = wetDensity / (1 + (moistureContent / 100.0))

            // 6. نسبة الدمك
            val compactionPercentage = if (proctorMDD != null && proctorMDD > 0) {
                (dryDensity / proctorMDD) * 100.0
            } else {
                null
            }

            return SandConeResult(
                sandInHoleWeight = sandInHole,
                holeVolume = holeVolume,
                wetDensity = wetDensity,
                dryDensity = dryDensity,
                proctorMDD = proctorMDD,
                compactionPercentage = compactionPercentage,
                requiredCompaction = requiredCompaction
            )
        }
    }

    // إنشاء بيانات مثال لاختبار المخروط الرملي
    object SandConeExampleDataGenerator {
        fun generate(): ExampleSandConeData {
            val sandDensity = Random.nextDouble(1.35, 1.45)
            val coneWeight = Random.nextDouble(1800.0, 1900.0)
            val holeVolume = Random.nextDouble(1500.0, 2000.0) // cm³
            val dryDensity = Random.nextDouble(1.85, 2.05) // t/m³
            val moisture = Random.nextDouble(8.0, 12.0)

            val wetDensity = dryDensity * (1 + moisture / 100.0)
            val wetSoilWeight = wetDensity * holeVolume // g
            val sandInHole = holeVolume * sandDensity // g
            val totalSandUsed = sandInHole + coneWeight

            val initialWeight = Random.nextDouble(7000.0, 8000.0)
            val finalWeight = initialWeight - totalSandUsed

            return ExampleSandConeData(
                calibrationData = SandConeCalibrationData(
                    sandDensity = String.format(Locale.US, "%.3f", sandDensity),
                    coneWeight = String.format(Locale.US, "%.1f", coneWeight)
                ),
                fieldTestData = SandConeFieldData(
                    initialWeight = String.format(Locale.US, "%.1f", initialWeight),
                    finalWeight = String.format(Locale.US, "%.1f", finalWeight),
                    wetSoilWeight = String.format(Locale.US, "%.1f", wetSoilWeight),
                    moistureContent = String.format(Locale.US, "%.1f", moisture),
                    requiredCompaction = "95.0"
                ),
                descriptionResId = 0 // 🟢 (تصحيح) R.string.example_sand_cone
            )
        }
    }

    // --- منطق جودة الركام (Aggregate Quality) ---
    object AggregateQualityCalculator {
        // حساب نتائج اختبار لوس أنجلوس للتآكل (ASTM C131 / C535)
        fun calculateLAAbrasion(data: LAAbrasionData): LAAbrasionResult? {
            val initial = data.initialWeight.toDoubleOrNull()
            val final = data.finalWeight.toDoubleOrNull()
            if (initial == null || final == null || initial <= 0 || final > initial) return null

            val loss = initial - final
            val percentLoss = (loss / initial) * 100.0
            return LAAbrasionResult(loss, percentLoss)
        }

        // حساب شكل الحبيبات (ASTM D4791)
        fun calculateParticleShape(data: ParticleShapeData): ParticleShapeResult? {
            val initial = data.initialWeight.toDoubleOrNull()
            val exceeding = data.weightExceedingRatio.toDoubleOrNull()
            if (initial == null || exceeding == null || initial <= 0 || exceeding < 0) return null

            val percent = (exceeding / initial) * 100.0
            return ParticleShapeResult(percent)
        }

        // حساب اختبار الأصالة (AASHTO T 104)
        fun calculateSoundness(data: SoundnessData): SoundnessTestResult? {
            val individualLosses = mutableListOf<Double>()
            var totalWeightedLoss = 0.0
            var totalInitialWeight = 0.0

            data.fractions.forEach {
                val initial = it.initialWeight.toDoubleOrNull()
                val final = it.finalWeight.toDoubleOrNull()

                if (initial != null && final != null && initial > 0) {
                    val loss = ((initial - final) / initial) * 100.0
                    individualLosses.add(loss)
                    // (من المفترض أن يتم تطبيق أوزان نسبية هنا، لكن للتبسيط سنستخدم المتوسط الموزون بالكتلة)
                    totalWeightedLoss += (initial - final)
                    totalInitialWeight += initial
                } else {
                    individualLosses.add(0.0) // إضافة صفر إذا كانت البيانات غير صالحة
                }
            }

            if (totalInitialWeight == 0.0) return null

            val finalWeightedLoss = totalWeightedLoss / totalInitialWeight
            return SoundnessTestResult(
                individualLosses = individualLosses,
                weightedAverageLoss = finalWeightedLoss * 100.0 // كنسبة مئوية
            )
        }

        // حساب الكتل الطينية (ASTM C 142)
        fun calculateClayLumps(data: ClayLumpsData): ClayLumpsResult? {
            val initial = data.initialWeight.toDoubleOrNull()
            val final = data.finalWeight.toDoubleOrNull()
            if (initial == null || final == null || initial <= 0 || final > initial) return null

            val loss = initial - final
            val percentLoss = (loss / initial) * 100.0
            return ClayLumpsResult(loss, percentLoss)
        }

        // حساب المكافئ الرملي (ASTM D 2419)
        fun calculateSandEquivalent(data: SandEquivalentData): SandEquivalentResult? {
            if (data.readings.isEmpty()) return null

            val results = data.readings.mapNotNull {
                val clay = it.clayReading.toDoubleOrNull()
                val sand = it.sandReading.toDoubleOrNull()
                if (clay != null && sand != null && sand > 0) {
                    (sand / clay) * 100.0
                } else {
                    null
                }
            }
            if (results.isEmpty()) return null

            val average = results.average()
            return SandEquivalentResult(
                individualResults = results,
                averageResult = average
            )
        }
    }

    // --- مولدات بيانات أمثلة لاختبارات جودة الركام ---
    object LAAbrasionExampleDataGenerator {
        fun generate(): ExampleLAAbrasionData {
            val initial = 5000.0
            val loss = Random.nextDouble(1000.0, 2000.0) // (20-40% loss)
            val final = initial - loss
            return ExampleLAAbrasionData(
                LAAbrasionData(
                    grading = "A",
                    initialWeight = String.format(Locale.US, "%.1f", initial),
                    finalWeight = String.format(Locale.US, "%.1f", final),
                    specLimit = "40.0"
                ),
                0 // 🟢 (تصحيح) R.string.example_la_abrasion
            )
        }
    }

    object ParticleShapeExampleDataGenerator {
        fun generate(): ExampleParticleShapeData {
            val initial = 2500.0
            val exceeding = Random.nextDouble(100.0, 300.0) // (4-12%)
            return ExampleParticleShapeData(
                ParticleShapeData(
                    initialWeight = String.format(Locale.US, "%.1f", initial),
                    ratio = "3:1",
                    particleType = ParticleShapeType.FLAT_AND_ELONGATED,
                    weightExceedingRatio = String.format(Locale.US, "%.1f", exceeding),
                    specLimit = "15.0"
                ),
                0 // 🟢 (تصحيح) R.string.example_particle_shape
            )
        }
    }

    object SoundnessExampleDataGenerator {
        fun generate(): SoundnessExampleData {
            val fractions = SoundnessData.standardFractions().map {
                val initial = Random.nextDouble(500.0, 1000.0)
                val loss = initial * Random.nextDouble(0.05, 0.12) // 5-12% loss
                it.copy(
                    initialWeight = String.format(Locale.US, "%.1f", initial),
                    finalWeight = String.format(Locale.US, "%.1f", initial - loss)
                )
            }
            return SoundnessExampleData(
                SoundnessData(
                    solutionType = SoundnessSolutionType.SODIUM_SULFATE,
                    fractions = fractions,
                    specLimit = "12.0"
                ),
                0 // 🟢 (تصحيح) R.string.example_soundness
            )
        }
    }

    object ClayLumpsExampleDataGenerator {
        fun generate(): ClayLumpsExampleData {
            val initial = 1500.0
            val loss = Random.nextDouble(15.0, 45.0) // (1-3% loss)
            val final = initial - loss
            return ClayLumpsExampleData(
                ClayLumpsData(
                    initialWeight = String.format(Locale.US, "%.1f", initial),
                    finalWeight = String.format(Locale.US, "%.1f", final),
                    specLimit = "3.0"
                ),
                0 // 🟢 (تصحيح) R.string.example_clay_lumps
            )
        }
    }

    object SandEquivalentExampleDataGenerator {
        fun generate(): SandEquivalentExampleData {
            val sand = Random.nextDouble(3.5, 4.5)
            val clay = sand / Random.nextDouble(0.75, 0.90) // (SE 75-90%)
            val reading1 = SandEquivalentReading(
                id = 1,
                clayReading = String.format(Locale.US, "%.1f", clay + Random.nextDouble(-0.1, 0.1)),
                sandReading = String.format(Locale.US, "%.1f", sand + Random.nextDouble(-0.1, 0.1))
            )
            val reading2 = SandEquivalentReading(
                id = 2,
                clayReading = String.format(Locale.US, "%.1f", clay + Random.nextDouble(-0.1, 0.1)),
                sandReading = String.format(Locale.US, "%.1f", sand + Random.nextDouble(-0.1, 0.1))
            )
            return SandEquivalentExampleData(
                SandEquivalentData(
                    readings = listOf(reading1, reading2),
                    specLimit = "75.0"
                ),
                0 // 🟢 (تصحيح) R.string.example_sand_equivalent
            )
        }
    }


    // --- (إضافة) منطق حساب معامل المرونة ---
    object ResilientModulusCalculator {

        // معادلة AASHTO T307
        // Mr = (k1 * Theta^k2)
        // نحتاج إلى تحويلها إلى log-log: log(Mr) = log(k1) + k2 * log(Theta)
        // هذا انحدار خطي: Y = b + mX
        // Y = log(Mr), X = log(Theta), b = log(k1), m = k2
        fun calculate(
            sequences: List<ModulusTestPoint>,
            sampleHeightMm: Double, // 🟢 (تعديل)
            sampleDiameterMm: Double // 🟢 (تعديل)
        ): ResilientModulusResult? {
            if (sampleHeightMm <= 0 || sampleDiameterMm <= 0) return null // 🟢 (تعديل)
            val area = (PI * sampleDiameterMm.pow(2)) / 4.0 // mm² // 🟢 (تعديل)

            val points = mutableListOf<CalculatedMrPoint>()

            // حساب Mr و Theta لكل نقطة
            sequences.forEach {
                val deformation_mm = it.resilientDeformation_mm.toDoubleOrNull()
                if (deformation_mm != null && deformation_mm > 0) {
                    // 🟢 (تصحيح) تحويل الإجهاد الدوري (kPa) إلى قوة (N) ثم إلى إجهاد (MPa)
                    // P_N = (Stress_kPa * 1000 * Area_m2) = (Stress_kPa * Area_mm2 / 1000)
                    val deviatorLoad_N = (it.cyclicStress * 1000.0) * (area / 1_000_000.0) // 🟢 هذا ليس صحيحاً
                    // الإجهاد (MPa = N/mm²) = (القوة N) / (المساحة mm²)
                    // الإجهاد (kPa) = الإجهاد (Pa) / 1000 = (القوة N / المساحة m²) / 1000
                    // (Stress_kPa * 1000) = N / (Area_mm² / 1_000_000)
                    // (Stress_kPa / 1000) = N / Area_mm² = MPa
                    val deviatorStress_MPa = it.cyclicStress / 1000.0 // 🟢 (تصحيح) kPa -> MPa

                    val resilientStrain = deformation_mm / sampleHeightMm // (mm/mm) // 🟢 (تعديل)

                    if (resilientStrain == 0.0) return@forEach // تجنب القسمة على صفر

                    val mr = deviatorStress_MPa / resilientStrain // (MPa)

                    // Theta (kPa) = 3 * confining + deviator (kPa)
                    val theta = 3 * it.confiningStress + it.cyclicStress // (kPa)

                    if (mr > 0 && theta > 0) {
                        points.add(CalculatedMrPoint(theta, mr))
                    }
                }
            }

            if (points.size < 2) return null // نحتاج نقطتين على الأقل للانحدار

            // تحويل إلى log-log
            val logPoints = points.map {
                FloatPair(log10(it.bulkStress_kPa.toFloat()), log10(it.mr_MPa.toFloat()))
            }

            // إجراء الانحدار الخطي
            val regression = simpleLinearRegression(logPoints)

            val k2 = regression.slope // m = k2
            val k1 = 10.0.pow(regression.intercept.toDouble()) // b = log(k1) => k1 = 10^b

            // حساب R^2
            val yMean = logPoints.map { it.dd }.average().toFloat()
            var ssr = 0.0 // Sum of squares of residuals
            var sst = 0.0 // Total sum of squares
            logPoints.forEach {
                val yPred = regression.slope * it.mc + regression.intercept
                ssr += (it.dd - yPred).pow(2)
                sst += (it.dd - yMean).pow(2)
            }
            val rSquared = if (sst <= 0.0) 1.0 else (1.0 - (ssr / sst))

            return ResilientModulusResult(
                calculatedPoints = points,
                k1 = k1,
                k2 = k2.toDouble(),
                rSquared = rSquared
            )
        }
    }

    // --- (إضافة) مولد بيانات مثال لمعامل المرونة ---
    object ResilientModulusExampleDataGenerator {

        // 🟢 التصحيح: إضافة الدالة المساعدة المفقودة
        fun getStandardSequences(type: ModulusTestType): List<ModulusTestPoint> {
            return if (type == ModulusTestType.SUBGRADE) {
                // AASHTO T307 - تسلسل التربة الناعمة
                listOf(
                    ModulusTestPoint(1, 41.4, 20.7),
                    ModulusTestPoint(2, 41.4, 41.4),
                    ModulusTestPoint(3, 41.4, 62.1),
                    ModulusTestPoint(4, 27.6, 20.7),
                    ModulusTestPoint(5, 27.6, 41.4),
                    ModulusTestPoint(6, 27.6, 62.1),
                    ModulusTestPoint(7, 13.8, 20.7),
                    ModulusTestPoint(8, 13.8, 41.4),
                    ModulusTestPoint(9, 13.8, 62.1)
                )
            } else {
                // AASHTO T307 - تسلسل مواد الأساس
                listOf(
                    ModulusTestPoint(1, 103.4, 31.0),
                    ModulusTestPoint(2, 103.4, 62.1),
                    ModulusTestPoint(3, 103.4, 93.1),
                    ModulusTestPoint(4, 69.0, 31.0),
                    ModulusTestPoint(5, 69.0, 62.1),
                    ModulusTestPoint(6, 69.0, 93.1),
                    ModulusTestPoint(7, 34.5, 31.0),
                    ModulusTestPoint(8, 34.5, 62.1),
                    ModulusTestPoint(9, 34.5, 93.1)
                )
            }
        }

        fun generate(type: ModulusTestType): List<ModulusTestPoint> {
            val sequences = getStandardSequences(type)
            // K1 و K2 افتراضية لتربة جيدة
            val k1 = Random.nextDouble(20.0, 40.0) // (MPa)
            val k2 = Random.nextDouble(0.5, 0.7)
            val height_mm = 140.0

            return sequences.map {
                val theta = 3 * it.confiningStress + it.cyclicStress
                val mr_mpa = k1 * theta.pow(k2)
                val strain = it.cyclicStress / mr_mpa // (kPa / MPa -> خطأ، يجب توحيد الوحدات)

                val deviatorStress_mpa = it.cyclicStress / 1000.0 // kPa -> MPa
                val resilientStrain = deviatorStress_mpa / mr_mpa // (MPa / MPa)
                val deformation_mm = resilientStrain * height_mm

                // إضافة تشويش
                val noisyDeformation = deformation_mm * (1.0 + Random.nextDouble(-0.03, 0.03))

                it.copy(
                    resilientDeformation_mm = String.format(Locale.US, "%.4f", noisyDeformation)
                )
            }
        }
    }

    // --- (إضافة جديدة) منطق حساب تصحيح الحجم الزائد (ASTM D4718) ---
    object OversizeCorrectionCalculator {
        // γd,T = 1 / [ (Pc / (Gs,c * γw)) + (Pf / γd,f) ]
        // wT = (Pf * wf) + (Pc * wc)
        fun calculate(data: OversizeCorrectionData): OversizeCorrectionResult? {
            val pf = data.percentFine.toDoubleOrNull()?.div(100.0)
            val df = data.fineDryDensity.toDoubleOrNull()
            val wf = data.fineWaterContent.toDoubleOrNull()?.div(100.0)
            val gs_c = data.coarseSpecGravity.toDoubleOrNull()
            val wc = data.coarseWaterContent.toDoubleOrNull()?.div(100.0)
            val yw = data.unitWeightWater.toDoubleOrNull() // (g/cm³ or t/m³)

            if (pf == null || df == null || wf == null || gs_c == null || wc == null || yw == null) return null
            if (pf < 0 || pf > 1.0 || df <= 0 || gs_c <= 0 || yw <= 0) return null

            val pc = 1.0 - pf // النسبة المئوية للحصى (عشري)

            // 1. الكثافة الجافة المصححة
            val part1 = pc / (gs_c * yw)
            val part2 = pf / df
            if ((part1 + part2) == 0.0) return null
            val correctedDryDensity = 1.0 / (part1 + part2)

            // 2. المحتوى المائي المصحح
            val correctedWaterContent = (pf * wf + pc * wc) * 100.0 // (كنسبة مئوية)

            return OversizeCorrectionResult(
                percentFine = pf * 100.0,
                percentCoarse = pc * 100.0,
                correctedDryDensity = correctedDryDensity,
                correctedWaterContent = correctedWaterContent
            )
        }
    }
// --- (نهاية الإضافة) ---

// --- (إضافة جديدة) حساب القص المباشر (Direct Shear) ---

    // (دالة مدمجة في object SoilLogic الرئيسي)
    fun calculateDirectShear(data: DirectShearData): DirectShearResult? {
        val points = data.specimens.mapNotNull {
            val normal = it.normalStress.toFloatOrNull()
            val peak = it.peakShearStress.toFloatOrNull()
            if (normal == null || peak == null) null else FloatPair(normal, peak)
        }

        if (points.size < 2) return null // نحتاج نقطتين على الأقل

        // الانحدار الخطي لنقاط الذروة
        val regression = simpleLinearRegression(points)
        val cohesion = regression.intercept // (c = b)
        val frictionAngle = atan(regression.slope).toDegrees() // (phi = atan(m))
        val linePoints = generateRegressionLine(points, regression)

        // (اختياري) حساب الانحدار لنقاط البقايا (Residual)
        val residualPoints = data.specimens.mapNotNull {
            val normal = it.normalStress.toFloatOrNull()
            val residual = it.residualShearStress.toFloatOrNull()
            if (normal == null || residual == null) null else FloatPair(normal, residual)
        }

        var resResult: DirectShearResult? = null
        if (residualPoints.size >= 2) {
            val resRegression = simpleLinearRegression(residualPoints)
            val resCohesion = resRegression.intercept
            val resFrictionAngle = atan(resRegression.slope).toDegrees()
            val resLinePoints = generateRegressionLine(residualPoints, resRegression)

            return DirectShearResult(
                peakFrictionAngle = frictionAngle,
                peakCohesion = cohesion,
                residualFrictionAngle = resFrictionAngle,
                residualCohesion = resCohesion,
                peakRegressionPoints = linePoints,
                residualRegressionPoints = resLinePoints
            )
        }

        return DirectShearResult(
            peakFrictionAngle = frictionAngle,
            peakCohesion = cohesion,
            peakRegressionPoints = linePoints
        )
    }

    // (دالة مدمجة في object SoilLogic الرئيسي)
    fun calculateUnconfinedTest(data: UnconfinedTestData): UnconfinedTestResult? {
        val d_mm = data.sampleDiameter.toDoubleOrNull()
        val h_mm = data.sampleHeight.toDoubleOrNull()
        val p_N = data.peakLoad.toDoubleOrNull()
        val strain_percent = data.strainAtFailure.toDoubleOrNull()

        if (d_mm == null || h_mm == null || p_N == null || strain_percent == null) return null

        val d_m = d_mm / 1000.0
        val h_m = h_mm / 1000.0
        val strain_decimal = strain_percent / 100.0

        val area_m2 = PI * (d_m / 2.0).pow(2)
        val correctedArea_m2 = area_m2 / (1.0 - strain_decimal)

        // Qu (kPa) = P (N) / A (m²) / 1000 (لـ N/m² -> kN/m² = kPa)
        val qu_kPa = (p_N / correctedArea_m2) / 1000.0
        val su_kPa = qu_kPa / 2.0 // Su = Qu / 2

        return UnconfinedTestResult(
            sampleArea = area_m2,
            strainAtFailure = strain_decimal,
            correctedArea = correctedArea_m2,
            unconfinedCompressiveStrength = qu_kPa,
            shearStrength = su_kPa
        )
    }

    // (دالة مدمجة في object SoilLogic الرئيسي)
    fun calculateTriaxialTest(data: TriaxialTestData): TriaxialTestResult? {
        // تحويل بيانات UU إلى نقاط (p, q) لرسم دائرة مور
        // p = (sigma1 + sigma3) / 2
        // q = (sigma1 - sigma3) / 2
        val pqPoints = data.specimens.mapNotNull {
            val s3 = it.confiningStress.toFloatOrNull() // (kPa)
            val ds = it.deviatorStress.toFloatOrNull() // (kPa)
            if (s3 == null || ds == null) null else {
                val s1 = s3 + ds
                val p = (s1 + s3) / 2.0f
                val q = (s1 - s3) / 2.0f // (نصف قطر الدائرة)
                FloatPair(p, q)
            }
        }

        if (pqPoints.size < 2) return null

        // انحدار خطي لنقاط (p, q)
        val regression = simpleLinearRegression(pqPoints)
        val m = regression.slope
        val b = regression.intercept

        // حساب c و phi من (m) و (b)
        // m = sin(phi)
        // b = c * cos(phi)
        val frictionAngleRad = asin(m)
        val frictionAngleDeg = frictionAngleRad.toDegrees()
        val cohesion = b / cos(frictionAngleRad)

        val linePoints = generateRegressionLine(pqPoints, regression)

        return TriaxialTestResult(
            cohesion = cohesion,
            frictionAngle = frictionAngleDeg,
            regressionPoints = linePoints
        )
    }

    // (دالة مدمجة في object SoilLogic الرئيسي)
    fun calculateConsolidation(data: ConsolidationData): ConsolidationResult? {
        val h = data.sampleHeight.toDoubleOrNull()
        val d = data.sampleDiameter.toDoubleOrNull()
        val gs = data.specificGravity.toDoubleOrNull()
        val w_initial = data.initialMoisture.toDoubleOrNull()?.div(100.0)

        if (h == null || d == null || gs == null || w_initial == null) return null

        val area = PI * (d / 2.0).pow(2)
        val h_cm = h / 10.0
        val area_cm2 = area / 100.0
        val vol = h_cm * area_cm2

        // H_solids = (W_dry / (Gs * yw))
        // بما أنه لا يوجد وزن، سنستخدم: e0 = (V_total - V_solids) / V_solids
        // V_voids = V_total * n
        // e = w * Gs (بافتراض التشبع S=1، وهو افتراض شائع لبداية الاختبار)
        val e0 = w_initial * gs
        val h0 = h // (mm)

        val logP_e_Points = mutableListOf<FloatPair>()

        data.readings.forEach {
            val p = it.pressure.toDoubleOrNull()
            val dH_mm = it.finalDialReading.toDoubleOrNull()

            if (p != null && dH_mm != null && p > 0) {
                // delta_e = (dH / H0) * (1 + e0)
                val delta_e = (dH_mm / h0) * (1 + e0)
                val e_current = e0 - delta_e
                logP_e_Points.add(FloatPair(log10(p.toFloat()), e_current.toFloat()))
            }
        }

        if (logP_e_Points.size < 4) return null // نحتاج نقاط كافية

        // حساب Cc و Cr و Pc
        // (هذا يتطلب خوارزمية Casagrande، والتي هي معقدة للتبسيط هنا)
        // تبسيط: افتراض أن Cr هو ميل أول نقطتين، و Cc هو ميل آخر نقطتين
        val regression_cr = simpleLinearRegression(logP_e_Points.take(2))
        val cr = -regression_cr.slope // (سالب لأن الميل سالب)

        val regression_cc = simpleLinearRegression(logP_e_Points.takeLast(2))
        val cc = -regression_cc.slope

        // تقدير Pc (نقطة تقاطع الخطين)
        val m_cr = regression_cr.slope
        val b_cr = regression_cr.intercept
        val m_cc = regression_cc.slope
        val b_cc = regression_cc.intercept

        val denominator = m_cr - m_cc
        if (abs(denominator) < 1e-6) return null // الخطوط متوازية

        // log(P) = (b_cc - b_cr) / (m_cr - m_cc)
        val logPc = (b_cc - b_cr) / denominator
        val pc = 10.0.pow(logPc.toDouble())

        return ConsolidationResult(
            initialVoidRatio = e0,
            compressionIndex = cc.toDouble(),
            recompressionIndex = cr.toDouble(),
            preconsolidationPressure = pc,
            logPressureVoidRatioPoints = logP_e_Points
        )
    }

// --- (إضافة جديدة) دوال مساعدة للانحدار الخطي ---

    /**
     * حساب الانحدار الخطي البسيط (y = mx + b)
     * (mc = x, dd = y)
     */
    private fun simpleLinearRegression(points: List<FloatPair>): LinearRegressionResult {
        val n = points.size
        if (n < 2) return LinearRegressionResult(0f, 0f)

        val sumX = points.sumOf { it.mc.toDouble() }
        val sumY = points.sumOf { it.dd.toDouble() }
        val sumXY = points.sumOf { (it.mc * it.dd).toDouble() }
        val sumX2 = points.sumOf { (it.mc * it.mc).toDouble() }

        val denominator = (n * sumX2 - sumX * sumX)
        if (abs(denominator) < 1e-9) return LinearRegressionResult(
            0f,
            (sumY / n).toFloat()
        ) // خط رأسي أو نقطة واحدة

        val slope = (n * sumXY - sumX * sumY) / denominator
        val intercept = (sumY - slope * sumX) / n

        return LinearRegressionResult(slope.toFloat(), intercept.toFloat())
    }

    private data class LinearRegressionResult(val slope: Float, val intercept: Float)

    /**
     * إنشاء نقاط لرسم خط الانحدار
     */
    private fun generateRegressionLine(
        points: List<FloatPair>,
        regression: LinearRegressionResult
    ): List<FloatPair> {
        if (points.isEmpty()) return emptyList()
        val minX = points.minOf { it.mc }
        val maxX = points.maxOf { it.mc }
        val startY = regression.slope * minX + regression.intercept
        val endY = regression.slope * maxX + regression.intercept
        return listOf(FloatPair(minX, startY), FloatPair(maxX, endY))
    }

    private fun Float.toDegrees(): Float = (this * 180f / PI).toFloat()
    private fun Float.toRadians(): Float = (this * PI / 180f).toFloat()

    // ==================================================================
    // --- 🟢 إضافات جديدة من المراحل السابقة ---
    // ==================================================================

    /**
     * 🟢 (جديد) منطق اختبار الهيدروميتر
     */
    object HydrometerCalculator {

        // دالة الحساب الرئيسية
        fun calculate(data: HydrometerData): HydrometerResult? {
            val gs = data.specificGravity.toDoubleOrNull() ?: 2.65
            val ws = data.soilWeight.toDoubleOrNull()
            val cm = data.meniscusCorrection.toDoubleOrNull() ?: 0.0
            val cz = data.zeroCorrection.toDoubleOrNull() ?: 0.0
            val cd = data.dispersingAgentCorrection.toDoubleOrNull() ?: 0.0
            val calibTemp = data.testTemperature.toDoubleOrNull() ?: 20.0

            if (ws == null || ws == 0.0) return null

            val resultsList = mutableListOf<HydrometerResultPoint>()

            // (a) - معامل التصحيح لـ Gs
            val a = getGsCorrectionFactor(gs)

            for (reading in data.hydrometerReadings) {
                val t = reading.elapsedTime.toDoubleOrNull()
                val R = reading.hydrometerReading.toDoubleOrNull()
                val T = reading.temperature.toDoubleOrNull()

                if (t == null || R == null || T == null) continue

                // 1. تصحيح درجة الحرارة (Ct)
                val ct = getTemperatureCorrection(T, calibTemp)

                // 2. القراءة المصححة (Rc)
                // Rc = R_actual + Cm - Cz + Ct - Cd
                val rc = R + cm - cz + ct - cd

                // 3. النسبة المئوية المارة (Percent Finer)
                // P = (Rc * a / Ws) * 100
                val percentFiner = (rc * a / ws) * 100

                // 4. العمق الفعال (L) - يعتمد على نوع الهيدروميتر
                val L = getEffectiveDepth(R, data.hydrometerType) // بالـ cm

                // 5. لزوجة الماء (Viscosity - η)
                val viscosity = getWaterViscosity(T) // (Pa·s)

                // 6. ثابت K (لحساب D)
                val K = getKFactor(gs, T)

                // 7. قطر الحبيبة (D)
                // D = K * sqrt(L / t)
                val particleDiameter = K * sqrt(L / t) // D in mm, L in cm, t in min

                resultsList.add(
                    HydrometerResultPoint(
                        reading = reading,
                        correctedReading = rc,
                        effectiveDepth = L,
                        particleDiameter = particleDiameter,
                        percentFiner = percentFiner,
                        viscosity = viscosity,
                        K = K
                    )
                )
            }
            if (resultsList.isEmpty()) return null
            return HydrometerResult(hydrometerResultPoints = resultsList)
        }


        // معامل تصحيح الوزن النوعي (a)
        fun getGsCorrectionFactor(gs: Double): Double {
            // a = (Gs_assumed * (Gs - Gs_water)) / (Gs * (Gs_assumed - Gs_water))
            // Assuming Gs_assumed = 2.65, Gs_water = 1
            return (2.65 * (gs - 1.0)) / (gs * (2.65 - 1.0))
        }

        // تصحيح درجة الحرارة (Ct)
        fun getTemperatureCorrection(testTemp: Double, calibTemp: Double): Double {
            // (Linear interpolation based on standard ASTM D422 table)
            // (T, Ct): (16, -1.1), (20, 0), (24, 1.3), (28, 2.7)
            val ct_test = when {
                testTemp < 20 -> -1.1 + (testTemp - 16) * (1.1 / 4.0)
                testTemp > 20 -> (testTemp - 20) * (1.3 / 4.0)
                else -> 0.0
            }
            // (تصحيح إضافي إذا كانت درجة حرارة المعايرة مختلفة عن 20)
            val ct_calib = when {
                calibTemp < 20 -> -1.1 + (calibTemp - 16) * (1.1 / 4.0)
                calibTemp > 20 -> (calibTemp - 20) * (1.3 / 4.0)
                else -> 0.0
            }
            return ct_test - ct_calib
        }

        // العمق الفعال (L) لـ 152H
        fun getEffectiveDepth(reading: Double, type: HydrometerType): Double {
            // (Based on ASTM D7928, Table 4 for 152H)
            // L = 16.294 - (0.164 * R_actual) [R is the uncorrected reading]
            return if (type == HydrometerType.H152) {
                16.294 - (0.164 * reading) // L in cm
            } else {
                // (Formula for 151H - an approximation)
                16.0 * (1.0 - (reading / 1000.0) * 0.5)
            }
        }

        // لزوجة الماء (η) بالـ Pa·s
        fun getWaterViscosity(temp: Double): Double {
            // (Approximate formula)
            // (Using a simplified polynomial fit for viscosity in cP (mPa·s))
            // 1.792 (at 0C), 1.002 (at 20C), 0.653 (at 40C)
            // 1 mPa·s = 0.001 Pa·s
            val viscosity_mPas = 1.002 * (20.0/temp).pow(1.1) // Simple approximation
            return viscosity_mPas / 1000.0 // Convert mPa·s to Pa·s
        }

        // وزن وحدة الماء (γw) بالـ g/cm³
        fun getWaterUnitWeight(temp: Double): Double {
            // (Approximate formula)
            return 1.0 - (7.0e-6 * (temp - 4.0).pow(2))
        }

        // ثابت K (ASTM D7928, Equation 13)
        fun getKFactor(gs: Double, temp: Double): Double {
            val viscosity_Pas = getWaterViscosity(temp) // Pa·s
            val unitWeightWater = getWaterUnitWeight(temp) // g/cm³

            // Need viscosity in g·s/cm² (Poise)
            // 1 Pa·s = 10 Poise (g/(cm·s))
            val viscosityPoise = viscosity_Pas * 10.0

            val denominator = 980.7 * (gs - unitWeightWater) // 980.7 cm/s² (g_accel)
            if (denominator.absoluteValue < 1e-9) return 0.0

            // K (for D in mm, L in cm, t in min)
            // D_mm = K * sqrt(L / t_min)
            // K = [ (1800 * η_poise) / (g * (Gs - γw)) ] ^ 0.5 * (10 / sqrt(60))

            val K_cm_s = sqrt((1800.0 * viscosityPoise) / denominator)
            val K_mm_min = (K_cm_s / sqrt(60.0)) * 10.0

            return K_mm_min
        }
    }


    /**
     * 🟢 (جديد) منطق اختبار النفاذية
     */
    object PermeabilityCalculator {
        fun calculateConstantHead(q: Double, l: Double, a: Double, h: Double, t: Double): Double? {
            // K = (Q * L) / (A * h * t)
            if (a > 0 && h > 0 && t > 0) {
                return (q * l) / (a * h * t)
            }
            return null
        }

        fun calculateFallingHead(a_pipe: Double, l: Double, a: Double, t: Double, h1: Double, h2: Double): Double? {
            // K = 2.303 * (a * L) / (A * t) * log10(h1 / h2)
            if (a > 0 && t > 0 && h2 > 0 && h1 > h2) {
                return 2.303 * (a_pipe * l) / (a * t) * log10(h1 / h2)
            }
            return null
        }
    }

    /**
     * 🟢 (جديد) منطق اختبار DCP
     */
    object DcpCalculator {
        fun calculateDcpAndCbr(readings: List<DcpReadingPoint>): List<DcpLayerResult> {
            val validReadings = readings
                .mapNotNull {
                    val blows = it.cumulativeBlows.toDoubleOrNull()
                    val penetration = it.cumulativePenetration.toDoubleOrNull()
                    if (blows != null && penetration != null) {
                        Pair(blows, penetration)
                    } else {
                        null
                    }
                }
                .sortedBy { it.second } // تأكد من الترتيب حسب العمق

            if (validReadings.size < 2) return emptyList()

            val resultsList = mutableListOf<DcpLayerResult>()

            for (i in 1 until validReadings.size) {
                val (prevBlows, prevPen) = validReadings[i - 1]
                val (currBlows, currPen) = validReadings[i]

                val blowsInLayer = currBlows - prevBlows
                val penetrationInLayer = currPen - prevPen

                if (blowsInLayer >= 0 && penetrationInLayer > 0) { // Allow 0 blows if penetration happened
                    // 1. حساب مؤشر DCP
                    val dcpIndex = if (blowsInLayer > 0) {
                        penetrationInLayer / blowsInLayer // (mm/blow)
                    } else {
                        Double.POSITIVE_INFINITY // Penetration with 0 blows (very soft)
                    }

                    // 2. تقدير CBR (معادلة شائعة لجميع أنواع التربة)
                    // CBR = 292 / (DCP_Index_mm_blow ^ 1.12)
                    val estimatedCbr = if (dcpIndex.isInfinite()) {
                        0.1 // Assign a very small CBR
                    } else {
                        292.0 / (dcpIndex.pow(1.12))
                    }

                    resultsList.add(
                        DcpLayerResult(
                            startDepth = prevPen,
                            endDepth = currPen,
                            dcpIndex = if(dcpIndex.isInfinite()) 999.0 else dcpIndex, // Cap for display
                            estimatedCbr = estimatedCbr
                        )
                    )
                }
            }
            return resultsList
        }
    }

    /**
     * 🟢 (جديد) منطق اختبار مقاومة المواد (UCS/ITS)
     */
    object MaterialStrengthCalculator {
        fun calculate(data: MaterialStrengthData, testType: StrengthTestType): MaterialStrengthResult? {
            val d = data.sampleDiameter.toDoubleOrNull()
            val h = data.sampleHeight.toDoubleOrNull()
            val p_kN = data.peakLoad.toDoubleOrNull()

            if (d == null || h == null || p_kN == null || d <= 0 || h <= 0 || p_kN <= 0) {
                return null
            }

            val p_N = p_kN * 1000.0
            var resultStress: Double
            var resultUnit: String

            if (testType == StrengthTestType.UCS) {
                val deformation = data.deformationAtPeak.toDoubleOrNull() ?: 0.0
                val initialArea = PI * (d / 2.0).pow(2.0) // (mm²)
                val strain = if (h > 0) deformation / h else 0.0

                // (ASTM D2166)
                val correctedArea = if (strain < 1.0) initialArea / (1.0 - strain) else initialArea

                resultStress = p_N / correctedArea // (N/mm² = MPa)
                resultUnit = "MPa"
            } else {
                // ITS (ASTM D6931)
                // ITS = (2 * P) / (pi * D * H)
                val its_MPa = (2.0 * p_N) / (PI * d * h) // (N/mm² = MPa)
                resultStress = its_MPa * 1000.0 // (convert to kPa as per spec)
                resultUnit = "kPa"
            }

            return MaterialStrengthResult(
                calculatedStress = resultStress,
                resultUnit = resultUnit
            )
        }
    }

    /**
     * 🟢 (جديد) منطق الوزن النوعي للركام
     */
    object AggregateSgCalculator {
        fun calculate(data: AggregateSgData, testType: AggregateSgTestType): AggregateSgResult? {
            var bulkDry: Double? = null
            var bulkSsd: Double? = null
            var apparent: Double? = null
            var absorp: Double? = null

            if (testType == AggregateSgTestType.COARSE) {
                val a = data.coarseDryMass.toDoubleOrNull()
                val b = data.coarseSsdMass.toDoubleOrNull()
                val c = data.coarseSubmergedMass.toDoubleOrNull()

                if (a != null && b != null && c != null && (b - c).absoluteValue > 1e-6 && (a - c).absoluteValue > 1e-6 && a.absoluteValue > 1e-6) {
                    bulkDry = a / (b - c)
                    bulkSsd = b / (b - c)
                    apparent = a / (a - c)
                    absorp = ((b - a) / a) * 100.0
                }
            } else {
                val a = data.fineDryMass.toDoubleOrNull()
                val b = data.pycnometerWaterMass.toDoubleOrNull()
                val c = data.pycnometerSampleWaterMass.toDoubleOrNull()
                val s = data.fineSsdMass.toDoubleOrNull()

                if (a != null && b != null && c != null && s != null && (b + s - c).absoluteValue > 1e-6 && (b + a - c).absoluteValue > 1e-6 && a.absoluteValue > 1e-6) {
                    bulkDry = a / (b + s - c)
                    bulkSsd = s / (b + s - c)
                    apparent = a / (b + a - c)
                    absorp = ((s - a) / a) * 100.0
                }
            }

            if (bulkDry == null || bulkSsd == null || apparent == null || absorp == null) {
                return null
            }

            return AggregateSgResult(
                bulkDryGs = bulkDry,
                bulkSsdGs = bulkSsd,
                apparentGs = apparent,
                absorption = absorp
            )
        }
    }

    /**
     * 🟢 (جديد) منطق الوزن الحجمي للركام
     */
    object UnitWeightCalculator {
        fun calculate(data: UnitWeightData): UnitWeightResult? {
            val m = data.measureMass.toDoubleOrNull()
            val s = data.measurePlusAggMass.toDoubleOrNull()
            val v = data.measureVolume.toDoubleOrNull()
            val gs = data.bulkDrySpecificGravity.toDoubleOrNull()

            if (m == null || s == null || v == null || v <= 0 || s <= m) {
                return null
            }

            val aggMass = s - m
            val unitWeightResult = aggMass / v // (kg/m³)

            var voidsResult: Double? = null
            if (gs != null && gs > 0) {
                val waterDensity = 998.0 // (kg/m³ at 20°C)
                // Voids, % = [1 - (UnitWeight / (Gs * WaterDensity))] * 100
                voidsResult = (1.0 - (unitWeightResult / (gs * waterDensity))) * 100.0
            }

            return UnitWeightResult(
                unitWeight = unitWeightResult,
                voidsPercent = voidsResult
            )
        }
    }
    // ==================================================================
    // --- 🟢 نهاية الإضافات الجديدة ---
    // ==================================================================
}