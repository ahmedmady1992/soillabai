package com.example.soillab.sieveanalysis

import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * المحرك الهندسي المحدث (SoilMaster Engine)
 * خبير المختبر + خبير البرمجة
 * تم تصحيح معادلات Cc، تحسين دقة Dx، وإضافة معايير الجودة الصارمة.
 */
class SieveLogic @Inject constructor() {

    fun getSievesForType(type: SampleType): List<Sieve> {
        return when (type) {
            SampleType.SOIL -> listOf(
                Sieve(name = "1\"", sizeMm = 25.0),
                Sieve(name = "3/4\"", sizeMm = 19.0),
                Sieve(name = "3/8\"", sizeMm = 9.5),
                Sieve(name = "#4", sizeMm = 4.75),
                Sieve(name = "#10", sizeMm = 2.00),
                Sieve(name = "#20", sizeMm = 0.85),
                Sieve(name = "#40", sizeMm = 0.425),
                Sieve(name = "#60", sizeMm = 0.25),
                Sieve(name = "#140", sizeMm = 0.106),
                Sieve(name = "#200", sizeMm = 0.075),
                Sieve(name = "Pan", sizeMm = 0.0, isPan = true)
            )
            SampleType.AGGREGATE -> listOf(
                Sieve(name = "2\"", sizeMm = 50.0),
                Sieve(name = "1 1/2\"", sizeMm = 37.5),
                Sieve(name = "1\"", sizeMm = 25.0),
                Sieve(name = "3/4\"", sizeMm = 19.0),
                Sieve(name = "1/2\"", sizeMm = 12.5),
                Sieve(name = "3/8\"", sizeMm = 9.5),
                Sieve(name = "#4", sizeMm = 4.75),
                Sieve(name = "#8", sizeMm = 2.36),
                Sieve(name = "#16", sizeMm = 1.18),
                Sieve(name = "#30", sizeMm = 0.60),
                Sieve(name = "#50", sizeMm = 0.30),
                Sieve(name = "#100", sizeMm = 0.15),
                Sieve(name = "#200", sizeMm = 0.075),
                Sieve(name = "Pan", sizeMm = 0.0, isPan = true)
            )
        }
    }

    fun getStandardSpecifications(): List<SieveSpecification> {
        return listOf(
            SieveSpecification(name = "ASTM D1241 Type I (Base)", limits = listOf(
                SpecLimit(50.0, 100.0, 100.0), SpecLimit(4.75, 30.0, 65.0),
                SpecLimit(0.425, 15.0, 40.0), SpecLimit(0.075, 4.0, 12.0)
            )),
            SieveSpecification(name = "ASTM C33 Fine Aggregate", limits = listOf(
                SpecLimit(9.5, 100.0, 100.0), SpecLimit(4.75, 95.0, 100.0),
                SpecLimit(0.075, 0.0, 3.0)
            ))
        )
    }

    /**
     * الحسابات الأساسية مع معالجة الأخطاء الهندسية
     */
    fun calculate(
        originalSieves: List<Sieve>,
        params: ClassificationParameters,
        selectedSpec: SieveSpecification? = null
    ): SieveCalculationResult {

        val totalOriginalMass = params.getInitialWeightDouble()
        if (totalOriginalMass <= 0.0) return SieveCalculationResult()

        // حساب فاقد الغسيل
        val dryMassAfterWash = if (params.isWashed) params.getDryWeightAfterWashDouble() else totalOriginalMass
        val washLossMass = if (params.isWashed && dryMassAfterWash > 0) {
            (totalOriginalMass - dryMassAfterWash).coerceAtLeast(0.0)
        } else {
            0.0
        }

        var runningCumulative = 0.0

        // معالجة المناخل وحساب الأوزان التراكمية
        val processedSieves = originalSieves.sortedByDescending { if (it.isPan) -1.0 else it.sizeMm }.map { sieve ->
            val inputValue = sieve.getRetainedDouble()

            val (cumulativeRetained, _) = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
                val currentCum = inputValue
                val ind = (currentCum - runningCumulative).coerceAtLeast(0.0)
                runningCumulative = currentCum
                Pair(currentCum, ind)
            } else {
                runningCumulative += inputValue
                Pair(runningCumulative, inputValue)
            }

            if (sieve.isPan) {
                sieve.copy(
                    cumulativeRetained = cumulativeRetained,
                    percentRetained = 0.0,
                    percentPassing = 0.0
                )
            } else {
                val percentRetained = (cumulativeRetained / totalOriginalMass) * 100.0
                val percentPassing = (100.0 - percentRetained).coerceIn(0.0, 100.0)

                sieve.copy(
                    cumulativeRetained = cumulativeRetained,
                    percentRetained = percentRetained,
                    percentPassing = percentPassing
                )
            }
        }

        // حساب نسبة الخطأ الفني (يجب أن تكون < 0.3% حسب ASTM C136)
        val finalCumulative = processedSieves.firstOrNull { it.isPan }?.cumulativeRetained ?: runningCumulative
        val totalRecovered = finalCumulative + washLossMass
        val errorPercent = abs(totalOriginalMass - totalRecovered) / totalOriginalMass * 100.0
        val isQualityOk = errorPercent <= 0.3

        // استخراج النسب المارة للمناخل الرئيسية للتصنيف
        val p4 = getPercentPassing(processedSieves, 4.75)
        val p10 = getPercentPassing(processedSieves, 2.00)
        val p40 = getPercentPassing(processedSieves, 0.425)
        val p200 = getPercentPassing(processedSieves, 0.075)

        // توزيع مكونات التربة
        val percentGravel = (100.0 - p4).coerceAtLeast(0.0)
        val percentFines = p200
        val percentSand = (100.0 - percentGravel - percentFines).coerceAtLeast(0.0)

        // المعاملات الهندسية (D10, D30, D60) باستخدام interpolation اللوغاريتمي
        val d10 = calculateDx(processedSieves, 10.0)
        val d30 = calculateDx(processedSieves, 30.0)
        val d60 = calculateDx(processedSieves, 60.0)

        // تصحيح خطأ Cc & Cu: التأكد من عدم القسمة على صفر أو null
        val cu = if (d10 != null && d60 != null && d10 > 0) d60 / d10 else null
        val cc = if (d10 != null && d30 != null && d60 != null && (d10 * d60) > 0) {
            (d30 * d30) / (d10 * d60)
        } else null

        val fm = calculateFinenessModulus(processedSieves)

        // التصنيف (USCS + AASHTO)
        val classification = classifySoil(
            p4, p10, p40, p200,
            d10, d30, d60, cu, cc,
            params.getLL(), params.getPI()
        )

        val specCheck = selectedSpec?.let { checkSpecifications(processedSieves, it) }

        return SieveCalculationResult(
            totalWeightOriginal = totalOriginalMass,
            totalWeightRetained = finalCumulative,
            washLoss = washLossMass,
            errorPercent = errorPercent,
            sieves = processedSieves,
            percentGravel = percentGravel,
            percentSand = percentSand,
            percentFines = percentFines,
            d10 = d10, d30 = d30, d60 = d60,
            cu = cu, cc = cc, finenessModulus = fm,
            classification = classification,
            specCheck = specCheck,
            isPassingQualityControl = isQualityOk
        )
    }

    private fun getPercentPassing(sieves: List<Sieve>, sizeMm: Double): Double {
        val validSieves = sieves.filter { !it.isPan }.sortedByDescending { it.sizeMm }
        val exact = validSieves.find { abs(it.sizeMm - sizeMm) < 0.0001 }
        if (exact != null) return exact.percentPassing

        for (i in 0 until validSieves.size - 1) {
            if (validSieves[i].sizeMm > sizeMm && validSieves[i+1].sizeMm < sizeMm) {
                val y1 = validSieves[i].percentPassing
                val y2 = validSieves[i+1].percentPassing
                val x1 = validSieves[i].sizeMm
                val x2 = validSieves[i+1].sizeMm
                // Interpolation خطي للنسب (أكثر دقة في الجداول)
                return y1 + (sizeMm - x1) * (y2 - y1) / (x2 - x1)
            }
        }
        return if (sizeMm > (validSieves.firstOrNull()?.sizeMm ?: 0.0)) 100.0 else 0.0
    }

    private fun calculateDx(sieves: List<Sieve>, targetPercent: Double): Double? {
        // الفلترة لضمان وجود بيانات صالحة للـ Log Interpolation
        val sorted = sieves.filter { !it.isPan && it.percentPassing > 0 }.sortedByDescending { it.sizeMm }

        // التحقق من أن النسبة المطلوبة تقع ضمن نطاق المناخل
        if (sorted.isEmpty() || targetPercent > (sorted.firstOrNull()?.percentPassing ?: 0.0)) return null

        for (i in 0 until sorted.size - 1) {
            val p1 = sorted[i].percentPassing
            val p2 = sorted[i+1].percentPassing

            if (p1 >= targetPercent && p2 <= targetPercent) {
                val d1 = sorted[i].sizeMm
                val d2 = sorted[i+1].sizeMm

                // المعادلة اللوغاريتمية حسب ASTM
                val logD1 = log10(d1)
                val logD2 = log10(d2)

                // حماية من القسمة على صفر في حال تكرار المناخل
                if (abs(p1 - p2) < 0.0001) return d1

                val logDx = logD1 + (targetPercent - p1) * (logD2 - logD1) / (p2 - p1)
                return 10.0.pow(logDx)
            }
        }
        return null
    }

    private fun calculateFinenessModulus(sieves: List<Sieve>): Double? {
        // المناخل القياسية لحساب FM حسب ASTM C136
        val stdSizes = listOf(0.15, 0.30, 0.60, 1.18, 2.36, 4.75, 9.5, 19.0, 37.5, 75.0)
        var sumCumulativeRetained = 0.0
        var foundCount = 0

        stdSizes.forEach { stdSize ->
            val sieve = sieves.find { abs(it.sizeMm - stdSize) < 0.05 * stdSize }
            if (sieve != null) {
                sumCumulativeRetained += sieve.percentRetained
                foundCount++
            }
        }
        // FM يحتاج على الأقل 5 مناخل قياسية ليكون معبراً
        return if (foundCount >= 5) sumCumulativeRetained / 100.0 else null
    }

    private fun checkSpecifications(sieves: List<Sieve>, spec: SieveSpecification): SpecificationCheckResult {
        val failed = mutableListOf<String>()
        var isPassing = true
        spec.limits.forEach { limit ->
            val actualPassing = getPercentPassing(sieves, limit.sizeMm)
            if (actualPassing < (limit.minPassing - 0.01) || actualPassing > (limit.maxPassing + 0.01)) {
                isPassing = false
                failed.add("Size ${limit.sizeMm}mm: ${String.format("%.1f", actualPassing)}% (Req: ${limit.minPassing}-${limit.maxPassing})")
            }
        }
        return SpecificationCheckResult(isPassing, failed)
    }

    // =======================================================
    // 🟢 CLASSIFICATION LOGIC (USCS + AASHTO)
    // =======================================================
    private fun classifySoil(
        p4: Double, p10: Double, p40: Double, p200: Double,
        d10: Double?, d30: Double?, d60: Double?,
        cu: Double?, cc: Double?, ll: Double, pi: Double
    ): SoilClassificationResult {
        val uscs = getUscsClassification(p4, p200, d10, d30, d60, cu, cc, ll, pi)
        val aashto = getAashtoClassification(p10, p40, p200, ll, pi)
        return SoilClassificationResult(uscs = uscs, aashto = aashto)
    }

    private fun getUscsClassification(
        p4: Double, p200: Double, d10: Double?, d30: Double?, d60: Double?,
        cu: Double?, cc: Double?, ll: Double, pi: Double
    ): USCSResult {
        var symbol = "--"; var name = "Unknown"

        if (p200 >= 50.0) { // Fine-Grained Soils
            if (ll < 50) {
                if (pi > 7 && pi >= 0.73 * (ll - 20)) { symbol = "CL"; name = "Lean Clay" }
                else if (pi < 4 || pi < 0.73 * (ll - 20)) { symbol = "ML"; name = "Silt" }
                else { symbol = "CL-ML"; name = "Silty Clay" }
            } else {
                if (pi >= 0.73 * (ll - 20)) { symbol = "CH"; name = "Fat Clay" }
                else { symbol = "MH"; name = "Elastic Silt" }
            }
        } else { // Coarse-Grained Soils
            val gravel = 100.0 - p4; val sand = p4 - p200
            if (gravel > sand) { // Gravels
                if (p200 < 5) {
                    if (cu != null && cc != null && cu >= 4 && cc >= 1 && cc <= 3) { symbol = "GW"; name = "Well-graded Gravel" }
                    else { symbol = "GP"; name = "Poorly graded Gravel" }
                } else if (p200 > 12) {
                    if (pi >= 0.73 * (ll - 20) && pi > 7) { symbol = "GC"; name = "Clayey Gravel" }
                    else { symbol = "GM"; name = "Silty Gravel" }
                } else { symbol = "GW-GM / GW-GC"; name = "Gravel with Fines" }
            } else { // Sands
                if (p200 < 5) {
                    if (cu != null && cc != null && cu >= 6 && cc >= 1 && cc <= 3) { symbol = "SW"; name = "Well-graded Sand" }
                    else { symbol = "SP"; name = "Poorly graded Sand" }
                } else if (p200 > 12) {
                    if (pi >= 0.73 * (ll - 20) && pi > 7) { symbol = "SC"; name = "Clayey Sand" }
                    else { symbol = "SM"; name = "Silty Sand" }
                } else { symbol = "SW-SM / SW-SC"; name = "Sand with Fines" }
            }
        }
        return USCSResult(symbol, 0, name)
    }

    private fun getAashtoClassification(
        p10: Double, p40: Double, p200: Double, ll: Double, pi: Double
    ): AASHTOResult {
        var group = "N/A"
        val f = p200

        // حساب Group Index (GI) بدقة
        val giPartial1 = (f - 35).coerceAtLeast(0.0) * (0.2 + 0.005 * (ll - 40))
        val giPartial2 = 0.01 * (f - 15).coerceAtLeast(0.0) * (pi - 10).coerceAtLeast(0.0)
        var gi = giPartial1 + giPartial2

        if (p200 <= 35) { // Granular
            if (p10 <= 50 && p40 <= 30 && p200 <= 15 && pi <= 6) group = "A-1-a"
            else if (p40 <= 50 && p200 <= 25 && pi <= 6) group = "A-1-b"
            else if (p40 >= 51 && p200 <= 10 && pi == 0.0) group = "A-3"
            else {
                if (ll <= 40) group = if (pi <= 10) "A-2-4" else "A-2-6"
                else group = if (pi <= 10) "A-2-5" else "A-2-7"
            }
        } else { // Silt-Clay
            if (ll <= 40) group = if (pi <= 10) "A-4" else "A-6"
            else {
                group = if (pi <= (ll - 30)) "A-7-5" else "A-7-6"
                group = if (ll >= 41) group else group // تصحيح منطقي
            }
        }

        // قواعد خاصة لـ GI في مجموعات معينة
        if (group == "A-2-6" || group == "A-2-7") gi = giPartial2
        if (group.startsWith("A-1") || group == "A-3" || group == "A-2-4" || group == "A-2-5") gi = 0.0

        return AASHTOResult(groupName = group, groupIndex = gi.coerceAtLeast(0.0))
    }
}