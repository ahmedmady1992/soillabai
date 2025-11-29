package com.example.soillab.cbr


import com.example.soillab.R
import com.example.soillab.data.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.random.Random

// Extension function to convert CBRDataPoint to CbrDataPointEntity
fun CBRDataPoint.toCbrDataPointEntity(testId: String, isCorrected: Boolean = false): CbrDataPointEntity {
    return CbrDataPointEntity(
        testId = testId,
        penetration = this.penetration,
        load = this.load,
        isCorrected = isCorrected
    )
}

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
        val (qualityRatingString, _) = classifyStrength(finalCbr) // _ to ignore colorHex
        val curveInterpretationString = interpretCurveShape(isCorrected, points)
        val mrEstimate = estimateResilientModulus(finalCbr)
        val suEstimate = estimateShearStrength(finalCbr)
        val primaryRecommendationString = generateRecommendations(qualityRatingString)

        // تجميع الرؤى في كائن واحد
        return CBRInsights(
            qualityRating = qualityRatingString,
            curveInterpretation = curveInterpretationString,
            estimatedResilientModulus = mrEstimate,
            estimatedShearStrength = suEstimate,
            primaryRecommendation = primaryRecommendationString
        )
    }

    // تصنيف قوة التربة بناءً على قيمة CBR النهائية
    private fun classifyStrength(cbr: Double): Pair<String, String> { // (Quality String, Color Hex)
        return when {
            cbr < 3 -> Pair("Very Poor", "#D32F2F")
            cbr < 7 -> Pair("Poor", "#FFA000")
            cbr < 20 -> Pair("Fair", "#FBC02D")
            cbr < 50 -> Pair("Good", "#7CB342")
            cbr < 80 -> Pair("Excellent", "#388E3C")
            else -> Pair("Excellent", "#1976D2") // Superior -> Excellent
        }
    }

    // تفسير شكل منحنى CBR
    private fun interpretCurveShape(isCorrected: Boolean, points: List<CBRDataPoint>): String {
        if (isCorrected) {
            return "Concave curve. Correction for surface irregularities was applied (Zero-point adjusted)."
        }
        val lastPoint = points.maxByOrNull { it.penetration }
        if (lastPoint != null && lastPoint.penetration < 7.0) {
            return "Test stopped before 7.5mm penetration. Data may be incomplete for full curve analysis."
        }
        return "Standard convex curve. No correction was necessary."
    }

    // تقدير معامل المرونة (Mr) من CBR (علاقة تجريبية شائعة)
    private fun estimateResilientModulus(cbr: Double): String {
        // Mr (MPa) ≈ 10 * CBR (لـ CBR <= 8)
        // Mr (MPa) ≈ 17.6 * CBR^0.64 (لـ CBR > 8) - (علاقة Heukelom & Klomp)
        val mrMpa = if (cbr <= 8) 10 * cbr else 17.6 * cbr.pow(0.64)
        // Mr (psi) ≈ 1500 * CBR
        val mrPsi = 1500 * cbr

        // إرجاع نص منسق
        return String.format(Locale.US, "%.0f MPa (≈ %.0f psi)", mrMpa, mrPsi)
    }

    // تقدير مقاومة القص غير المصرف (Su) من CBR (للتربة المتماسكة بشكل أساسي)
    private fun estimateShearStrength(cbr: Double): String {
        // Su (kPa) ≈ 25 * CBR (علاقة تقريبية جدًا)
        val suKPa = 25 * cbr
        // إرجاع نص منسق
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
    private fun generateRecommendations(qualityRating: String): String {
        return when (qualityRating) {
            "Very Poor" -> "Very poor subgrade. High frost potential and low strength. Unsuitable for fill without stabilization."
            "Poor" -> "Poor to fair subgrade. High frost potential and low strength. Usable as embankment fill if moisture-controlled."
            "Fair" -> "Good for subgrade or select fill. Check plasticity and frost susceptibility."
            "Good" -> "Excellent material for base, subbase, or engineered fill."
            else -> "Excellent material for base, subbase, or engineered fill." // For "Excellent"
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
        WEAK_CLAY(R.string.example_desc_cbr_soft_clay, 3.0, "soft_surface", 0.05),
        MEDIUM_SAND(R.string.example_desc_cbr_good_subbase, 15.0, "normal", 0.03),
        GOOD_BASE_COURSE(R.string.example_desc_cbr_correction, 80.0, "normal", 0.02)
    }

    // دالة إنشاء بيانات المثال
    fun generate(testId: String): ExampleCBRData { // Add testId parameter
        val profile = SoilProfile.values().random() // اختيار نوع تربة عشوائي

        // نقاط الاختراق القياسية (مم)
        val penetrations = listOf(0.0, 0.625, 1.25, 1.875, 2.5, 3.75, 5.0, 7.5, 10.0, 12.5)
        // الأحمال المرجعية القياسية (kN)
        val refLoad25 = 13.34
        val refLoad50 = 20.01

        // حساب الحمل المستهدف عند 2.5 و 5.0
        val targetLoad2_5 = (profile.targetCBR / 100.0) * refLoad25
        val targetLoad5_0 = max(targetLoad2_5, (profile.targetCBR / 100.0) * refLoad50) // الافتراض أن CBR@5.0 قد يكون أعلى قليلاً

        val cbrDataPoints = mutableListOf<CBRDataPoint>()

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

            cbrDataPoints.add(CBRDataPoint(pen, finalLoad))
        }

        val entities = cbrDataPoints.map { it.toCbrDataPointEntity(testId, isCorrected = (profile.curveType == "soft_surface")) }

        return ExampleCBRData(entities, profile.descriptionResId)
    }
}
