package com.example.soillab.sieveanalysis

// 🟢 استيراد Sieve من نفس الـ Package (وليس من data)
import com.example.soillab.sieveanalysis.Sieve
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

class SieveLogic @Inject constructor() {

    fun calculate(
        originalSieves: List<Sieve>,
        params: ClassificationParameters
    ): SieveCalculationResult {

        val totalSampleWeight = params.getInitialWeightDouble()
        if (totalSampleWeight <= 0.0) return SieveCalculationResult()

        // 1. معالجة الأوزان
        var currentCumulative = 0.0
        var retainedSum = 0.0

        val washLoss = if (params.isWashed) {
            val afterWash = params.dryWeightAfterWash.toDoubleOrNull() ?: totalSampleWeight
            (totalSampleWeight - afterWash).coerceAtLeast(0.0)
        } else 0.0

        // 🟢 تصحيح: استخدام map لإنشاء قائمة Sieve جديدة من النوع الصحيح
        val calculatedSieves = originalSieves.map { sieve ->
            val weight = sieve.getRetainedDouble()

            val cumulativeRetained = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
                weight // في التراكمي، الوزن المدخل هو التراكمي أصلاً
            } else {
                currentCumulative += weight
                currentCumulative
            }

            // إذا كانت طريقة فردية، الوزن المحجوز هو المدخل، وإلا فهو الفرق (سنعتمد التراكمي للحسابات)
            retainedSum = if(params.weighingMethod == WeighingMethod.CUMULATIVE && !sieve.isPan) {
                if(weight > retainedSum) weight else retainedSum // مجرد تتبع لأكبر قيمة (تقريبي)
                weight // في التراكمي نعتمد آخر قراءة للوعاء كمجموع
            } else {
                currentCumulative
            }

            // تصحيح: في التراكمي، آخر منخل (الوعاء) يمثل المجموع الكلي
            // للحساب الدقيق:
            // Cumulative Weight Retained

            val percentRetained = (cumulativeRetained / totalSampleWeight) * 100.0
            val percentPassing = (100.0 - percentRetained).coerceIn(0.0, 100.0)

            // إرجاع نسخة جديدة مع النتائج المحسوبة
            sieve.copy(
                cumulativeRetained = cumulativeRetained,
                percentRetained = percentRetained,
                percentPassing = percentPassing
            )
        }

        // حساب الوزن الكلي المحجوز (عادة قيمة الوعاء أو مجموع الأوزان)
        val totalRetained = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
            calculatedSieves.lastOrNull()?.cumulativeRetained ?: 0.0
        } else {
            calculatedSieves.sumOf { if (it.isPan) 0.0 else it.getRetainedDouble() } + washLoss // الوعاء لا يجمع مرتين
        }

        // التحقق من نسبة الخطأ
        val errorPercent = abs(totalSampleWeight - (totalRetained + washLoss)) / totalSampleWeight * 100.0

        // 2. حساب المعاملات (D10, D30, D60)
        // نستبعد الوعاء (Pan) من حسابات التدرج
        val validPoints = calculatedSieves.filter { !it.isPan && it.sizeMm > 0 }

        val d10 = findDiameter(validPoints, 10.0)
        val d30 = findDiameter(validPoints, 30.0)
        val d60 = findDiameter(validPoints, 60.0)

        var cu: Double? = null
        var cc: Double? = null

        if (d10 != null && d60 != null && d10 > 0) {
            cu = d60 / d10
            if (d30 != null) {
                cc = (d30.pow(2)) / (d10 * d60)
            }
        }

        // 3. حساب معامل النعومة (FM) للركام
        // المناخل القياسية: 150, 75, 37.5, 19.0, 9.5, 4.75, 2.36, 1.18, 0.60, 0.30, 0.15
        val stdSieves = listOf(150.0, 75.0, 37.5, 19.0, 9.5, 4.75, 2.36, 1.18, 0.60, 0.30, 0.15)
        var sumCumulativeRetained = 0.0
        calculatedSieves.forEach { s ->
            // نتحقق إذا كان مقاس المنخل قريب من أحد المقاسات القياسية (سماحية صغيرة)
            if (stdSieves.any { std -> abs(s.sizeMm - std) < 0.01 * std }) {
                sumCumulativeRetained += s.cumulativeRetained / totalSampleWeight * 100.0 // النسبة المئوية المحجوزة التراكمية
            }
        }
        val fm = sumCumulativeRetained / 100.0

        // 4. التصنيف
        val percentGravel = calculatedSieves.find { it.sizeMm == 4.75 }?.percentRetained ?: 0.0 // No. 4 Retained approx
        val percentFines = calculatedSieves.find { it.sizeMm == 0.075 }?.percentPassing ?: 0.0 // No. 200 Passing
        val percentSand = 100.0 - percentGravel - percentFines

        val ll = params.getLL()
        val pi = params.getPI()

        val classifier = SoilClassifier()
        val classification = classifier.classify(percentFines, percentSand, percentGravel, ll, pi, cu, cc)

        return SieveCalculationResult(
            totalWeightOriginal = totalSampleWeight,
            totalWeightRetained = totalRetained,
            washLoss = washLoss,
            errorPercent = errorPercent,
            sieves = calculatedSieves,
            percentGravel = percentGravel,
            percentSand = percentSand,
            percentFines = percentFines,
            d10 = d10, d30 = d30, d60 = d60,
            cu = cu, cc = cc,
            finenessModulus = fm,
            classification = classification
        )
    }

    private fun findDiameter(sieves: List<Sieve>, percentPassingTarget: Double): Double? {
        // ترتيب تنازلي حسب القطر (وهو ترتيب تصاعدي حسب المار)
        val sorted = sieves.sortedByDescending { it.sizeMm }

        for (i in 0 until sorted.size - 1) {
            val s1 = sorted[i]
            val s2 = sorted[i+1]

            if (s1.percentPassing >= percentPassingTarget && s2.percentPassing <= percentPassingTarget) {
                // Log-Linear Interpolation
                // log(d) = log(d1) + (log(d2)-log(d1)) * (P - P1) / (P2 - P1)
                if (s1.percentPassing == s2.percentPassing) return s1.sizeMm

                val logD1 = log10(s1.sizeMm)
                val logD2 = log10(s2.sizeMm)
                val p1 = s1.percentPassing
                val p2 = s2.percentPassing

                val logD = logD1 + (logD2 - logD1) * (percentPassingTarget - p1) / (p2 - p1)
                return 10.0.pow(logD)
            }
        }
        return null
    }
}

// كلاس مساعد للتصنيف (تم تضمينه هنا للتبسيط)
class SoilClassifier {
    fun classify(p200: Double, sand: Double, gravel: Double, ll: Double, pi: Double, cu: Double?, cc: Double?): SoilClassificationResult {
        // منطق مبسط لـ USCS / AASHTO
        // ... (يمكن توسيعه لاحقاً)
        val uscsGroup = if (p200 < 50) "Coarse" else "Fine" // مثال
        return SoilClassificationResult(
            uscs = USCSResult(groupSymbol = uscsGroup),
            aashto = AASHTOResult(group = "A-X")
        )
    }
}