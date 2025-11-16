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

// --- منطق حدود أتربرج ---
// فئة للتحقق من صحة بيانات إدخال عينات أتربرج

object SoilLogic {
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
                        "LOW_BLOWS",
                        "عدد الضربات منخفض جدًا.",
                        SeverityLevel.MEDIUM
                    )
                )
                if (blows > 40) warnings.add(
                    ValidationWarning(
                        "HIGH_BLOWS",
                        "عدد الضربات مرتفع جدًا.",
                        SeverityLevel.MEDIUM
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
            else if (waterContent > 120) warnings.add(
                ValidationWarning(
                    "HIGH_WC",
                    "المحتوى المائي مرتفع بشكل غير عادي.",
                    SeverityLevel.HIGH
                )
            )
            // إرجاع نتيجة التحقق (صالح أم لا، مع قائمة الأخطاء والتحذيرات)
            return ValidationResult(errors.isEmpty(), warnings, errors)
        }

        // التحقق من صحة عينة حد اللدونة
        fun validatePlasticLimitSample(sample: PlasticLimitSample): ValidationResult {
            val errors = mutableListOf<ValidationError>()
            val warnings = mutableListOf<ValidationWarning>()
            val waterContent = sample.waterContent.toFloatOrNull()
            // التحقق من المحتوى المائي
            if (waterContent == null || waterContent <= 0) errors.add(
                ValidationError(
                    "INVALID_WC",
                    "يجب أن يكون المحتوى المائي رقمًا موجبًا.",
                    "waterContent"
                )
            )
            else if (waterContent > 60) warnings.add(
                ValidationWarning(
                    "HIGH_PL_WC",
                    "يبدو المحتوى المائي لحد اللدونة مرتفعًا.",
                    SeverityLevel.LOW
                )
            )
            return ValidationResult(errors.isEmpty(), warnings, errors)
        }
    }

    // فئة لتصنيف التربة بشكل متقدم بناءً على نتائج أتربرج ومنحنى الانسياب
    class AdvancedSoilClassifier {
        // الدالة الرئيسية للتصنيف المتقدم
        fun classifySoilAdvanced(
            liquidLimit: Float?,
            plasticityIndex: Float?,
            points: List<Pair<Float, Float>>,
            correlationCoefficient: Float?
        ): AdvancedClassificationResult {
            val ll = liquidLimit ?: 0f // حد السيولة (افتراضي 0 إذا كان فارغًا)
            val pi = plasticityIndex ?: 0f // مؤشر اللدونة (افتراضي 0 إذا كان فارغًا)
            // حساب قيمة مؤشر اللدونة على خط A (A-Line)
            // A-Line PI = 0.73 * (LL - 20)
            val aLinePI = 0.73f * (ll - 20)
            // حساب درجة الثقة في التصنيف بناءً على عدد النقاط وجودة الانحدار الخطي
            var confidence = 0.8f // درجة الثقة الأساسية
            if (points.size >= 3) confidence += 0.1f // زيادة الثقة لـ 3 نقاط أو أكثر
            if (correlationCoefficient != null && abs(correlationCoefficient) > 0.95) confidence += 0.05f // زيادة الثقة لمعامل ارتباط عالي
            if (points.any { it.first in 20f..30f }) confidence += 0.05f // زيادة الثقة إذا كانت هناك نقاط حول 25 ضربة
            // التصنيف حسب نظام USCS بناءً على موقع النقطة (LL, PI) في مخطط اللدونة
            val classification = when {
                // التربة ذات اللدونة المنخفضة (LL < 50)
                ll < 50 -> when {
                    // فوق خط A و PI >= 4 -> CL (طين منخفض اللدونة)
                    pi > 7 && pi >= aLinePI -> USCSClassification(
                        R.string.soil_cl,
                        R.string.desc_cl,
                        "CL",
                        confidence.coerceIn(0.1f, 0.99f)
                    )
                    // تحت خط A أو PI < 4 -> ML (طمي منخفض اللدونة)
                    pi < 4 || pi < aLinePI -> USCSClassification(
                        R.string.soil_ml,
                        R.string.desc_ml,
                        "ML",
                        confidence.coerceIn(0.1f, 0.99f)
                    )
                    // في المنطقة المزدوجة CL-ML
                    else -> USCSClassification(
                        R.string.soil_cl_ml,
                        R.string.desc_cl_ml,
                        "CL-ML",
                        confidence.coerceIn(0.1f, 0.99f)
                    )
                }
                // التربة ذات اللدونة العالية (LL >= 50)
                else -> when {
                    // فوق خط A -> CH (طين عالي اللدونة)
                    pi >= aLinePI -> USCSClassification(
                        R.string.soil_ch,
                        R.string.desc_ch,
                        "CH",
                        confidence.coerceIn(0.1f, 0.99f)
                    )
                    // تحت خط A -> MH (طمي عالي اللدونة / مرن)
                    else -> USCSClassification(
                        R.string.soil_mh,
                        R.string.desc_mh,
                        "MH",
                        confidence.coerceIn(0.1f, 0.99f)
                    )
                }
            }
            // إرجاع نتيجة التصنيف المتقدمة كاملة
            return AdvancedClassificationResult(
                basicClassification = classification, // التصنيف الأساسي USCS
                behaviorAnalysis = analyzeSoilBehavior(classification.symbol), // تحليل السلوك الهندسي
                engineeringProperties = estimateEngineeringProperties(classification.symbol), // تقدير الخصائص الهندسية
                constructionRecommendations = generateConstructionRecommendations(classification.symbol), // توصيات إنشائية
                qualityAssessment = assessDataQuality(
                    points,
                    correlationCoefficient,
                    ll
                ) // تقييم جودة البيانات
            )
        }

        // تحليل السلوك الهندسي المتوقع بناءً على رمز التصنيف (مثال مبسط)
        private fun analyzeSoilBehavior(symbol: String): SoilBehaviorAnalysis {
            // يجب أن يكون هذا المنطق أكثر تفصيلاً بناءً على الأبحاث والمعايير
            val swell = when { // تقدير احتمالية الانتفاخ
                symbol.contains("H") -> SwellPotential.HIGH // CH, MH
                symbol.contains("CL") -> SwellPotential.MEDIUM // CL
                else -> SwellPotential.LOW // ML, CL-ML, etc.
            }
            val compressibility = when { // تقدير الانضغاطية
                symbol.contains("H") -> Compressibility.HIGH // CH, MH
                symbol.contains("CL") -> Compressibility.MEDIUM // CL
                else -> Compressibility.LOW // ML, CL-ML, etc.
            }
            // يمكن إضافة منطق لتقدير النفاذية، التأثر بالصقيع، مقاومة القص بناءً على الرمز وربما LL/PI
            return SoilBehaviorAnalysis(
                swell,
                compressibility,
                Permeability.LOW,
                FrostSusceptibility.MEDIUM,
                ShearStrength.MEDIUM
            )
        }

        // تقدير نطاقات الخصائص الهندسية (مثال مبسط)
        private fun estimateEngineeringProperties(symbol: String): EngineeringProperties {
            // يجب أن تكون هذه النطاقات أكثر دقة بناءً على الأبحاث والمعايير
            // النطاقات هنا مجرد أمثلة
            val frictionAngle =
                if (symbol.contains("M")) 28f..34f else 20f..30f // زاوية الاحتكاك الداخلي (درجة)
            val cohesion = if (symbol.contains("C")) 10f..30f else 0f..10f // التماسك (كيلوباسكال)
            val compressionIndex =
                if (symbol.contains("H")) 0.3f..0.6f else 0.1f..0.3f // معامل الانضغاط
            val elasticModulus =
                if (symbol.contains("H")) 5f..15f else 15f..50f // معامل المرونة (ميجاباسكال)
            return EngineeringProperties(frictionAngle, cohesion, compressionIndex, elasticModulus)
        }

        // إنشاء توصيات إنشائية أولية بناءً على رمز التصنيف
        private fun generateConstructionRecommendations(symbol: String): List<ConstructionRecommendation> {
            return when (symbol) {
                "CL" -> listOf( // طين منخفض اللدونة
                    ConstructionRecommendation(
                        R.string.rec_cat_foundations,
                        R.string.rec_cl_foundations,
                        Priority.MEDIUM,
                        "CL Behavior"
                    ),
                    ConstructionRecommendation(
                        R.string.rec_cat_pavement,
                        R.string.rec_cl_pavement,
                        Priority.MEDIUM,
                        "CL Behavior"
                    )
                )

                "CH" -> listOf( // طين عالي اللدونة
                    ConstructionRecommendation(
                        R.string.rec_cat_foundations,
                        R.string.rec_ch_foundations,
                        Priority.HIGH,
                        "CH Behavior"
                    ),
                    ConstructionRecommendation(
                        R.string.rec_cat_earthworks,
                        R.string.rec_ch_earthworks,
                        Priority.HIGH,
                        "CH Behavior"
                    )
                )

                "ML" -> listOf( // طمي منخفض اللدونة
                    ConstructionRecommendation(
                        R.string.rec_cat_foundations,
                        R.string.rec_ml_foundations,
                        Priority.HIGH,
                        "ML Behavior"
                    ),
                    ConstructionRecommendation(
                        R.string.rec_cat_earthworks,
                        R.string.rec_ml_earthworks,
                        Priority.MEDIUM,
                        "ML Behavior"
                    )
                )

                "MH" -> listOf( // طمي عالي اللدونة / مرن
                    ConstructionRecommendation(
                        R.string.rec_cat_foundations,
                        R.string.rec_mh_foundations,
                        Priority.CRITICAL,
                        "MH Behavior"
                    ),
                    ConstructionRecommendation(
                        R.string.rec_cat_slopes,
                        R.string.rec_mh_slopes,
                        Priority.HIGH,
                        "MH Behavior"
                    )
                )

                "CL-ML" -> listOf( // طين طميي
                    ConstructionRecommendation(
                        R.string.rec_cat_foundations,
                        R.string.rec_cl_ml_foundations,
                        Priority.MEDIUM,
                        "CL-ML Behavior"
                    ),
                    ConstructionRecommendation(
                        R.string.rec_cat_compaction,
                        R.string.rec_cl_ml_compaction,
                        Priority.MEDIUM,
                        "CL-ML Behavior"
                    )
                )

                else -> listOf( // الحالة الافتراضية للرموز الأخرى
                    ConstructionRecommendation(
                        R.string.rec_general_cat,
                        R.string.rec_general_desc_professional,
                        Priority.LOW,
                        "General Soil Type"
                    )
                )
            }
        }

        // تقييم جودة البيانات (مثال مبسط)
        private fun assessDataQuality(
            points: List<Pair<Float, Float>>,
            correlationCoefficient: Float?,
            ll: Float
        ): QualityAssessment {
            // يجب أن يكون هذا المنطق أكثر تفصيلاً
            val quality =
                if (points.size >= 3 && correlationCoefficient != null && abs(correlationCoefficient) > 0.95) DataQuality.GOOD else DataQuality.FAIR
            val reliability =
                if (quality == DataQuality.GOOD) ReliabilityLevel.HIGH else ReliabilityLevel.MEDIUM
            return QualityAssessment(
                quality,
                reliability,
                ComplianceLevel.PARTIAL,
                listOf(R.string.quality_improvement_rec)
            )
        }
    }

    /**
     * يقوم بإنشاء بيانات مثال واقعية لاختبار حدود السيولة واللدونة.
     */
    object AtterbergExampleDataGenerator {
        // تعريف أنواع التربة الشائعة مع نطاقات LL و PI المتوقعة
        private enum class SoilProfile(
            val descriptionResId: Int, // معرف نص لوصف التربة
            val llRange: IntRange,     // نطاق حد السيولة
            val piRange: IntRange      // نطاق مؤشر اللدونة
        ) {
            LEAN_CLAY(R.string.example_desc_cl, 30..50, 10..22), // طين منخفض اللدونة
            FAT_CLAY(R.string.example_desc_ch, 55..90, 30..55),  // طين عالي اللدونة
            SILT(R.string.example_desc_ml, 25..45, 4..10)         // طمي
        }

        // دالة إنشاء بيانات المثال
        fun generate(): ExampleAtterbergData {
            val random = Random.Default // مولد أرقام عشوائية
            val profile = SoilProfile.values().random(random) // اختيار نوع تربة عشوائي
            // تحديد قيم LL و PI المستهدفة ضمن النطاق المحدد لنوع التربة
            val targetLL = random.nextInt(profile.llRange.first, profile.llRange.last).toFloat()
            val targetPI = random.nextInt(profile.piRange.first, profile.piRange.last).toFloat()
            val targetPL = targetLL - targetPI // حساب PL المستهدف
            // إنشاء عينات حد السيولة (عادة 3 نقاط)
            val llSamples = mutableListOf<LiquidLimitSample>()
            val blowsList =
                listOf(15, 20, 28, 35).shuffled() // استخدام أعداد ضربات قياسية وترتيبها عشوائياً
            for (i in 0..2) {
                val blows = blowsList[i]
                // محاكاة العلاقة العكسية بين عدد الضربات والمحتوى المائي (تقريبي)
                // WC ≈ LL + (25 - N) * factor + noise
                val wc =
                    targetLL + (25 - blows) * 0.4f + random.nextFloat() * 2 - 1 // إضافة تشويش بسيط
                llSamples.add(
                    LiquidLimitSample(
                        id = i + 1, // معرف للعينة
                        blows = blows.toString(), // عدد الضربات
                        waterContent = String.format(Locale.US, "%.1f", wc) // المحتوى المائي (منسق)
                    )
                )
            }
            // إنشاء عينات حد اللدونة (عادة نقطتان أو أكثر)
            val plSamples = (1..2).map { i ->
                val wc = targetPL + random.nextFloat() * 2 - 1 // إضافة تباين بسيط حول PL المستهدف
                PlasticLimitSample(
                    id = i,
                    waterContent = String.format(Locale.US, "%.1f", wc)
                )
            }
            // إرجاع بيانات المثال المنشأة
            return ExampleAtterbergData(
                descriptionResId = profile.descriptionResId, // وصف نوع التربة
                llSamples = llSamples,                       // قائمة عينات LL
                plSamples = plSamples                        // قائمة عينات PL
            )
        }
    }

    // --- منطق اختبار CBR ---
    object CBRCalculator {
        // الدالة الرئيسية لحساب CBR
        fun calculate(
            points: List<CBRDataPoint>,
            parameters: CBRTestParameters
        ): Pair<CBRCalculationResult?, List<CBRDataPoint>?> {
            if (points.size < 2) return Pair(null, null) // نحتاج نقطتين على الأقل
            // قيم الحمل القياسية لاختراق 2.5 مم و 5.0 مم (بالكيلونيوتن)
            val refLoad25 =
                parameters.refLoad25.toDoubleOrNull() ?: 13.34 // قيمة قياسية للمطرقة القياسية
            val refLoad50 =
                parameters.refLoad50.toDoubleOrNull() ?: 20.01 // قيمة قياسية للمطرقة القياسية
            // محاولة تصحيح المنحنى (إذا كان مقعراً في البداية)
            val corrected = correctCurve(points)
            // استخدام النقاط المصححة إذا تم التصحيح، وإلا استخدام النقاط الأصلية
            val pointsToUse = corrected ?: points
            // استيفاء قيمة الحمل عند اختراق 2.5 مم و 5.0 مم
            val load25 = interpolateLoadAt(pointsToUse, 2.5)
            val load50 = interpolateLoadAt(pointsToUse, 5.0)
            // إذا لم نتمكن من استيفاء القيم (نطاق الاختراق غير كافٍ)، نرجع null
            if (load25 == null || load50 == null) return Pair(null, corrected)
            // حساب قيم CBR عند 2.5 مم و 5.0 مم
            // CBR = (Load_at_penetration / Reference_Load_at_penetration) * 100
            val cbr25 = computeCBR(load25, refLoad25)
            val cbr50 = computeCBR(load50, refLoad50)
            // تحديد الرسالة المناسبة (تحذير إذا كانت CBR@5.0 > CBR@2.5)
            val messageResId = if (cbr50 > cbr25) {
                R.string.cbr_calc_warning_5mm // يجب إعادة الاختبار
            } else {
                R.string.cbr_calc_success // الحساب ناجح
            }
            // تحديد قيمة CBR النهائية
            val finalCbr = getFinalCBR(cbr25, cbr50)
            // تحليل المنحنى وتقديم رؤى هندسية
            val insights = CBRCurveAnalyzer.analyze(finalCbr, corrected != null, points)
            // تقدير معامل رد فعل التربة (k)
            val predictedK = predictSubgradeModulusK(finalCbr)
            // تجميع النتائج في كائن واحد
            val result = CBRCalculationResult(
                loadAt2_5 = load25,
                loadAt5_0 = load50,
                cbrAt2_5 = cbr25,
                cbrAt5_0 = cbr50,
                finalCbrValue = finalCbr,
                isCorrected = corrected != null,
                messageResId = messageResId,
                insights = insights,
                predictedKValue = predictedK
            )
            // إرجاع النتائج والنقاط المصححة (إذا وجدت)
            return Pair(result, corrected)
        }

        // تقدير معامل رد فعل التربة (k) من CBR (علاقة تجريبية مبسطة)
        private fun predictSubgradeModulusK(cbr: Double): Double {
            // k (MN/m³) ≈ 10 * CBR (علاقة شائعة مبسطة)
            return (10 * cbr).coerceAtLeast(0.0) // تأكد من أن القيمة ليست سالبة
        }

        // استيفاء خطي لقيمة الحمل عند اختراق معين
        internal fun interpolateLoadAt(points: List<CBRDataPoint>, penetration: Double): Double? {
            if (points.size < 2) return null // نحتاج نقطتين على الأقل للاستيفاء
            // البحث عن النقطتين اللتين يقع الاختراق المطلوب بينهما
            for (i in 0 until points.size - 1) {
                val p1 = points[i]
                val p2 = points[i + 1]
                if (penetration >= p1.penetration && penetration <= p2.penetration) {
                    // تجنب القسمة على صفر إذا كانت نقاط الاختراق متساوية
                    if (p2.penetration - p1.penetration == 0.0) return p1.load
                    // حساب النسبة المئوية للمسافة بين النقطتين
                    val fraction =
                        (penetration - p1.penetration) / (p2.penetration - p1.penetration)
                    // تطبيق الاستيفاء الخطي
                    return p1.load + fraction * (p2.load - p1.load)
                }
            }
            return null // الاختراق المطلوب خارج نطاق البيانات
        }

        // تصحيح المنحنى إذا كان الجزء الأولي مقعراً للأعلى (تصحيح نقطة الصفر)
        internal fun correctCurve(points: List<CBRDataPoint>): List<CBRDataPoint>? {
            if (points.size < 3) return null // نحتاج 3 نقاط على الأقل لتحديد التقعر والميل
            var maxSlopeIndex = -1 // فهرس بداية الجزء الأكثر انحدارًا
            var maxSlope = Double.MIN_VALUE // قيمة الميل الأقصى
            // البحث عن أقصى ميل إيجابي في المنحنى
            for (i in 0 until points.size - 1) {
                val p1 = points[i]
                val p2 = points[i + 1]
                if (p2.penetration > p1.penetration) { // تأكد من زيادة الاختراق
                    val slope = (p2.load - p1.load) / (p2.penetration - p1.penetration)
                    if (slope > maxSlope) {
                        maxSlope = slope
                        maxSlopeIndex = i
                    }
                }
            }
            // إذا لم نجد ميلًا موجبًا أو لم نجد أي ميل، لا يمكن التصحيح
            if (maxSlopeIndex == -1 || maxSlope <= 0) return null
            // حساب نقطة تقاطع المماس مع محور الاختراق (الصفر الجديد)
            val p1_pen = points[maxSlopeIndex].penetration
            val p1_load = points[maxSlopeIndex].load
            val newZeroPenetration = p1_pen - (p1_load / maxSlope)
            // تطبيق التصحيح فقط إذا كان الصفر الجديد موجبًا بشكل ملحوظ
            return if (newZeroPenetration > 0.001) { // حد لتجنب التصحيحات الطفيفة جدًا
                // إزاحة جميع نقاط الاختراق بمقدار الصفر الجديد
                points.map { point ->
                    CBRDataPoint(
                        penetration = point.penetration - newZeroPenetration,
                        load = point.load
                    )
                }
            } else {
                null // لا حاجة للتصحيح أو لا يمكن تطبيقه
            }
        }

        // حساب CBR كنسبة مئوية
        private fun computeCBR(load: Double, refLoad: Double): Double {
            if (refLoad == 0.0) return 0.0 // تجنب القسمة على صفر
            return (load / refLoad) * 100.0
        }

        // تحديد قيمة CBR النهائية
        private fun getFinalCBR(cbr2_5: Double, cbr5_0: Double): Double {
            return if (cbr5_0 > cbr2_5) cbr5_0 else cbr2_5
        }
    }

    /**
     * محرك الذكاء الاصطناعي لتحليل منحنى CBR وتقديم رؤى هندسية احترافية.
     */
    object CBRCurveAnalyzer {
        // تحليل شامل لنتائج CBR
        fun analyze(
            cbrValue: Double,
            isCorrected: Boolean,
            points: List<CBRDataPoint>
        ): CBRInsights {
            val quality = classifyStrength(cbrValue) // تصنيف جودة التربة بناءً على CBR
            val modulus = estimateResilientModulus(cbrValue) // تقدير معامل المرونة
            val strength = estimateShearStrength(cbrValue) // تقدير مقاومة القص (للتربة المتماسكة)
            val recommendation = generateRecommendations(quality.first) // إنشاء توصية أولية
            val interpretation = interpretCurveShape(isCorrected, points) // تفسير شكل المنحنى
            // تجميع الرؤى في كائن واحد
            return CBRInsights(
                qualityRatingResId = quality.first, // معرف نص تقييم الجودة
                ratingColorHex = quality.second, // لون التقييم
                curveInterpretationResId = interpretation, // معرف نص تفسير المنحنى
                estimatedResilientModulus = "${modulus.first} - ${modulus.second} MPa", // نطاق معامل المرونة المقدر
                estimatedShearStrength = "${strength.first} - ${strength.second} kPa", // نطاق مقاومة القص المقدرة
                primaryRecommendationResId = recommendation // معرف نص التوصية الأولية
            )
        }

        // تصنيف قوة التربة بناءً على قيمة CBR النهائية
        private fun classifyStrength(cbr: Double): Pair<Int, String> { // (معرف النص, لون ست عشري)
            return when {
                cbr >= 80 -> R.string.cbr_rating_excellent to "#4CAF50" // ممتاز
                cbr >= 30 -> R.string.cbr_rating_very_good to "#8BC34A" // جيد جدًا
                cbr >= 20 -> R.string.cbr_rating_good to "#CDDC39" // جيد
                cbr >= 8 -> R.string.cbr_rating_fair to "#FFEB3B" // مقبول
                cbr >= 4 -> R.string.cbr_rating_poor to "#FF9800" // ضعيف
                else -> R.string.cbr_rating_very_poor to "#F44336" // ضعيف جدًا
            }
        }

        // تفسير شكل منحنى CBR
        private fun interpretCurveShape(isCorrected: Boolean, points: List<CBRDataPoint>): Int {
            if (isCorrected) { // إذا تم تطبيق التصحيح
                return R.string.cbr_interp_corrected
            }
            val lastPoint = points.lastOrNull()
            // التحقق مما إذا توقف الاختبار مبكرًا (قبل 7.5 مم)
            if (lastPoint != null && lastPoint.penetration < 7.5) {
                return R.string.cbr_interp_stopped_early
            }
            return R.string.cbr_interp_normal // الشكل طبيعي
        }

        // تقدير معامل المرونة (Mr) من CBR (علاقة تجريبية شائعة)
        private fun estimateResilientModulus(cbr: Double): Pair<Int, Int> {
            // Mr(psi) ≈ 1500 * CBR
            val mrPsi = 1500 * cbr
            val mrMpa = mrPsi / 145.0 // التحويل من psi إلى MPa
            // توفير نطاق يعكس التباين النموذجي
            val lowerBound = (mrMpa * 0.8).toInt()
            val upperBound = (mrMpa * 1.2).toInt()
            return lowerBound to upperBound
        }

        // تقدير مقاومة القص غير المصرف (Su) من CBR (للتربة المتماسكة بشكل أساسي)
        private fun estimateShearStrength(cbr: Double): Pair<Int, Int> {
            if (cbr > 15) return 0 to 0 // غير قابلة للتطبيق على المواد القوية
            val su = 20 * cbr // Su (kPa) ≈ 20 * CBR
            return (su * 0.75).toInt() to (su * 1.25).toInt() // توفير نطاق
        }

        // إنشاء توصية أولية بناءً على تقييم الجودة
        private fun generateRecommendations(qualityResId: Int): Int {
            return when (qualityResId) {
                R.string.cbr_rating_excellent, R.string.cbr_rating_very_good -> R.string.cbr_rec_excellent
                R.string.cbr_rating_good -> R.string.cbr_rec_good
                R.string.cbr_rating_fair -> R.string.cbr_rec_fair
                R.string.cbr_rating_poor -> R.string.cbr_rec_poor
                R.string.cbr_rating_very_poor -> R.string.cbr_rec_very_poor
                else -> R.string.rec_general_desc_professional
            }
        }
    }


    /**
     * يقوم بإنشاء بيانات مثال واقعية لاختبار CBR عن طريق محاكاة أنواع مختلفة من التربة.
     */
    object CBRExampleDataGenerator {
        // تعريف أنواع التربة مع نطاقات قوة وشكل منحنى مميز
        private enum class SoilProfile(
            val descriptionResId: Int, // معرف نص الوصف
            val baseStrengthRange: ClosedRange<Double>, // نطاق الحمل (كيلونيوتن) عند اختراق 5.0 مم
            val shape: List<Pair<Double, Double>> // قائمة أزواج (الاختراق, معامل الحمل)
        ) {
            GOOD_SUBBASE(
                R.string.example_desc_cbr_good_subbase, 4.0..16.0,
                listOf(
                    0.0 to 0.0, 0.5 to 0.094, 1.0 to 0.219, 1.5 to 0.352, 2.0 to 0.516,
                    2.5 to 0.664, 3.0 to 0.797, 4.0 to 0.906, 5.0 to 1.0, 7.5 to 1.082,
                    10.0 to 1.117, 12.5 to 1.125
                )
            ),
            SOFT_CLAY(
                R.string.example_desc_cbr_soft_clay, 0.5..2.0,
                listOf(
                    0.0 to 0.0, 0.5 to 0.3, 1.0 to 0.5, 1.5 to 0.65, 2.0 to 0.78,
                    2.5 to 0.88, 3.0 to 0.92, 4.0 to 0.96, 5.0 to 1.0, 7.5 to 1.04,
                    10.0 to 1.06, 12.5 to 1.08
                )
            ),
            CORRECTION_NEEDED(
                R.string.example_desc_cbr_correction, 2.0..8.0,
                listOf(
                    0.0 to 0.0, 0.5 to 0.1, 1.0 to 0.2, 1.5 to 0.45, 2.0 to 0.7,
                    2.5 to 0.85, 3.0 to 0.9, 4.0 to 0.95, 5.0 to 1.0, 7.5 to 1.05,
                    10.0 to 1.08, 12.5 to 1.1
                )
            )
        }

        // دالة إنشاء بيانات المثال
        fun generate(): ExampleCBRData {
            val random = Random.Default
            val profile = SoilProfile.values().random(random)
            val baseStrength = random.nextDouble(
                profile.baseStrengthRange.start,
                profile.baseStrengthRange.endInclusive
            )
            // إنشاء نقاط البيانات بناءً على شكل المنحنى
            val points = profile.shape.map { (penetration, factor) ->
                val idealLoad = baseStrength * factor
                val noise = idealLoad * random.nextDouble(-0.04, 0.04) // إضافة تشويش
                val finalLoad = kotlin.math.max(0.0, idealLoad + noise) // ضمان عدم السلبية
                CBRDataPoint(penetration = penetration, load = finalLoad)
            }
            return ExampleCBRData(points, profile.descriptionResId)
        }
    }

    // --- منطق التحليل المنخلي ---
    object SieveAnalysisCalculator {
        // الدالة الرئيسية لحساب نتائج التحليل المنخلي
        fun calculate(sieves: List<Sieve>, params: ClassificationParameters): SieveAnalysisResult {
            // بروتوكول لفرض قيم تراكمية غير متناقصة
            var lastValidCumulativeWeight = 0.0
            val calculatedSievesWithCumulative = sieves.map { sieve ->
                val currentInput = sieve.retainedWeight.toDoubleOrNull()
                if (currentInput != null && currentInput >= lastValidCumulativeWeight) {
                    lastValidCumulativeWeight = currentInput
                }
                sieve.copy(cumulativeRetained = lastValidCumulativeWeight)
            }

            val sumOfRetained =
                calculatedSievesWithCumulative.lastOrNull()?.cumulativeRetained ?: 0.0
            val initialWeight = params.initialWeight.toDoubleOrNull()
            val totalWeight =
                if (initialWeight != null && initialWeight > 0) initialWeight else sumOfRetained

            if (totalWeight == 0.0) {
                return SieveAnalysisResult(
                    sieves = sieves,
                    0f,
                    0f,
                    0f,
                    null,
                    null,
                    null,
                    null,
                    null,
                    0f,
                    null,
                    null,
                    null,
                    null
                )
            }

            // حساب نسبة فاقد المواد
            val materialLossPercentage = if (initialWeight != null && initialWeight > 0) {
                ((initialWeight - sumOfRetained) / initialWeight * 100.0).toFloat()
            } else {
                null
            }

            // حساب النسبة المئوية المارة لكل منخل
            val calculatedSieves = calculatedSievesWithCumulative.map { sieve ->
                val percentPassing =
                    (((totalWeight - sieve.cumulativeRetained) / totalWeight) * 100.0).coerceIn(
                        0.0,
                        100.0
                    )
                sieve.copy(percentPassing = percentPassing)
            }

            // --- حساب النسب المئوية للمكونات الرئيسية ---
            val p200 =
                calculatedSieves.find { abs(it.opening - 0.075) < 0.001 }?.percentPassing ?: 0.0
            val p4 = calculatedSieves.find { abs(it.opening - 4.75) < 0.001 }?.percentPassing ?: 0.0
            val percentGravel = (100.0 - p4).toFloat()
            val percentSand = (p4 - p200).toFloat()
            val percentFines = p200.toFloat()

            // --- حساب قيم D (الأقطار المميزة) ---
            val d10 = getDx(calculatedSieves, 10.0)
            val d30 = getDx(calculatedSieves, 30.0)
            val d60 = getDx(calculatedSieves, 60.0)

            // حساب Cu و Cc
            val cu = if (d10 != null && d60 != null && d10 > 0) d60 / d10 else null
            val cc =
                if (d10 != null && d30 != null && d60 != null && d10 > 0 && d60 > 0) (d30.pow(2)) / (d10 * d60) else null

            // --- حساب معامل النعومة (FM) ---
            val fmSievesOpenings = listOf(4.75, 2.36, 1.18, 0.6, 0.3, 0.15)
            val sumCumulativePercentRetained = calculatedSieves
                .filter { s -> fmSievesOpenings.any { fms -> abs(s.opening - fms) < 0.001 } }
                .sumOf { 100.0 - it.percentPassing } // (100 - % المار) = % المحجوز
            val finenessModulus = (sumCumulativePercentRetained / 100.0).toFloat()

            // --- تقدير النفاذية (معادلة هازن) ---
            val isCleanSand = (percentSand > 50 && percentFines < 5 && cu != null && cu < 6)
            val estimatedPermeability = if (isCleanSand && d10 != null && d10 > 0) {
                val C = 1.0 // ثابت هازن
                (C * (d10 / 10.0).pow(2)) // D10 بالمليمتر -> النتيجة بالسنتيمتر/ثانية
            } else {
                null
            }

            return SieveAnalysisResult(
                sieves = calculatedSieves, // 🟢 التصحيح هنا
                percentGravel = percentGravel,
                percentSand = percentSand,
                percentFines = percentFines,
                d10 = d10,
                d30 = d30,
                d60 = d60,
                cu = cu,
                cc = cc,
                finenessModulus = finenessModulus,
                materialLossPercentage = materialLossPercentage,
                estimatedPermeability = estimatedPermeability
            )
        }

        // دالة مساعدة لاستيفاء قيمة Dx
        private fun getDx(sieves: List<Sieve>, percent: Double): Double? {
            val reversedSieves = sieves.reversed()
            for (i in 0 until reversedSieves.size - 1) {
                val s1 = reversedSieves[i] // فتحة أصغر، نسبة مارة أقل
                val s2 = reversedSieves[i + 1] // فتحة أكبر، نسبة مارة أعلى
                if (s1.percentPassing <= percent && s2.percentPassing >= percent) {
                    if (s1.opening <= 0) return null
                    if (s2.percentPassing == s1.percentPassing || s2.opening <= 0) return s1.opening
                    // استيفاء لوغاريتمي للقطر
                    val logD1 = log10(s1.opening)
                    val logD2 = log10(s2.opening)
                    val logDx =
                        logD1 + (percent - s1.percentPassing) * (logD2 - logD1) / (s2.percentPassing - s1.percentPassing)
                    return 10.0.pow(logDx)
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
            params: ClassificationParameters
        ): SoilClassificationResult {
            val ll = params.liquidLimit.toFloatOrNull() ?: 0f
            val pl = params.plasticLimit.toFloatOrNull() ?: 0f
            val pi = if (ll > 0 && pl > 0 && ll >= pl) ll - pl else 0f
            val aashto = classifyAASHTO(result, ll, pi)
            val uscs = classifyUSCS(result, ll, pi)
            val aiCommentary = getAiCommentary(aashto, uscs, result, ll, pi)
            val recommendation = getRecommendation(aashto, uscs)
            return SoilClassificationResult(aashto, uscs, aiCommentary, recommendation)
        }

        // تصنيف التربة حسب نظام AASHTO
        private fun classifyAASHTO(
            result: SieveAnalysisResult,
            ll: Float,
            pi: Float
        ): AASHTOResult {
            val p10 =
                result.sieves.find { abs(it.opening - 2.00) < 0.001 }?.percentPassing?.toFloat()
                    ?: 100f
            val p40 =
                result.sieves.find { abs(it.opening - 0.425) < 0.001 }?.percentPassing?.toFloat()
                    ?: 100f
            val p200 = result.percentFines
            if (p200 <= 35) { // مواد حبيبية
                if (p200 <= 25 && p40 <= 50 && pi <= 6) {
                    if (p200 <= 15 && p40 <= 30) return AASHTOResult("A-1-a", "0")
                    return AASHTOResult("A-1-b", "0")
                }
                if (p200 <= 10 && p40 > 50 && pi <= 0) return AASHTOResult("A-3", "0")
                val gi = calculateGI(p200, ll, pi).toString()
                if (ll <= 40 && pi <= 10) return AASHTOResult("A-2-4", gi)
                if (ll > 40 && pi <= 10) return AASHTOResult("A-2-5", gi)
                if (ll <= 40 && pi > 10) return AASHTOResult("A-2-6", gi)
                if (ll > 40 && pi > 10) return AASHTOResult("A-2-7", gi)
            } else { // مواد طميية-طينية
                val gi = calculateGI(p200, ll, pi).toString()
                if (ll <= 40 && pi <= 10) return AASHTOResult("A-4", gi)
                if (ll > 40 && pi <= 10) return AASHTOResult("A-5", gi)
                if (ll <= 40 && pi > 10) return AASHTOResult("A-6", gi)
                if (ll > 40 && pi > 10) {
                    return if (pi <= ll - 30) AASHTOResult("A-7-5", gi)
                    else AASHTOResult("A-7-6", gi)
                }
            }
            return AASHTOResult("Unknown", "N/A")
        }

        // حساب مؤشر المجموعة (GI)
        private fun calculateGI(f: Float, ll: Float, pi: Float): Int {
            if (ll == 0f || pi == 0f) return 0
            var gi = (f - 35) * (0.2 + 0.005 * (ll - 40)) + 0.01 * (f - 15) * (pi - 10)
            if (gi < 0) gi = 0.0
            return gi.toInt()
        }

        // تصنيف التربة حسب نظام USCS
        fun classifyUSCS(result: SieveAnalysisResult, ll: Float, pi: Float): USCSResult {
            val fines = result.percentFines
            val gravel = result.percentGravel
            val sand = result.percentSand
            if (fines >= 50) { // تربة ناعمة
                val aLine = 0.73f * (ll - 20)
                return if (ll < 50) { // لدونة منخفضة
                    if (pi > aLine && pi >= 4) USCSResult("CL", R.string.desc_cl)
                    else USCSResult("ML", R.string.desc_ml)
                } else { // لدونة عالية
                    if (pi > aLine) USCSResult("CH", R.string.desc_ch)
                    else USCSResult("MH", R.string.desc_mh)
                }
            } else { // تربة خشنة
                val isGravel = gravel >= sand
                val cu = result.cu ?: 0.0
                val cc = result.cc ?: 0.0
                if (fines < 5) { // نظيفة
                    if (isGravel) {
                        return if (cu >= 4 && cc in 1.0..3.0) USCSResult(
                            "GW",
                            R.string.uscs_desc_gw
                        ) else USCSResult("GP", R.string.uscs_desc_gp)
                    } else { // رمل
                        return if (cu >= 6 && cc in 1.0..3.0) USCSResult(
                            "SW",
                            R.string.uscs_desc_sw
                        ) else USCSResult("SP", R.string.uscs_desc_sp)
                    }
                } else if (fines > 12) { // مع مواد ناعمة
                    val aLine = 0.73f * (ll - 20)
                    val plotsAboveAline = pi > aLine
                    if (isGravel) {
                        return if (plotsAboveAline) USCSResult(
                            "GC",
                            R.string.uscs_desc_gc
                        ) else USCSResult("GM", R.string.uscs_desc_gm)
                    } else { // رمل
                        return if (plotsAboveAline) USCSResult(
                            "SC",
                            R.string.uscs_desc_sc
                        ) else USCSResult("SM", R.string.uscs_desc_sm)
                    }
                } else { // رمز مزدوج
                    val aLine = 0.73f * (ll - 20)
                    val plotsAboveAline = pi > aLine
                    if (isGravel) {
                        val first = if (cu >= 4 && cc in 1.0..3.0) "GW" else "GP"
                        val second = if (plotsAboveAline) "GC" else "GM"
                        return USCSResult("$first-$second", R.string.uscs_desc_dual)
                    } else { // رمل
                        val first = if (cu >= 6 && cc in 1.0..3.0) "SW" else "SP"
                        val second = if (plotsAboveAline) "SC" else "SM"
                        return USCSResult("$first-$second", R.string.uscs_desc_dual)
                    }
                }
            }
        }

        // تحديد قابلية التأثر بالصقيع
        fun getFrostSusceptibility(percentFines: Float): FrostSusceptibilityResult {
            return when {
                percentFines <= 3 -> FrostSusceptibilityResult(R.string.frost_neg, "#4CAF50")
                percentFines <= 10 -> FrostSusceptibilityResult(R.string.frost_low, "#8BC34A")
                percentFines <= 20 -> FrostSusceptibilityResult(R.string.frost_medium, "#FFEB3B")
                percentFines <= 35 -> FrostSusceptibilityResult(R.string.frost_high, "#FF9800")
                else -> FrostSusceptibilityResult(R.string.frost_v_high, "#F44336")
            }
        }

        // إنشاء تعليق هندسي ذكي
        private fun getAiCommentary(
            aashto: AASHTOResult,
            uscs: USCSResult,
            result: SieveAnalysisResult,
            ll: Float,
            pi: Float
        ): Int {
            val isWellGraded = (uscs.groupName.startsWith("GW") || uscs.groupName.startsWith("SW"))
            val isPoorlyGraded =
                (uscs.groupName.startsWith("GP") || uscs.groupName.startsWith("SP"))
            val isHighPlasticity = (uscs.groupName.contains("H"))
            return when {
                isWellGraded -> R.string.commentary_well_graded
                isPoorlyGraded -> R.string.commentary_poorly_graded
                isHighPlasticity -> R.string.commentary_high_plasticity
                result.percentSand > 50 && result.percentFines > 12 -> R.string.commentary_sandy_fines
                else -> R.string.commentary_low_plasticity
            }
        }

        // إنشاء توصية استخدام أولية
        private fun getRecommendation(aashto: AASHTOResult, uscs: USCSResult): Int {
            return when {
                uscs.groupName.startsWith("G") || uscs.groupName.startsWith("S") -> R.string.cbr_rec_good
                uscs.groupName.contains("H") -> R.string.cbr_rec_poor
                else -> R.string.cbr_rec_fair
            }
        }

        // تقدير الخصائص الهندسية
        fun predictEngineeringProperties(
            result: SieveAnalysisResult,
            params: ClassificationParameters,
            uscs: USCSResult
        ): PredictedProperties? {
            val ll = params.liquidLimit.toFloatOrNull()
            val pi = params.plasticLimit.toFloatOrNull()?.let { pl -> ll?.minus(pl) }
            val p200 = result.percentFines
            if (ll == null || pi == null) return null // نحتاج حدود أتربرج
            val predictedMdd: Float
            val predictedOmc: Float
            if (uscs.groupName.contains("C") || uscs.groupName.contains("M")) { // تربة ناعمة أو خشنة مع ناعم
                predictedOmc = (2.4f + 0.6f * ll + 0.23f * pi).coerceIn(8f, 35f)
                predictedMdd = (2.14f - 0.007f * ll - 0.005f * pi).coerceIn(1.6f, 2.1f) // g/cm³
            } else { // تربة خشنة نظيفة
                predictedOmc = (0.25f * ll + 0.15f * pi + 0.05f * p200).coerceIn(5f, 20f)
                predictedMdd =
                    (2.25f - 0.002f * ll - 0.001f * pi - 0.008f * p200).coerceIn(1.8f, 2.3f)
            }
            // تقدير CBR
            val predictedCbr: Float? = if (pi > 0) {
                val logCbr = 2.4 - 1.8 * log10(pi.toDouble()) + 0.08 * predictedMdd
                (10.0.pow(logCbr)).toFloat().coerceIn(1f, 100f)
            } else {
                null // لا يمكن التنبؤ للتربة غير اللدنة بهذا النموذج
            }
            return PredictedProperties(
                predictedMdd = if (predictedMdd.isNaN()) null else predictedMdd,
                predictedOmc = if (predictedOmc.isNaN()) null else predictedOmc,
                predictedCbr = if (predictedCbr == null || predictedCbr.isNaN()) null else predictedCbr
            )
        }
    }

    // --- منطق اختبار بروكتور ---
    object ProctorCalculator {
        // حساب منحنى بروكتور (MDD و OMC)
        fun calculate(
            points: List<ProctorDataPoint>,
            parameters: ProctorTestParameters
        ): ProctorResult? {
            if (points.size < 3) return null // نحتاج 3 نقاط على الأقل
            // ملاءمة قطع مكافئ: y = ax^2 + bx + c
            val n = points.size.toDouble()
            val sumX = points.sumOf { it.moistureContent }
            val sumY = points.sumOf { it.dryDensity }
            val sumX2 = points.sumOf { it.moistureContent.pow(2) }
            val sumX3 = points.sumOf { it.moistureContent.pow(3) }
            val sumX4 = points.sumOf { it.moistureContent.pow(4) }
            val sumXY = points.sumOf { it.moistureContent * it.dryDensity }
            val sumX2Y = points.sumOf { it.moistureContent.pow(2) * it.dryDensity }
            // حل النظام الخطي باستخدام مصفوفة (حذف غاوسي)
            val matrix = arrayOf(
                doubleArrayOf(sumX4, sumX3, sumX2, sumX2Y),
                doubleArrayOf(sumX3, sumX2, sumX, sumXY),
                doubleArrayOf(sumX2, sumX, n, sumY)
            )
            // حذف غاوسي بسيط
            for (i in 0..2) {
                var maxEl = abs(matrix[i][i])
                var maxRow = i
                for (k in i + 1..2) {
                    if (abs(matrix[k][i]) > maxEl) {
                        maxEl = abs(matrix[k][i])
                        maxRow = k
                    }
                }
                for (k in i..3) {
                    val tmp = matrix[maxRow][k]
                    matrix[maxRow][k] = matrix[i][k]
                    matrix[i][k] = tmp
                }
                if (abs(matrix[i][i]) < 1e-9) return null // مصفوفة مفردة
                for (k in i + 1..2) {
                    val c = -matrix[k][i] / matrix[i][i]
                    for (j in i..3) {
                        if (i == j) {
                            matrix[k][j] = 0.0
                        } else {
                            matrix[k][j] += c * matrix[i][j]
                        }
                    }
                }
            }
            // تعويض عكسي
            val coeffs = DoubleArray(3)
            for (i in 2 downTo 0) {
                coeffs[i] = matrix[i][3] / matrix[i][i]
                for (k in i - 1 downTo 0) {
                    matrix[k][3] -= matrix[k][i] * coeffs[i]
                }
            }
            val a = coeffs[0]
            val b = coeffs[1]
            val c = coeffs[2]
            if (a >= 0) return null // القطع المكافئ يجب أن يفتح للأسفل
            // حساب OMC و MDD
            val omc = -b / (2 * a)
            val mdd = a * omc.pow(2) + b * omc + c
            // إنشاء نقاط للمنحنى المُلائم
            val minMoisture = points.first().moistureContent - 2
            val maxMoisture = points.last().moistureContent + 2
            val fittedCurvePoints = (0..100).map { i ->
                val mc = minMoisture + (maxMoisture - minMoisture) * i / 100
                val dd = a * mc.pow(2) + b * mc + c
                // (تعديل) استخدام FloatPair(mc, dd)
                FloatPair(mc = mc.toFloat(), dd = dd.toFloat())
            }.toMutableList()
            // إنشاء نقاط منحنى ZAV
            val gs = parameters.specificGravity.toDoubleOrNull() ?: 2.70
            val zavPoints = fittedCurvePoints.map {
                val w = it.mc / 100.0
                val zavDensity = (gs * 1.0) / (1 + w * gs) // بافتراض γw = 1.0 g/cm³
                // (تعديل) استخدام FloatPair(mc, dd)
                FloatPair(mc = it.mc, dd = zavDensity.toFloat())
            }
            return ProctorResult(
                points = points,
                maxDryDensity = mdd.toFloat(),
                optimumMoistureContent = omc.toFloat(),
                fittedCurvePoints = fittedCurvePoints,
                zavCurvePoints = zavPoints,
                ninetyFivePercentMDD = (mdd * 0.95).toFloat()
            )
        }

        // استيفاء الكثافة عند رطوبة معينة
        fun getDensityAtMoisture(curvePoints: List<FloatPair>, moisture: Double): Float? {
            if (curvePoints.size < 2) return null
            for (i in 0 until curvePoints.size - 1) {
                val p1 = curvePoints[i]
                val p2 = curvePoints[i + 1]
                // (تعديل) استخدام .mc و .dd
                if (moisture >= p1.mc && moisture <= p2.mc) {
                    if (p2.mc - p1.mc == 0f) return p1.dd
                    val fraction = (moisture.toFloat() - p1.mc) / (p2.mc - p1.mc)
                    return (p1.dd + fraction * (p2.dd - p1.dd))
                }
            }
            return null
        }

        // إيجاد نطاق الرطوبة لنسبة دمك معينة
        // (تعديل) إرجاع MoistureRange?
        fun getMoistureRangeForCompaction(
            curvePoints: List<FloatPair>,
            mdd: Float,
            requiredCompaction: Double
        ): MoistureRange? {
            if (curvePoints.isEmpty()) return null
            val targetDensity = mdd * (requiredCompaction / 100.0)
            val intersections = mutableListOf<Float>()
            for (i in 0 until curvePoints.size - 1) {
                val p1 = curvePoints[i]
                val p2 = curvePoints[i + 1]
                // (تعديل) استخدام .dd
                if ((p1.dd >= targetDensity && p2.dd < targetDensity) || (p1.dd < targetDensity && p2.dd >= targetDensity)) {
                    // (تعديل) استخدام .dd و .mc
                    val fraction = (targetDensity.toFloat() - p1.dd) / (p2.dd - p1.dd)
                    val moisture = p1.mc + fraction * (p2.mc - p1.mc)
                    intersections.add(moisture)
                }
            }
            return if (intersections.size >= 2) {
                // (تعديل) إرجاع MoistureRange
                MoistureRange(
                    minMc = intersections.minOrNull() ?: 0f,
                    maxMc = intersections.maxOrNull() ?: 0f
                )
            } else {
                null
            }
        }
    }

    // إنشاء بيانات مثال لاختبار بروكتور
    object ProctorExampleDataGenerator {
        private data class ProctorProfile(
            val descriptionResId: Int,
            val omc: Double,
            val mdd: Double,
            val gs: String
        )

        private val profiles = listOf(
            ProctorProfile(R.string.example_desc_proctor_sc, 10.5, 2.12, "2.68"), // رمل طيني
            ProctorProfile(
                R.string.example_desc_proctor_cl,
                16.0,
                1.85,
                "2.72"
            ), // طين منخفض اللدونة
            ProctorProfile(R.string.example_desc_proctor_gw, 7.5, 2.25, "2.65")  // حصى جيد التدرج
        )

        fun generate(): ExampleProctorData {
            val random = Random.Default
            val profile = profiles.random(random)
            val standardVolume = 944.0 // cm³
            val moldWeight = 4250.0 + random.nextDouble(-5.0, 5.0) // g
            val testType =
                if (random.nextBoolean()) ProctorTestType.MODIFIED else ProctorTestType.STANDARD
            val params = ProctorTestParameters(
                moldWeight = String.format(Locale.US, "%.1f", moldWeight),
                moldVolume = String.format(Locale.US, "%.0f", standardVolume), // استخدام نفس الحجم
                specificGravity = profile.gs,
                testType = testType
            )
            val points = mutableListOf<ProctorDataPoint>()
            val moisturePoints = listOf(-4.0, -2.0, 0.0, 2.0, 4.0).shuffled(random)
            for (i in 0..4) {
                val moisture = profile.omc + moisturePoints[i] + random.nextDouble(-0.5, 0.5)
                val k = 0.005 + random.nextDouble(-0.0005, 0.0005)
                val dryDensity =
                    profile.mdd - k * (moisture - profile.omc).pow(2) + random.nextDouble(
                        -0.01,
                        0.01
                    )
                val wetDensity = dryDensity * (1 + moisture / 100.0)
                points.add(
                    ProctorDataPoint(
                        moistureContent = "%.1f".format(Locale.US, moisture).toDouble(),
                        wetDensity = "%.3f".format(Locale.US, wetDensity).toDouble(),
                        dryDensity = "%.3f".format(Locale.US, dryDensity).toDouble()
                    )
                )
            }
            return ExampleProctorData(
                parameters = params,
                points = points.sortedBy { it.moistureContent },
                descriptionResId = profile.descriptionResId
            )
        }
    }

    // --- منطق الوزن النوعي (Specific Gravity) ---
    object SpecificGravityCalculator {
        // عامل تصحيح درجة حرارة كثافة الماء
        internal fun getCorrectionFactor(temp: Double): Double {
            val densityAtT = 1.00013 - 6.8e-6 * temp - 4.8e-6 * temp.pow(2)
            val densityAt20 = 0.99823 // كثافة الماء عند 20°C
            return densityAtT / densityAt20
        }

        // حساب Gs للتربة الناعمة (ASTM D854)
        fun calculateFineSoil(data: GsFineSoilData): GsResult? {
            val massPycnometer = data.massPycnometer.toDoubleOrNull()
            val massPycnometerDrySoil = data.massPycnometerDrySoil.toDoubleOrNull()
            val massPycnometerSoilWater = data.massPycnometerSoilWater.toDoubleOrNull()
            val massPycnometerWater = data.massPycnometerWater.toDoubleOrNull()
            val temp = data.temperature.toDoubleOrNull() ?: 20.0
            if (massPycnometer == null || massPycnometerDrySoil == null || massPycnometerSoilWater == null || massPycnometerWater == null) return null
            if (massPycnometerDrySoil <= massPycnometer || massPycnometerWater <= massPycnometer || massPycnometerSoilWater <= massPycnometerDrySoil) return null
            val massDrySoil = massPycnometerDrySoil - massPycnometer
            val denominator =
                (massPycnometerWater - massPycnometer) - (massPycnometerSoilWater - massPycnometerDrySoil)
            if (massDrySoil <= 0 || denominator <= 0) return null
            val gsAtTempT = massDrySoil / denominator
            val kt = getCorrectionFactor(temp)
            val gs = gsAtTempT * kt
            return GsResult(specificGravity = gs)
        }

        // حساب Gs للركام الخشن (ASTM C127)
        fun calculateCoarseSoil(data: GsCoarseSoilData): GsResult? {
            val massDry = data.massDry.toDoubleOrNull() // A
            val massSSD = data.massSSD.toDoubleOrNull() // B
            val massSubmerged = data.massSubmerged.toDoubleOrNull() // C
            if (massDry == null || massSSD == null || massSubmerged == null) return null
            if (massSSD < massDry || massSSD <= massSubmerged) return null
            val denominatorGs = massDry - massSubmerged
            val denominatorGsSsd = massSSD - massSubmerged
            val denominatorAbs = massDry
            if (denominatorGs <= 0.0 || denominatorGsSsd <= 0.0 || denominatorAbs <= 0.0) return null
            val gs = massDry / denominatorGs // Gs الظاهري
            val gsSsd = massSSD / denominatorGsSsd // Gs الكلي (SSD)
            val absorption = ((massSSD - massDry) / massDry) * 100.0 // الامتصاص
            return GsResult(
                specificGravity = gs,
                specificGravitySSD = gsSsd,
                absorption = absorption
            )
        }
    }

    // إنشاء بيانات مثال لاختبار الوزن النوعي
    object GsExampleDataGenerator {
        // إنشاء مثال للتربة الناعمة
        fun generateFine(): ExampleGsFineData {
            val random = Random.Default
            val massPyc = random.nextDouble(140.0, 150.0)
            val massDrySoil = random.nextDouble(50.0, 60.0)
            val gs_target = random.nextDouble(2.65, 2.75)
            val temp = 22.5
            val kt = SpecificGravityCalculator.getCorrectionFactor(temp)
            val massPycDrySoil = massPyc + massDrySoil
            val massWaterInPyc_T = random.nextDouble(350.0, 360.0)
            val massPycWater_T = massPyc + massWaterInPyc_T
            val expected_M_psw_T =
                massPycDrySoil + massWaterInPyc_T - (massDrySoil / (gs_target / kt))
            val massPycSoilWater = expected_M_psw_T + random.nextDouble(-0.1, 0.1)
            return ExampleGsFineData(
                data = GsFineSoilData(
                    pycnometerNumber = random.nextInt(1, 20).toString(),
                    massPycnometer = "%.2f".format(Locale.US, massPyc),
                    massPycnometerDrySoil = "%.2f".format(Locale.US, massPycDrySoil),
                    massPycnometerSoilWater = "%.2f".format(Locale.US, massPycSoilWater),
                    massPycnometerWater = "%.2f".format(Locale.US, massPycWater_T),
                    temperature = "%.1f".format(Locale.US, temp)
                ),
                descriptionResId = R.string.example_desc_gs_fine
            )
        }

        // إنشاء مثال للركام الخشن
        fun generateCoarse(): ExampleGsCoarseData {
            val random = Random.Default
            val massDry = random.nextDouble(2000.0, 3000.0) // A
            val absorptionPercent = random.nextDouble(0.5, 2.0)
            val gs_apparent_target = random.nextDouble(2.60, 2.70)
            val massSSD = massDry * (1 + absorptionPercent / 100.0) // B
            val expected_C = massDry - (massDry / gs_apparent_target)
            val massSubmerged = expected_C + random.nextDouble(-0.5, 0.5)
            return ExampleGsCoarseData(
                data = GsCoarseSoilData(
                    massDry = "%.1f".format(Locale.US, massDry),
                    massSSD = "%.1f".format(Locale.US, massSSD),
                    massSubmerged = "%.1f".format(Locale.US, massSubmerged)
                ),
                descriptionResId = R.string.example_desc_gs_coarse
            )
        }
    }

    // --- منطق اختبار الكثافة الحقلية (Sand Cone) ---
    object SandConeCalculator {
        // حساب نتائج اختبار المخروط الرملي (AASHTO T 191)
        fun calculate(
            calibrationData: SandConeCalibrationData,
            fieldData: SandConeFieldData,
            proctorMDD: Double?
        ): SandConeResult? {
            val sandDensity = calibrationData.sandDensity.toDoubleOrNull()
            val coneWeight = calibrationData.coneWeight.toDoubleOrNull()
            val initialWeight = fieldData.initialWeight.toDoubleOrNull()
            val finalWeight = fieldData.finalWeight.toDoubleOrNull()
            val wetSoilWeight = fieldData.wetSoilWeight.toDoubleOrNull()
            val moistureContent = fieldData.moistureContent.toDoubleOrNull()
            val requiredCompaction = fieldData.requiredCompaction.toDoubleOrNull() ?: 95.0
            if (sandDensity == null || sandDensity <= 0.0 || coneWeight == null || coneWeight < 0.0 ||
                initialWeight == null || finalWeight == null || initialWeight <= finalWeight ||
                wetSoilWeight == null || wetSoilWeight <= 0.0 || moistureContent == null || moistureContent < 0.0
            ) {
                return null
            }
            val sandUsed = initialWeight - finalWeight
            val sandInHole = sandUsed - coneWeight
            if (sandInHole <= 0) return null
            val holeVolume = sandInHole / sandDensity
            if (holeVolume <= 0) return null
            val wetDensity = wetSoilWeight / holeVolume
            val dryDensity = wetDensity / (1 + moistureContent / 100.0)
            val compactionPercentage = proctorMDD?.let { mdd ->
                if (mdd <= 0.0) null else (dryDensity / mdd) * 100.0
            }
            return SandConeResult(
                sandInHoleWeight = sandInHole,
                holeVolume = holeVolume,
                wetDensity = wetDensity,
                dryDensity = dryDensity,
                proctorMDD = proctorMDD,
                compactionPercentage = compactionPercentage,
                requiredCompaction = requiredCompaction // (إصلاح) تم وضع @Ignore على هذا الحقل، القيمة هنا صحيحة للحساب
            )
        }
    }

    // إنشاء بيانات مثال لاختبار المخروط الرملي
    object SandConeExampleDataGenerator {
        fun generate(): ExampleSandConeData {
            val random = Random.Default
            val calib = SandConeCalibrationData(
                sandDensity = "1.45",
                coneWeight = String.format(
                    Locale.US,
                    "%.1f",
                    1500.0 + random.nextDouble(-50.0, 50.0)
                )
            )
            val mdd = 2.10
            val omc = 10.0
            val targetCompaction = 97.0
            val dryDensity = mdd * (targetCompaction / 100.0) + random.nextDouble(-0.01, 0.01)
            val moisture = omc + random.nextDouble(-1.0, 1.0)
            val wetDensity = dryDensity * (1 + moisture / 100.0)
            val holeVolume = 2000.0 + random.nextDouble(-100.0, 100.0)
            val wetSoilWeight = wetDensity * holeVolume
            val sandInHole = holeVolume * calib.sandDensity.toDouble()
            val sandUsed = sandInHole + calib.coneWeight.toDouble()
            val initialWeight = 7000.0
            val finalWeight = initialWeight - sandUsed
            val field = SandConeFieldData(
                initialWeight = String.format(Locale.US, "%.1f", initialWeight),
                finalWeight = String.format(Locale.US, "%.1f", finalWeight),
                wetSoilWeight = String.format(Locale.US, "%.1f", wetSoilWeight),
                moistureContent = String.format(Locale.US, "%.1f", moisture),
                requiredCompaction = "95.0"
            )
            return ExampleSandConeData(
                calibrationData = calib,
                fieldTestData = field,
                descriptionResId = R.string.example_desc_sand_cone
            )
        }
    }

    // --- منطق جودة الركام (Aggregate Quality) ---
    object AggregateQualityCalculator {
        // حساب نتائج اختبار لوس أنجلوس للتآكل (ASTM C131 / C535)
        fun calculateLAAbrasion(data: LAAbrasionData): LAAbrasionResult? {
            val initial = data.initialWeight.toDoubleOrNull()
            val final = data.finalWeight.toDoubleOrNull()
            if (initial == null || final == null || initial <= 0.0 || final < 0.0 || initial < final) return null
            val lossWeight = initial - final
            val percentLoss = (lossWeight / initial) * 100.0
            return LAAbrasionResult(lossWeight, percentLoss)
        }

        // حساب شكل الحبيبات (ASTM D4791)
        fun calculateParticleShape(data: ParticleShapeData): ParticleShapeResult? {
            val initial = data.initialWeight.toDoubleOrNull()
            val exceeding = data.weightExceedingRatio.toDoubleOrNull()
            if (initial == null || exceeding == null || initial <= 0.0 || exceeding < 0.0 || initial < exceeding) {
                return null
            }
            val percentExceeding = (exceeding / initial) * 100.0
            return ParticleShapeResult(percentExceedingRatio = percentExceeding)
        }

        // حساب اختبار الأصالة (AASHTO T 104)
        fun calculateSoundness(data: SoundnessData): SoundnessTestResult? {
            val individualLosses = mutableListOf<Double>()
            var totalInitialWeight = 0.0
            var totalWeightedLoss = 0.0
            data.fractions.forEach { fraction ->
                val initial = fraction.initialWeight.toDoubleOrNull()
                val final = fraction.finalWeight.toDoubleOrNull()
                if (initial != null && final != null && initial > 0 && final >= 0 && initial >= final) {
                    val percentLoss = ((initial - final) / initial) * 100.0
                    individualLosses.add(percentLoss)
                    // حساب مبسط يفترض أن الأوزان المدخلة هي النسب الوزنية الفعلية
                    totalInitialWeight += initial
                    totalWeightedLoss += percentLoss * initial
                } else if (initial != null || final != null) {
                    // إذا كان أحد الحقول ممتلئًا والآخر فارغًا، أو الأرقام غير صالحة، فقم بإرجاع خطأ
                    if (initial == null && final == null) {
                        // كلاهما فارغ، لا بأس، تخطى
                    } else {
                        return null // بيانات غير كاملة أو غير صالحة
                    }
                }
            }
            if (totalInitialWeight == 0.0) {
                // تحقق مما إذا كانت جميع الحقول فارغة (وهذا صالح، يعني 0 خسارة)
                // ولكن إذا لم تكن فارغة وأدت إلى 0، فهذا خطأ
                if (data.fractions.all { it.initialWeight.isBlank() && it.finalWeight.isBlank() }) {
                    return SoundnessTestResult(
                        individualLosses = emptyList(),
                        weightedAverageLoss = 0.0
                    )
                }
                return null // خطأ إذا كانت الأوزان صفرية ولكن الحقول ليست فارغة
            }
            val finalWeightedLoss = totalWeightedLoss / totalInitialWeight
            return SoundnessTestResult(
                individualLosses = individualLosses,
                weightedAverageLoss = finalWeightedLoss
            )
        }

        // حساب الكتل الطينية (ASTM C 142)
        fun calculateClayLumps(data: ClayLumpsData): ClayLumpsResult? {
            val initial = data.initialWeight.toDoubleOrNull()
            val final = data.finalWeight.toDoubleOrNull()
            if (initial == null || final == null || initial <= 0.0 || final < 0.0 || initial < final) return null
            val lossWeight = initial - final
            val percentLoss = (lossWeight / initial) * 100.0
            return ClayLumpsResult(lossWeight, percentLoss)
        }

        // حساب المكافئ الرملي (ASTM D 2419)
        fun calculateSandEquivalent(data: SandEquivalentData): SandEquivalentResult? {
            if (data.readings.isEmpty() || data.readings.all { it.clayReading.isBlank() || it.sandReading.isBlank() }) {
                return null // لا توجد قراءات
            }
            val results = mutableListOf<Double>()
            for (reading in data.readings) {
                val clay = reading.clayReading.toDoubleOrNull()
                val sand = reading.sandReading.toDoubleOrNull()
                if (clay == null && sand == null) continue // تخطى القراءة الفارغة
                if (clay == null || sand == null || clay <= 0.0 || sand < 0.0 || sand > clay) {
                    return null // خطأ في إحدى القراءات
                }
                results.add((sand / clay) * 100.0)
            }
            if (results.isEmpty()) return null // لم يتم العثور على قراءات صالحة
            val average = results.average()
            return SandEquivalentResult(
                individualResults = results,
                averageResult = average
            )
        }
    }

    // --- مولدات بيانات أمثلة لاختبارات جودة الركام ---
    object LAAbrasionExampleDataGenerator {
        fun generate(): LAAbrasionData {
            val random = Random.Default
            val initial = 5000.0 + random.nextDouble(-10.0, 10.0)
            val lossPercent = random.nextDouble(20.0, 35.0)
            val loss = initial * (lossPercent / 100.0)
            val final = initial - loss
            return LAAbrasionData(
                grading = listOf("A", "B", "C", "D").random(random),
                initialWeight = "%.1f".format(Locale.US, initial),
                finalWeight = "%.1f".format(Locale.US, final),
                specLimit = "40"
            )
        }
    }

    object ParticleShapeExampleDataGenerator {
        fun generate(): ExampleParticleShapeData {
            val random = Random.Default
            val initial = 2000.0 + random.nextDouble(-10.0, 10.0)
            val exceedingPercent = random.nextDouble(5.0, 15.0)
            val exceedingWeight = initial * (exceedingPercent / 100.0)
            val particleData = ParticleShapeData(
                initialWeight = "%.1f".format(Locale.US, initial),
                ratio = listOf("3:1", "5:1").random(random),
                particleType = ParticleShapeType.values().random(random),
                weightExceedingRatio = "%.1f".format(Locale.US, exceedingWeight),
                specLimit = "15"
            )
            return ExampleParticleShapeData(
                data = particleData,
                descriptionResId = R.string.example_desc_particle_shape
            )
        }
    }

    object SoundnessExampleDataGenerator {
        fun generate(): SoundnessData {
            val random = Random.Default
            val fractions = SoundnessData.standardFractions().map {
                val initial = random.nextDouble(300.0, 1000.0)
                val loss = initial * random.nextDouble(0.02, 0.08)
                val final = initial - loss
                it.copy(
                    initialWeight = "%.1f".format(Locale.US, initial),
                    finalWeight = "%.1f".format(Locale.US, final)
                )
            }
            return SoundnessData(
                solutionType = SoundnessSolutionType.SODIUM_SULFATE,
                specLimit = "12",
                fractions = fractions
            )
        }
    }

    object ClayLumpsExampleDataGenerator {
        fun generate(): ClayLumpsData {
            val random = Random.Default
            val initial = 2500.0 + random.nextDouble(-10.0, 10.0)
            val lossPercent = random.nextDouble(0.5, 2.0)
            val loss = initial * (lossPercent / 100.0)
            val final = initial - loss
            return ClayLumpsData(
                initialWeight = "%.1f".format(Locale.US, initial),
                finalWeight = "%.1f".format(Locale.US, final),
                specLimit = "1.0"
            )
        }
    }

    object SandEquivalentExampleDataGenerator {
        fun generate(): SandEquivalentData {
            val random = Random.Default
            val readings = (1..3).map {
                val clay = random.nextDouble(8.0, 10.0)
                val sand = clay * (random.nextDouble(0.40, 0.50)) // SE 40-50%
                SandEquivalentReading(
                    id = it,
                    clayReading = "%.1f".format(Locale.US, clay),
                    sandReading = "%.1f".format(Locale.US, sand)
                )
            }
            return SandEquivalentData(
                readings = readings,
                specLimit = "35"
            )
        }
    }


    // --- (إضافة) منطق حساب معامل المرونة ---
    object ResilientModulusCalculator {

        /**
         * الدالة الرئيسية لحساب معامل المرونة (Mr) ومعاملات نموذج K-Theta.
         */
        fun calculate(
            sequences: List<ModulusTestPoint>,
            sampleHeightMm: Double,
            sampleDiameterMm: Double
        ): ResilientModulusResult? {

            // 1. حساب مساحة المقطع (Area)
            val area_mm2 = (Math.PI / 4.0) * sampleDiameterMm.pow(2)
            if (area_mm2 <= 0 || sampleHeightMm <= 0) return null

            // 2. حساب Mr لكل نقطة صالحة
            val calculatedPoints = sequences.mapNotNull { point ->
                val deformation_m = point.resilientDeformation_mm.toDoubleOrNull()?.div(1000.0)
                if (deformation_m == null || deformation_m <= 0.0) return@mapNotNull null

                // الإجهادات (من kPa إلى Pa)
                val cyclicStress_Pa = point.cyclicStress * 1000.0
                val confiningStress_Pa = point.confiningStress * 1000.0

                // حسابات هندسية
                val load_N = cyclicStress_Pa * (area_mm2 / 1_000_000.0) // P_cyclic
                val resilientStrain = deformation_m / (sampleHeightMm / 1000.0) // ε_r

                if (resilientStrain <= 0.0) return@mapNotNull null

                val mr_Pa = cyclicStress_Pa / resilientStrain
                val mr_MPa = mr_Pa / 1_000_000.0 // التحويل إلى MPa

                val bulkStress_kPa = (3 * confiningStress_Pa + cyclicStress_Pa) / 1000.0 // (Theta)

                if (bulkStress_kPa <= 0.0) return@mapNotNull null

                CalculatedMrPoint(
                    bulkStress_kPa = bulkStress_kPa,
                    mr_MPa = mr_MPa
                )
            }

            if (calculatedPoints.size < 5) return null // نحتاج عدد كافي من النقاط للانحدار

            // 3. إجراء انحدار خطي (Log-Log)
            // Log(Mr) = Log(K1) + K2 * Log(Theta)
            // Y = A + B * X
            // Y = Log(Mr), X = Log(Theta), A = Log(K1), B = K2

            val logPoints =
                calculatedPoints.map { Pair(log10(it.bulkStress_kPa), log10(it.mr_MPa)) }

            val n = logPoints.size.toDouble()
            val sumX = logPoints.sumOf { it.first }
            val sumY = logPoints.sumOf { it.second }
            val sumXY = logPoints.sumOf { it.first * it.second }
            val sumX2 = logPoints.sumOf { it.first.pow(2) }
            val sumY2 = logPoints.sumOf { it.second.pow(2) }

            val denominator = (n * sumX2 - sumX.pow(2))
            if (abs(denominator) < 1e-9) return null // تجنب القسمة على صفر

            val k2 = (n * sumXY - sumX * sumY) / denominator // K2 (Slope B)
            val logK1 = (sumY - k2 * sumX) / n // Log(K1) (Intercept A)

            val k1 = 10.0.pow(logK1) // K1

            // 4. حساب R² (معامل التحديد)
            val ssr = logPoints.sumOf { (x, y) -> (y - (logK1 + k2 * x)).pow(2) }
            val sst = sumY2 - (sumY.pow(2) / n)
            val rSquared = if (sst <= 0.0) 1.0 else (1.0 - (ssr / sst))

            return ResilientModulusResult(
                k1 = k1,
                k2 = k2,
                rSquared = rSquared,
                calculatedPoints = calculatedPoints
            )
        }
    }

    // --- (إضافة) مولد بيانات مثال لمعامل المرونة ---
    object ResilientModulusExampleDataGenerator {

        // 🟢 التصحيح: إضافة الدالة المساعدة المفقودة
        fun getStandardSequences(type: ModulusTestType): List<ModulusTestPoint> {
            return if (type == ModulusTestType.SUBGRADE) {
                // تسلسل التربة الناعمة (15 تسلسل)
                listOf(
                    ModulusTestPoint(1, 20.7, 13.8),
                    ModulusTestPoint(2, 20.7, 27.6),
                    ModulusTestPoint(3, 20.7, 41.4),
                    ModulusTestPoint(4, 20.7, 55.2),
                    ModulusTestPoint(5, 20.7, 69.0),
                    ModulusTestPoint(6, 13.8, 13.8),
                    ModulusTestPoint(7, 13.8, 27.6),
                    ModulusTestPoint(8, 13.8, 41.4),
                    ModulusTestPoint(9, 13.8, 55.2),
                    ModulusTestPoint(10, 13.8, 69.0),
                    ModulusTestPoint(11, 6.9, 13.8),
                    ModulusTestPoint(12, 6.9, 27.6),
                    ModulusTestPoint(13, 6.9, 41.4),
                    ModulusTestPoint(14, 6.9, 55.2),
                    ModulusTestPoint(15, 6.9, 69.0)
                )
            } else {
                // تسلسل مواد الأساس/تحت الأساس (30 تسلسل، هذا مثال مختصر)
                listOf(
                    ModulusTestPoint(1, 20.7, 20.7),
                    ModulusTestPoint(2, 34.5, 34.5),
                    ModulusTestPoint(3, 69.0, 69.0),
                    ModulusTestPoint(4, 103.4, 103.4),
                    ModulusTestPoint(5, 137.9, 137.9),
                    ModulusTestPoint(6, 20.7, 41.4),
                    ModulusTestPoint(7, 34.5, 69.0),
                    ModulusTestPoint(8, 69.0, 137.9),
                    ModulusTestPoint(9, 103.4, 206.8),
                    ModulusTestPoint(10, 137.9, 275.8),
                    ModulusTestPoint(11, 20.7, 62.1),
                    ModulusTestPoint(12, 34.5, 103.4),
                    ModulusTestPoint(13, 69.0, 206.8),
                    ModulusTestPoint(14, 103.4, 310.3),
                    ModulusTestPoint(15, 137.9, 413.7)
                    // ... (AASHTO T-307 يكمل حتى 30)
                )
            }
        }

        fun generate(type: ModulusTestType): List<ModulusTestPoint> {
            val random = Random.Default
            // معاملات K-Theta واقعية (مثال لتربة CL-ML)
            val k1 = 150.0 + random.nextDouble(-20.0, 20.0) // (MPa)
            val k2 = 0.6 + random.nextDouble(-0.05, 0.05)

            // 🟢 التصحيح: استدعاء الدالة المساعدة
            val sequences = getStandardSequences(type)

            return sequences.map {
                // حساب الإجهاد الكلي (Theta)
                val bulkStress_kPa = (3 * it.confiningStress + it.cyclicStress)
                if (bulkStress_kPa <= 0) return@map it // تجنب Log(0)

                // حساب Mr المستهدف (MPa)
                val targetMr_MPa = k1 * (bulkStress_kPa.pow(k2))

                // حساب التشوه (deformation) بالمليمتر
                val sampleHeight_mm = 152.4 // 6 inches
                val sampleDiameter_mm = 71.1 // 2.8 inches
                val area_mm2 = (Math.PI / 4.0) * sampleDiameter_mm.pow(2)

                val cyclicStress_Pa = it.cyclicStress * 1000.0
                val mr_Pa = targetMr_MPa * 1_000_000.0 // 🟢 التصحيح: استخدام .0

                val resilientStrain = cyclicStress_Pa / mr_Pa
                val deformation_m =
                    resilientStrain * (sampleHeight_mm / 1000.0) // 🟢 التصحيح: استخدام .0
                val deformation_mm = deformation_m * 1000.0 // 🟢 التصحيح: استخدام .0

                // إضافة تشويش بسيط
                val noise = deformation_mm * random.nextDouble(-0.03, 0.03)
                val finalDeformation = deformation_mm + noise

                it.copy(
                    resilientDeformation_mm = String.format(
                        Locale.US,
                        "%.5f",
                        finalDeformation
                    )
                )
            }
        }
    }

    // --- (إضافة جديدة) منطق حساب تصحيح الحجم الزائد (ASTM D4718) ---
    object OversizeCorrectionCalculator {
        /**
         * حساب الكثافة الجافة المصححة ومحتوى الماء المصحح
         * بناءً على بيانات بروكتور للجزء الناعم وخصائص الجزء الخشن.
         * (Practice B of ASTM D4718)
         */
        fun calculate(data: OversizeCorrectionData): OversizeCorrectionResult? {
            val pf = data.percentFine.toDoubleOrNull()
            val gamma_df = data.fineDryDensity.toDoubleOrNull()
            val wf = data.fineWaterContent.toDoubleOrNull()
            val gs_c = data.coarseSpecGravity.toDoubleOrNull()
            val wc = data.coarseWaterContent.toDoubleOrNull()
            val gamma_w = data.unitWeightWater.toDoubleOrNull()

            // التحقق من أن جميع المدخلات صالحة
            if (pf == null || gamma_df == null || wf == null || gs_c == null || wc == null || gamma_w == null) return null
            if (pf < 0 || pf > 100 || gamma_df <= 0 || gs_c <= 0 || gamma_w <= 0) return null

            // تحويل النسب المئوية إلى أرقام عشرية
            val pf_dec = pf / 100.0
            val pc_dec = 1.0 - pf_dec
            val wf_dec = wf / 100.0
            val wc_dec = wc / 100.0

            // حساب الوزن النوعي للجزء الخشن (γc)
            val gamma_c = gs_c * gamma_w

            // حساب الكثافة الجافة الكلية المصححة (γd,T)
            // (ASTM D4718 - Equation 5)
            val correctedDryDensity = (gamma_df * gamma_c) / (pf_dec * gamma_c + pc_dec * gamma_df)
            // أو الصيغة المكافئة:
            // val correctedDryDensity = 1.0 / ( (pf_dec / gamma_df) + (pc_dec / gamma_c) )

            // حساب محتوى الماء الكلي المصحح (wT)
            // (ASTM D4718 - Equation 2)
            val correctedWaterContent_dec = (pf_dec * wf_dec) + (pc_dec * wc_dec)
            val correctedWaterContent_perc = correctedWaterContent_dec * 100.0

            return OversizeCorrectionResult(
                percentFine = pf_dec,
                percentCoarse = pc_dec,
                correctedDryDensity = correctedDryDensity,
                correctedWaterContent = correctedWaterContent_perc
            )
        }
    }
// --- (نهاية الإضافة) ---

// --- (إضافة جديدة) حساب القص المباشر (Direct Shear) ---

    // (دالة مدمجة في object SoilLogic الرئيسي)
    fun calculateDirectShear(data: DirectShearData): DirectShearResult? {
        val validSpecimens = data.specimens.mapNotNull {
            val normal = it.normalStress.toFloatOrNull()
            val peak = it.peakShearStress.toFloatOrNull()
            val residual = it.residualShearStress.toFloatOrNull()
            if (normal != null && peak != null) {
                Triple(normal, peak, residual)
            } else {
                null
            }
        }.filter { it.first > 0 && it.second > 0 } // تجاهل النقاط غير الصالحة

        if (validSpecimens.size < 2) return null // نحتاج نقطتين على الأقل

        // 1. حساب انحدار خط مور كولوم للـ Peak
        val peakPoints = validSpecimens.map { FloatPair(it.first, it.second) }
        val peakRegression = simpleLinearRegression(peakPoints)
        val peakCohesion = peakRegression.intercept.coerceAtLeast(0f)
        val peakFrictionAngle = atan(peakRegression.slope).toDegrees()

        var residualCohesion: Float? = null
        var residualFrictionAngle: Float? = null
        var residualRegressionPoints: List<FloatPair>? = null

        // 2. حساب انحدار خط مور كولوم للـ Residual (إذا توفرت)
        val validResidualSpecimens = validSpecimens.filter { it.third != null && it.third!! > 0 }
        if (validResidualSpecimens.size >= 2) {
            val residualPoints = validResidualSpecimens.map { FloatPair(it.first, it.third!!) }
            val residualRegression = simpleLinearRegression(residualPoints)
            residualCohesion = residualRegression.intercept.coerceAtLeast(0f)
            residualFrictionAngle = atan(residualRegression.slope).toDegrees()
            residualRegressionPoints = generateRegressionLine(residualPoints, residualRegression)
        }

        return DirectShearResult(
            peakCohesion = peakCohesion,
            peakFrictionAngle = peakFrictionAngle,
            peakRegressionPoints = generateRegressionLine(peakPoints, peakRegression),
            residualCohesion = residualCohesion,
            residualFrictionAngle = residualFrictionAngle,
            residualRegressionPoints = residualRegressionPoints
        )
    }

    // (دالة مدمجة في object SoilLogic الرئيسي)
    fun calculateUnconfinedTest(data: UnconfinedTestData): UnconfinedTestResult? {
        val diameter = data.sampleDiameter.toDoubleOrNull()?.div(1000.0) // to meters
        val height = data.sampleHeight.toDoubleOrNull()?.div(1000.0) // to meters
        val peakLoad = data.peakLoad.toDoubleOrNull() // Newtons
        val strainPercent = data.strainAtFailure.toDoubleOrNull() // %

        if (diameter == null || height == null || peakLoad == null || strainPercent == null) {
            return null
        }

        val strainDecimal = strainPercent / 100.0
        val initialArea = PI * (diameter / 2.0).pow(2) // A0
        val correctedArea = initialArea / (1.0 - strainDecimal) // Ac
        val unconfinedStrength = (peakLoad / correctedArea) / 1000.0 // Qu in kPa
        val shearStrength = unconfinedStrength / 2.0 // Su = Qu / 2

        return UnconfinedTestResult(
            sampleArea = initialArea,
            strainAtFailure = strainDecimal,
            correctedArea = correctedArea,
            unconfinedCompressiveStrength = unconfinedStrength,
            shearStrength = shearStrength
        )
    }

    // (دالة مدمجة في object SoilLogic الرئيسي)
    fun calculateTriaxialTest(data: TriaxialTestData): TriaxialTestResult? {
        val validSpecimens = data.specimens.mapNotNull {
            val s3 = it.confiningStress.toFloatOrNull() // Sigma 3
            val ds = it.deviatorStress.toFloatOrNull()  // Delta Sigma
            if (s3 != null && ds != null) {
                val s1 = s3 + ds // Sigma 1
                // x = (s1 + s3) / 2
                val x = (s1 + s3) / 2.0f
                // y = (s1 - s3) / 2
                val y = (s1 - s3) / 2.0f
                FloatPair(x, y)
            } else {
                null
            }
        }.filter { it.mc > 0 && it.dd > 0 } // (mc=x, dd=y)

        if (validSpecimens.size < 2) return null // نحتاج نقطتين على الأقل

        val regression = simpleLinearRegression(validSpecimens)
        val intercept = regression.intercept // a
        val slope = regression.slope       // tan(alpha)

        // c = a / cos(phi)
        // sin(phi) = tan(alpha)
        // phi = asin(tan(alpha))
        val frictionAngle = asin(slope).toDegrees()
        val cohesion = intercept / cos(frictionAngle.toRadians())

        return TriaxialTestResult(
            cohesion = cohesion.coerceAtLeast(0f),
            frictionAngle = frictionAngle.coerceAtLeast(0f),
            regressionPoints = generateRegressionLine(validSpecimens, regression)
        )
    }

    // (دالة مدمجة في object SoilLogic الرئيسي)
    fun calculateConsolidation(data: ConsolidationData): ConsolidationResult? {
        val h = data.sampleHeight.toDoubleOrNull()?.div(1000.0) // m
        val d = data.sampleDiameter.toDoubleOrNull()?.div(1000.0) // m
        val gs = data.specificGravity.toDoubleOrNull()
        val w_initial = data.initialMoisture.toDoubleOrNull()?.div(100.0)
        val w_final = data.finalMoisture.toDoubleOrNull()?.div(100.0)

        if (h == null || d == null || gs == null || w_initial == null || w_final == null) return null
        if (h <= 0 || d <= 0 || gs <= 0 || w_initial <= 0 || w_final <= 0) return null

        // حسابات العينة الأولية
        // نفترض أن العينة مشبعة في البداية (S=1)
        val e0 = w_initial * gs
        val hs = h / (1 + e0) // ارتفاع المواد الصلبة (ثابت)

        val points = mutableListOf<FloatPair>() // (log(P), e)

        data.readings.forEach {
            val pressure = it.pressure.toDoubleOrNull()
            val dialReading = it.finalDialReading.toDoubleOrNull()?.div(1000.0) // to m

            if (pressure != null && pressure > 0 && dialReading != null && dialReading >= 0) {
                val currentHeight = h - dialReading
                if (currentHeight < hs) return@forEach // قراءة غير منطقية (أقل من ارتفاع المواد الصلبة)
                val currentVoidRatio = (currentHeight - hs) / hs
                points.add(FloatPair(log10(pressure).toFloat(), currentVoidRatio.toFloat()))
            }
        }

        if (points.size < 4) return null // نحتاج نقاط كافية

        // 🟢 (تصحيح) تقسيم النقاط بشكل أفضل
        // Cr (أول نقطتين)
        // Cc (آخر نقطتين)
        val recompressionPoints = points.take(2)
        val virginCurvePoints = points.takeLast(2)

        if (recompressionPoints.size < 2 || virginCurvePoints.size < 2) return null

        val crRegression = simpleLinearRegression(recompressionPoints)
        val ccRegression = simpleLinearRegression(virginCurvePoints)

        val actualCrSlope = crRegression.slope
        val actualCcSlope = ccRegression.slope

        // 🟢 (تصحيح) حساب Pc
        // Pc هي نقطة التقاطع بين الخطين
        val b_cr = recompressionPoints.first().dd - actualCrSlope * recompressionPoints.first().mc
        val b_cc = virginCurvePoints.first().dd - actualCcSlope * virginCurvePoints.first().mc

        val denominator = actualCrSlope - actualCcSlope
        if (abs(denominator) < 1e-9) {
            // الخطوط متوازية، لا يمكن حساب Pc
            return ConsolidationResult(
                initialVoidRatio = e0,
                compressionIndex = actualCcSlope.absoluteValue.toDouble(),
                recompressionIndex = actualCrSlope.absoluteValue.toDouble(),
                preconsolidationPressure = 0.0, // لا يمكن حسابه
                logPressureVoidRatioPoints = points
            )
        }

        val logPc = (b_cc - b_cr) / denominator
        val pc = 10.0.pow(logPc.toDouble())

        return ConsolidationResult(
            initialVoidRatio = e0,
            compressionIndex = actualCcSlope.absoluteValue.toDouble(),
            recompressionIndex = actualCrSlope.absoluteValue.toDouble(),
            preconsolidationPressure = if (pc.isFinite()) pc else 0.0,
            logPressureVoidRatioPoints = points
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

}