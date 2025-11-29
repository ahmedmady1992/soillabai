package com.example.soillab.sieveanalysis

import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * المحرك الهندسي لحسابات التدرج وتصنيف التربة (USCS + AASHTO).
 */
class SieveLogic @Inject constructor() {

    // ... (GetSievesForType and GetStandardSpecifications remain the same) ...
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

    // --- Core Calculation Logic ---

    fun calculate(
        originalSieves: List<Sieve>,
        params: ClassificationParameters,
        selectedSpec: SieveSpecification? = null
    ): SieveCalculationResult {

        val totalOriginalMass = params.getInitialWeightDouble()
        if (totalOriginalMass <= 0.0) return SieveCalculationResult()

        val dryMassAfterWash = if (params.isWashed) params.getDryWeightAfterWashDouble() else totalOriginalMass
        val washLossMass = if (params.isWashed && dryMassAfterWash > 0) {
            (totalOriginalMass - dryMassAfterWash).coerceAtLeast(0.0)
        } else {
            0.0
        }

        var runningCumulative = 0.0
        // تنظيف القائمة وترتيبها
        val processedSieves = originalSieves.sortedByDescending { if (it.isPan) -1.0 else it.sizeMm }.map { sieve ->
            val inputValue = sieve.getRetainedDouble()
            // إذا كان المدخل فارغاً، نعتبره 0 في الحسابات التراكمية، ولكن يجب الانتباه في الرسم

            val (cumulativeRetained, _) = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
                val currentCum = inputValue
                val ind = currentCum - runningCumulative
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

        // استخراج النسب
        val p10 = getPercentPassing(processedSieves, 2.00)
        val p40 = getPercentPassing(processedSieves, 0.425)
        val p200 = getPercentPassing(processedSieves, 0.075)

        val p4 = getPercentPassing(processedSieves, 4.75)
        val percentGravel = (100.0 - p4).coerceAtLeast(0.0)
        val percentFines = p200
        val percentSand = (100.0 - percentGravel - percentFines).coerceAtLeast(0.0)

        // المعاملات الهندسية
        val d10 = calculateDx(processedSieves, 10.0)
        val d30 = calculateDx(processedSieves, 30.0)
        val d60 = calculateDx(processedSieves, 60.0)
        val cu = if (d10 != null && d60 != null && d10 > 0) d60 / d10 else null
        val cc = if (d10 != null && d30 != null && d60 != null && d10 > 0 && d60 > 0) (d30 * d30) / (d10 * d60) else null
        val fm = calculateFinenessModulus(processedSieves)

        // التصنيف (USCS + AASHTO)
        val classification = classifySoil(
            p4, p10, p40, p200,
            d10, d30, d60, cu, cc,
            params.getLL(), params.getPI()
        )

        val specCheck = selectedSpec?.let { checkSpecifications(processedSieves, it) }

        val finalCumulative = processedSieves.maxOfOrNull { it.cumulativeRetained } ?: 0.0
        val errorPercent = abs(totalOriginalMass - (finalCumulative + washLossMass)) / totalOriginalMass * 100.0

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
            isPassingQualityControl = errorPercent <= 0.3
        )
    }

    // --- Helpers ---
    private fun getPercentPassing(sieves: List<Sieve>, sizeMm: Double): Double {
        val validSieves = sieves.filter { !it.isPan && it.retainedWeight.isNotEmpty() }.sortedByDescending { it.sizeMm }
        // ... (rest of interpolation logic similar to before but using validSieves)
        val exact = validSieves.find { abs(it.sizeMm - sizeMm) < 0.001 }
        if (exact != null) return exact.percentPassing
        for (i in 0 until validSieves.size - 1) {
            if (validSieves[i].sizeMm > sizeMm && validSieves[i+1].sizeMm < sizeMm) {
                val y1 = validSieves[i].percentPassing
                val y2 = validSieves[i+1].percentPassing
                val x1 = validSieves[i].sizeMm
                val x2 = validSieves[i+1].sizeMm
                return y1 + (sizeMm - x1) * (y2 - y1) / (x2 - x1)
            }
        }
        return if (sizeMm > (validSieves.firstOrNull()?.sizeMm ?: 0.0)) 100.0 else 0.0
    }

    // ... (calculateDx, calculateFinenessModulus, checkSpecifications remain same) ...
    private fun calculateDx(sieves: List<Sieve>, targetPercent: Double): Double? {
        val sorted = sieves.filter { !it.isPan && it.percentPassing > 0 && it.retainedWeight.isNotEmpty() }.sortedByDescending { it.sizeMm }
        for (i in 0 until sorted.size - 1) {
            val p1 = sorted[i].percentPassing
            val p2 = sorted[i+1].percentPassing
            if (p1 >= targetPercent && p2 <= targetPercent) {
                val d1 = sorted[i].sizeMm
                val d2 = sorted[i+1].sizeMm
                val logD1 = log10(d1)
                val logD2 = log10(d2)
                val logD = logD1 + (targetPercent - p1) * (logD2 - logD1) / (p2 - p1)
                return 10.0.pow(logD)
            }
        }
        return null
    }

    private fun calculateFinenessModulus(sieves: List<Sieve>): Double? {
        val stdSizes = listOf(0.15, 0.30, 0.60, 1.18, 2.36, 4.75, 9.5, 19.0, 37.5, 75.0, 150.0)
        var sumCumulativeRetained = 0.0
        var count = 0
        stdSizes.forEach { stdSize ->
            val sieve = sieves.find { abs(it.sizeMm - stdSize) < 0.05 * stdSize }
            if (sieve != null && sieve.retainedWeight.isNotEmpty()) {
                sumCumulativeRetained += (100.0 - sieve.percentPassing)
                count++
            }
        }
        return if (count >= 5) sumCumulativeRetained / 100.0 else null
    }

    private fun checkSpecifications(sieves: List<Sieve>, spec: SieveSpecification): SpecificationCheckResult {
        val failed = mutableListOf<String>()
        var isPassing = true
        spec.limits.forEach { limit ->
            val actualPassing = getPercentPassing(sieves, limit.sizeMm)
            if (actualPassing < limit.minPassing || actualPassing > limit.maxPassing) {
                isPassing = false
                failed.add("Size ${limit.sizeMm}mm: Actual ${String.format("%.1f", actualPassing)}% (Req: ${limit.minPassing}-${limit.maxPassing})")
            }
        }
        return SpecificationCheckResult(isPassing, failed)
    }

    // =======================================================
    // 🟢 CLASSIFICATION LOGIC (USCS + AASHTO FULL)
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
        var uscsSymbol = "--"; var uscsName = "Unknown"
        // ... (نفس كود USCS الموجود سابقاً بدون تغيير) ...
        if (p200 >= 50.0) {
            if (ll < 50) {
                if (pi > 7 && pi >= 0.73 * (ll - 20)) { uscsSymbol = "CL"; uscsName = "Lean Clay" }
                else if (pi < 4 || pi < 0.73 * (ll - 20)) { uscsSymbol = "ML"; uscsName = "Silt" }
                else { uscsSymbol = "CL-ML"; uscsName = "Silty Clay" }
            } else {
                if (pi >= 0.73 * (ll - 20)) { uscsSymbol = "CH"; uscsName = "Fat Clay" }
                else { uscsSymbol = "MH"; uscsName = "Elastic Silt" }
            }
        } else {
            val percentGravel = 100.0 - p4; val percentSand = p4 - p200
            if (percentGravel > percentSand) {
                if (p200 < 5) {
                    if (cu != null && cc != null && cu >= 4 && cc >= 1 && cc <= 3) { uscsSymbol = "GW"; uscsName = "Well-graded Gravel" }
                    else { uscsSymbol = "GP"; uscsName = "Poorly graded Gravel" }
                } else if (p200 > 12) {
                    if (pi >= 0.73 * (ll - 20) && pi > 7) { uscsSymbol = "GC"; uscsName = "Clayey Gravel" }
                    else { uscsSymbol = "GM"; uscsName = "Silty Gravel" }
                } else { uscsSymbol = "GW-GM / GW-GC"; uscsName = "Gravel with Fines" }
            } else {
                if (p200 < 5) {
                    if (cu != null && cc != null && cu >= 6 && cc >= 1 && cc <= 3) { uscsSymbol = "SW"; uscsName = "Well-graded Sand" }
                    else { uscsSymbol = "SP"; uscsName = "Poorly graded Sand" }
                } else if (p200 > 12) {
                    if (pi >= 0.73 * (ll - 20) && pi > 7) { uscsSymbol = "SC"; uscsName = "Clayey Sand" }
                    else { uscsSymbol = "SM"; uscsName = "Silty Sand" }
                } else { uscsSymbol = "SW-SM / SW-SC"; uscsName = "Sand with Fines" }
            }
        }
        return USCSResult(uscsSymbol, 0, uscsName)
    }

    // 🟢 AASHTO M145 Implementation
    private fun getAashtoClassification(
        p10: Double, p40: Double, p200: Double, ll: Double, pi: Double
    ): AASHTOResult {
        var group = "N/A"

        // حساب Group Index (GI)
        // GI = (F-35)[0.2+0.005(LL-40)] + 0.01(F-15)(PI-10)
        val f = p200
        val giPartial1 = (f - 35).coerceAtLeast(0.0) * (0.2 + 0.005 * (ll - 40))
        val giPartial2 = 0.01 * (f - 15).coerceAtLeast(0.0) * (pi - 10).coerceAtLeast(0.0)
        var gi = giPartial1 + giPartial2

        // قواعد خاصة لـ GI
        if (group.startsWith("A-2-6") || group.startsWith("A-2-7")) {
            // For A-2-6 and A-2-7, use only the second term
            gi = 0.01 * (f - 15).coerceAtLeast(0.0) * (pi - 10).coerceAtLeast(0.0)
        }

        val giRounded = gi.roundToInt().coerceAtLeast(0)

        // التصنيف بالاستبعاد (Elimination Process) حسب جدول AASHTO M145

        if (p200 <= 35) {
            // Granular Materials
            if (p10 <= 50 && p40 <= 30 && p200 <= 15 && pi <= 6) {
                group = "A-1-a"
            } else if (p40 <= 50 && p200 <= 25 && pi <= 6) {
                group = "A-1-b"
            } else if (p40 >= 51 && p200 <= 10 && pi == 0.0) { // NP
                group = "A-3"
            } else {
                // A-2 Groups
                if (p200 <= 35) {
                    if (ll <= 40) {
                        if (pi <= 10) group = "A-2-4"
                        else group = "A-2-6"
                    } else { // LL >= 41
                        if (pi <= 10) group = "A-2-5"
                        else group = "A-2-7"
                    }
                }
            }
        } else {
            // Silt-Clay Materials (> 35% passing #200)
            if (ll <= 40) {
                if (pi <= 10) group = "A-4"
                else group = "A-6"
            } else { // LL >= 41
                if (pi <= 10) group = "A-5"
                else {
                    // A-7-5 or A-7-6
                    if (pi <= (ll - 30)) group = "A-7-5"
                    else group = "A-7-6"
                }
            }
        }

        // تصحيح GI لمجموعات A-2-6 و A-2-7 بعد معرفة المجموعة
        if (group == "A-2-6" || group == "A-2-7") {
            val giCorrected = 0.01 * (f - 15).coerceAtLeast(0.0) * (pi - 10).coerceAtLeast(0.0)
            return AASHTOResult(groupName = group, groupIndex = giCorrected)
        }

        return AASHTOResult(groupName = group, groupIndex = gi)
    }
}