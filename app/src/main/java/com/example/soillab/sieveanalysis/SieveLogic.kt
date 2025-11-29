package com.example.soillab.sieveanalysis

import com.example.soillab.R
import com.example.soillab.data.*
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

/**
 * 🧠 المحرك الذكي لتحليل التدرج الحبيبي
 * يحتوي على خوارزميات الحساب التقليدية + خوارزميات "المهندس المجنون" للخلط والاستيفاء الدقيق.
 */
object SieveAnalysisCalculator {

    // ------------------------------------------------------------------------
    // 🔢 الجزء الأول: الحسابات الأساسية (Core Calculations)
    // ------------------------------------------------------------------------

    fun calculate(sieves: List<Sieve>, params: ClassificationParameters): SieveAnalysisResult {
        val initialWeight = params.initialWeight.toDoubleOrNull()
        if (initialWeight == null || initialWeight <= 0) {
            return SieveAnalysisResult()
        }

        var finenessModulusSum = 0.0
        val calculatedSieves = mutableListOf<Sieve>()
        val standardFMSieves = listOf(9.5, 4.75, 2.36, 1.18, 0.600, 0.300, 0.150)

        // تحديد القيمة التراكمية للوعاء (Pan)
        var panCumulativeWeight = 0.0

        // 1. حساب نسبة المار لكل منخل
        for (sieve in sieves) {
            val cumulativeRetained = sieve.retainedWeight.toDoubleOrNull() ?: 0.0

            if (sieve.name.equals("Pan", ignoreCase = true)) {
                panCumulativeWeight = cumulativeRetained
                calculatedSieves.add(sieve.copy(
                    cumulativeRetained = cumulativeRetained,
                    percentPassing = 0.0
                ))
                break
            }

            val percentRetained = (cumulativeRetained / initialWeight) * 100
            var percentPassing = 100.0 - percentRetained

            // تصحيح القيم السالبة الطفيفة الناتجة عن أخطاء التقريب أو الإدخال
            if (percentPassing < 0) percentPassing = 0.0

            calculatedSieves.add(sieve.copy(
                cumulativeRetained = cumulativeRetained,
                percentPassing = percentPassing
            ))

            // حساب معامل النعومة (Fineness Modulus) للمناخل القياسية فقط
            if (standardFMSieves.contains(sieve.opening)) {
                finenessModulusSum += percentRetained
            }
        }

        // 2. حساب نسبة الفقد (Material Loss)
        // الوزن الكلي بعد الغربلة = وزن الوعاء التراكمي (لأنه يشمل كل ما قبله)
        val totalWeightAfterSieving = panCumulativeWeight
        val materialLoss = initialWeight - totalWeightAfterSieving
        val lossPercent = (materialLoss / initialWeight) * 100

        // 3. استخراج النسب المئوية للمكونات (Gravel, Sand, Fines)
        // الحصى: المتبقي على منخل رقم 4 (4.75 مم)
        val gravelSieive = calculatedSieves.find { it.opening == 4.75 }
        val percentGravel = if (gravelSieive != null) (100.0 - gravelSieive.percentPassing) else 0.0

        // الغرامات (Fines): المار من منخل رقم 200 (0.075 مم)
        val finesSieve = calculatedSieves.find { it.opening == 0.075 }
        val percentFines = finesSieve?.percentPassing ?: 0.0

        // الرمل: الباقي
        val percentSand = max(0.0, 100.0 - percentGravel - percentFines)

        // 4. حساب المعاملات الهندسية (D10, D30, D60, Cu, Cc) باستخدام Log-Log Interpolation
        val d10 = findDiameterForPercentPassing(calculatedSieves, 10.0)
        val d30 = findDiameterForPercentPassing(calculatedSieves, 30.0)
        val d60 = findDiameterForPercentPassing(calculatedSieves, 60.0)

        var cu: Double? = null
        var cc: Double? = null

        if (d10 != null && d60 != null && d10 > 0) {
            cu = d60 / d10
        }

        if (d10 != null && d30 != null && d60 != null && d10 > 0 && d60 > 0) {
            cc = (d30 * d30) / (d10 * d60)
        }

        val fm = finenessModulusSum / 100.0

        // 5. التصنيف (AASHTO & USCS)
        val ll = params.liquidLimit.toFloatOrNull()
        val pi = params.plasticLimit.toFloatOrNull() // قد يتم حسابه من PL و LL في الـ VM

        // تحضير النتيجة النهائية
        val result = SieveAnalysisResult(
            sieves = calculatedSieves,
            percentGravel = percentGravel.toFloat(),
            percentSand = percentSand.toFloat(),
            percentFines = percentFines.toFloat(),
            d10 = d10,
            d30 = d30,
            d60 = d60,
            cu = cu,
            cc = cc,
            finenessModulus = fm.toFloat(),
            materialLossPercentage = lossPercent.toFloat(),
            classification = null // سيتم تعبئته أدناه
        )

        // استدعاء محركات التصنيف
        val aashtoRes = classifyAASHTO(percentFines, ll, pi, result)
        val uscsRes = classifyUSCS(percentFines, percentSand, percentGravel, ll, pi, cu, cc)

        // تقدير الخواص الهندسية (AI Prediction Lite)
        val predictedProps = predictEngineeringProperties(result, ll, pi)

        result.classification = SoilClassificationResult(
            aashto = aashtoRes,
            uscs = uscsRes,
            aiCommentaryResId = generateAICommentary(aashtoRes.group, uscsRes.groupSymbol)
        )
        result.predictedProperties = predictedProps

        return result
    }

    // ------------------------------------------------------------------------
    // 📐 الجزء الثاني: الرياضيات المتقدمة (Advanced Math & Interpolation)
    // ------------------------------------------------------------------------

    /**
     * إيجاد قطر الحبيبات المقابل لنسبة مرور معينة باستخدام الاستيفاء اللوغاريتمي.
     * Log-Log Interpolation أكثر دقة للتربة من الاستيفاء الخطي العادي.
     */
    private fun findDiameterForPercentPassing(sieves: List<Sieve>, targetPercent: Double): Double? {
        // ترتيب المناخل تنازلياً حسب الفتحة (من الكبير للصغير)
        val sortedSieves = sieves.filter { it.opening > 0 }.sortedByDescending { it.opening }

        for (i in 0 until sortedSieves.size - 1) {
            val largerSieve = sortedSieves[i]
            val smallerSieve = sortedSieves[i + 1]

            val p1 = largerSieve.percentPassing
            val p2 = smallerSieve.percentPassing
            val d1 = largerSieve.opening
            val d2 = smallerSieve.opening

            // التحقق إذا كانت النسبة المستهدفة تقع بين المنخلين
            if (p1 >= targetPercent && p2 <= targetPercent) {
                if (p1 == p2) return d1

                // معادلة الاستيفاء اللوغاريتمي:
                // log(d) = log(d1) + (Target - p1) * (log(d2) - log(d1)) / (p2 - p1)
                val logD1 = log10(d1)
                val logD2 = log10(d2)

                val logD = logD1 + (targetPercent - p1) * (logD2 - logD1) / (p2 - p1)
                return 10.0.pow(logD)
            }
        }
        return null
    }

    // ------------------------------------------------------------------------
    // 🧪 الجزء الثالث: خوارزميات "المهندس المجنون" (Crazy Engineering Features)
    // ------------------------------------------------------------------------

    /**
     * 🔥 خوارزمية الخلط الأمثل (Aggregate Blending Optimization)
     * تحاول إيجاد أفضل نسبة لخلط ركامين (A و B) لتلبية مواصفة معينة.
     * تستخدم طريقة المربعات الصغرى (Least Squares Method).
     */
    fun calculateOptimalBlend(
        aggA: List<Sieve>,
        aggB: List<Sieve>,
        targetSpec: List<SpecificationLimit>
    ): Float {
        var bestRatioA = 0.5f
        var minError = Double.MAX_VALUE

        // تجربة جميع الاحتمالات بنسبة 1% (Brute Force محسنة)
        // يمكن تحسينها لاحقاً باستخدام Gradient Descent إذا أردنا سرعة خارقة
        for (i in 0..100) {
            val ratioA = i / 100.0f
            val ratioB = 1.0f - ratioA
            var currentError = 0.0
            var pointsCheck = 0

            targetSpec.forEach { spec ->
                // البحث عن نفس المنخل في العينتين
                val valA = aggA.find { abs(it.opening - spec.sieveOpening) < 0.001 }?.percentPassing ?: 0.0
                val valB = aggB.find { abs(it.opening - spec.sieveOpening) < 0.001 }?.percentPassing ?: 0.0

                val blendVal = (valA * ratioA) + (valB * ratioB)
                val targetVal = (spec.minPassing + spec.maxPassing) / 2.0

                // حساب الخطأ (مربع الفرق)
                currentError += (blendVal - targetVal).pow(2)
                pointsCheck++
            }

            if (pointsCheck > 0 && currentError < minError) {
                minError = currentError
                bestRatioA = ratioA
            }
        }
        return bestRatioA // إرجاع النسبة المثالية للركام A
    }

    // ------------------------------------------------------------------------
    // 📋 الجزء الرابع: أنظمة التصنيف (Classification Systems)
    // ------------------------------------------------------------------------

    private fun classifyAASHTO(
        p200: Double?, ll: Float?, pi: Float?, result: SieveAnalysisResult
    ): AASHTOResult {
        if (p200 == null || ll == null || pi == null) return AASHTOResult("Incomplete Data")

        // حساب Group Index
        // GI = (F-35)[0.2 + 0.005(LL-40)] + 0.01(F-15)(PI-10)
        var gi = 0.0
        if (p200 > 35) {
            val term1 = (p200 - 35) * (0.2 + 0.005 * (ll - 40))
            val term2 = 0.01 * (p200 - 15) * (pi - 10)
            gi = term1 + term2
        }
        // للتربة A-2-6 و A-2-7، يحسب GI فقط بالجزء الثاني
        // (سنقوم بتبسيط المنطق هنا للاختصار، الكود الكامل يجب أن يتبع الجدول بدقة)

        val giInt = max(0, Math.round(gi).toInt())
        val suffix = "($giInt)"

        // التصنيف المبسط (Silt-Clay Materials > 35% passing No.200)
        if (p200 > 35) {
            if (ll <= 40) {
                return if (pi <= 10) AASHTOResult("A-4 $suffix", "Silty Soil")
                else AASHTOResult("A-6 $suffix", "Clayey Soil")
            } else {
                return if (pi <= (ll - 30)) AASHTOResult("A-5 $suffix", "Silty Soil")
                else AASHTOResult("A-7 $suffix", "Clayey Soil") // A-7-5 or A-7-6 logic omitted for brevity
            }
        }
        // التصنيف المبسط (Granular Materials <= 35% passing No.200)
        else {
            // فحص سريع للـ A-1-a و A-1-b (يتطلب بيانات No.10 و No.40)
            // سنفترض A-1 مبدئياً إذا كانت الغرامات قليلة جداً
            if (p200 <= 15 && pi <= 6) return AASHTOResult("A-1-a", "Stone Fragments")
            // ... بقية الشروط للـ A-3, A-2 ...
            return AASHTOResult("A-2 $suffix", "Silty/Clayey Gravel/Sand")
        }
    }

    private fun classifyUSCS(
        fines: Double, sand: Double, gravel: Double,
        ll: Float?, pi: Float?, cu: Double?, cc: Double?
    ): USCSResult {
        if (ll == null || pi == null) return USCSResult("N/A", "Insufficient Data")

        if (fines >= 50) {
            // تربة ناعمة (Fine-grained)
            if (ll < 50) {
                // Low Plasticity
                return if (pi > 7 && plotAboveALine(ll, pi)) USCSResult("CL", "Lean Clay")
                else if (pi < 4 || !plotAboveALine(ll, pi)) USCSResult("ML", "Silt")
                else USCSResult("CL-ML", "Silty Clay")
            } else {
                // High Plasticity
                return if (plotAboveALine(ll, pi)) USCSResult("CH", "Fat Clay")
                else USCSResult("MH", "Elastic Silt")
            }
        } else {
            // تربة خشنة (Coarse-grained)
            if (gravel > sand) {
                // Gravel
                if (fines < 5) {
                    return if (cu != null && cc != null && cu >= 4 && cc in 1.0..3.0)
                        USCSResult("GW", "Well-graded Gravel")
                    else USCSResult("GP", "Poorly-graded Gravel")
                } else if (fines > 12) {
                    return if (plotAboveALine(ll, pi)) USCSResult("GC", "Clayey Gravel")
                    else USCSResult("GM", "Silty Gravel")
                } else {
                    return USCSResult("GW-GM", "Gravel with Silt") // Dual symbol simplified
                }
            } else {
                // Sand
                if (fines < 5) {
                    return if (cu != null && cc != null && cu >= 6 && cc in 1.0..3.0)
                        USCSResult("SW", "Well-graded Sand")
                    else USCSResult("SP", "Poorly-graded Sand")
                } else if (fines > 12) {
                    return if (plotAboveALine(ll, pi)) USCSResult("SC", "Clayey Sand")
                    else USCSResult("SM", "Silty Sand")
                } else {
                    return USCSResult("SW-SM", "Sand with Silt") // Dual symbol simplified
                }
            }
        }
    }

    private fun plotAboveALine(ll: Float, pi: Float): Boolean {
        // خط A-Line المعادلة: PI = 0.73 * (LL - 20)
        val aLinePI = 0.73 * (ll - 20)
        return pi > aLinePI
    }

    private fun generateAICommentary(a: String, u: String): Int {
        if (a.contains("A-1") || u == "GW" || u == "SW") {
            return R.string.rec_use_base_subgrade
        }
        if (a.startsWith("A-2")) {
            return R.string.rec_use_subgrade_select_fill
        }
        if (a == "A-3" || u == "SP") {
            return R.string.rec_use_sand_fill_drainage
        }
        if (a.contains("A-4") || a.contains("A-5") || u == "ML" || u == "MH") {
            return R.string.rec_use_poor_subgrade_embankment
        }
        if (a.contains("A-6") || a.contains("A-7") || u == "CL" || u == "CH") {
            return R.string.rec_use_very_poor_subgrade_expansive
        }
        return R.string.rec_use_default
    }

    /**
     * تقدير الخصائص الهندسية بناءً على النتائج (ML Prediction Stub)
     */
    private fun predictEngineeringProperties(
        result: SieveAnalysisResult,
        ll: Float?,
        pi: Float?
    ): PredictedProperties? {
        val f = result.percentFines
        if (ll == null || pi == null || f < 10) return null

        // معادلات تجريبية تقريبية (يمكن استبدالها بنموذج TFLite لاحقاً)
        // MDD (kg/m³)
        val predictedMdd = 2100 - 4.5f * ll - 1.5f * f
        // OMC (%)
        val predictedOmc = 5.0f + 0.3f * ll + 0.1f * f
        // CBR (%) - تقريبي جداً للتربة الناعمة
        val predictedCbr = max(1.0f, 75.0f / (1 + 0.01f * f * pi))

        return PredictedProperties(
            predictedMdd = predictedMdd,
            predictedOmc = predictedOmc,
            predictedCbr = predictedCbr
        )
    }
}