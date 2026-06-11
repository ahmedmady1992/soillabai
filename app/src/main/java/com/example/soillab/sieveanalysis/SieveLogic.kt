package com.example.soillab.sieveanalysis

import android.content.Context
import com.example.soillab.R
import com.example.soillab.data.SampleType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

/**
 * المحرك الهندسي المحدث (SoilMaster Engine)
 * خبير المختبر + خبير البرمجة
 * تم تصحيح معادلات Cc، تحسين دقة Dx، وإضافة معايير الجودة الصارمة.
 */
class SieveLogic @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun getSievesForType(type: SampleType): List<Sieve> {
        return when (type) {
            SampleType.SOIL -> listOf(
                Sieve(name = "3\"", sizeMm = 75.0),
                Sieve(name = "2\"", sizeMm = 50.0),
                Sieve(name = "1 1/2\"", sizeMm = 37.5),
                Sieve(name = "1\"", sizeMm = 25.0),
                Sieve(name = "3/4\"", sizeMm = 19.0),
                Sieve(name = "3/8\"", sizeMm = 9.5),
                Sieve(name = "No. 4", sizeMm = 4.75),
                Sieve(name = "No. 8", sizeMm = 2.36),
                Sieve(name = "No. 10", sizeMm = 2.00),
                Sieve(name = "No. 16", sizeMm = 1.18),
                Sieve(name = "No. 30", sizeMm = 0.60),
                Sieve(name = "No. 40", sizeMm = 0.425),
                Sieve(name = "No. 50", sizeMm = 0.30),
                Sieve(name = "No. 80", sizeMm = 0.18),
                Sieve(name = "No. 100", sizeMm = 0.15),
                Sieve(name = "No. 200", sizeMm = 0.075),
                Sieve(name = "Pan", sizeMm = 0.0, isPan = true)
            )
            SampleType.AGGREGATE -> listOf(
                Sieve(name = "3\"", sizeMm = 75.0),
                Sieve(name = "2\"", sizeMm = 50.0),
                Sieve(name = "1 1/2\"", sizeMm = 37.5),
                Sieve(name = "1\"", sizeMm = 25.0),
                Sieve(name = "3/4\"", sizeMm = 19.0),
                Sieve(name = "1/2\"", sizeMm = 12.5),
                Sieve(name = "3/8\"", sizeMm = 9.5),
                Sieve(name = "No. 4", sizeMm = 4.75),
                Sieve(name = "No. 8", sizeMm = 2.36),
                Sieve(name = "No. 10", sizeMm = 2.00),
                Sieve(name = "No. 16", sizeMm = 1.18),
                Sieve(name = "No. 30", sizeMm = 0.60),
                Sieve(name = "No. 40", sizeMm = 0.425),
                Sieve(name = "No. 50", sizeMm = 0.30),
                Sieve(name = "No. 80", sizeMm = 0.18),
                Sieve(name = "No. 100", sizeMm = 0.15),
                Sieve(name = "No. 200", sizeMm = 0.075),
                Sieve(name = "Pan", sizeMm = 0.0, isPan = true)
            )
            SampleType.ASPHALT -> listOf(
                Sieve(name = "1 1/2\"", sizeMm = 37.5),
                Sieve(name = "1\"", sizeMm = 25.0),
                Sieve(name = "3/4\"", sizeMm = 19.0),
                Sieve(name = "1/2\"", sizeMm = 12.5),
                Sieve(name = "3/8\"", sizeMm = 9.5),
                Sieve(name = "No. 4", sizeMm = 4.75),
                Sieve(name = "No. 8", sizeMm = 2.36),
                Sieve(name = "No. 16", sizeMm = 1.18),
                Sieve(name = "No. 30", sizeMm = 0.60),
                Sieve(name = "No. 50", sizeMm = 0.30),
                Sieve(name = "No. 80", sizeMm = 0.18),
                Sieve(name = "No. 100", sizeMm = 0.15),
                Sieve(name = "No. 200", sizeMm = 0.075),
                Sieve(name = "Pan", sizeMm = 0.0, isPan = true)
            )
        }
    }

    /**
     * Looks up the standard "No. X" designation for a given size.
     */
    fun getStandardName(sizeMm: Double): String? {
        val allStandardSieves = listOf(
            75.0 to "3\"", 50.0 to "2\"", 37.5 to "1 1/2\"", 25.0 to "1\"", 19.0 to "3/4\"", 
            12.5 to "1/2\"", 9.5 to "3/8\"", 4.75 to "No. 4", 2.36 to "No. 8", 2.0 to "No. 10", 
            1.18 to "No. 16", 0.85 to "No. 20", 0.60 to "No. 30", 0.425 to "No. 40", 
            0.30 to "No. 50", 0.25 to "No. 60", 0.18 to "No. 80", 0.15 to "No. 100", 0.075 to "No. 200"
        )
        return allStandardSieves.find { abs(it.first - sizeMm) < 0.01 }?.second
    }

    fun getStandardSpecifications(): List<SieveSpecification> {
        return listOf(
            // --- ASTM C33 (Concrete Aggregates) - AGGREGATE ---
            SieveSpecification(id = "astm_c33_sand", name = "ASTM C33 Fine Aggregate (Sand)", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(9.5, 100.0, 100.0),
                SpecLimit(4.75, 95.0, 100.0),
                SpecLimit(2.36, 80.0, 100.0),
                SpecLimit(1.18, 50.0, 85.0),
                SpecLimit(0.60, 25.0, 60.0),
                SpecLimit(0.30, 5.0, 30.0),
                SpecLimit(0.15, 0.0, 10.0),
                SpecLimit(0.075, 0.0, 3.0)
            )),
            SieveSpecification(id = "astm_c33_57", name = "ASTM C33 Coarse Aggregate Size #57 (1\" to #4)", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(37.5, 100.0, 100.0),
                SpecLimit(25.0, 95.0, 100.0),
                SpecLimit(12.5, 25.0, 60.0),
                SpecLimit(4.75, 0.0, 10.0),
                SpecLimit(2.36, 0.0, 5.0)
            )),
            SieveSpecification(id = "astm_c33_67", name = "ASTM C33 Coarse Aggregate Size #67 (3/4\" to #4)", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(19.0, 90.0, 100.0),
                SpecLimit(9.5, 20.0, 55.0),
                SpecLimit(4.75, 0.0, 10.0),
                SpecLimit(2.36, 0.0, 5.0)
            )),

            // --- AASHTO M147 (Base & Subbase) - AGGREGATE ---
            SieveSpecification(id = "aashto_m147_a", name = "AASHTO M147 Grading A", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(50.0, 100.0, 100.0),
                SpecLimit(25.0, 30.0, 65.0),
                SpecLimit(4.75, 25.0, 55.0),
                SpecLimit(2.0, 15.0, 40.0),
                SpecLimit(0.425, 8.0, 20.0),
                SpecLimit(0.075, 2.0, 8.0)
            )),
            SieveSpecification(id = "aashto_m147_b", name = "AASHTO M147 Grading B", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(4.75, 40.0, 75.0),
                SpecLimit(2.0, 30.0, 60.0),
                SpecLimit(0.425, 12.0, 30.0),
                SpecLimit(0.075, 4.0, 12.0)
            )),
            SieveSpecification(id = "aashto_m147_c", name = "AASHTO M147 Grading C", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(9.5, 50.0, 85.0),
                SpecLimit(4.75, 35.0, 65.0),
                SpecLimit(2.0, 25.0, 50.0),
                SpecLimit(0.425, 15.0, 30.0),
                SpecLimit(0.075, 5.0, 15.0)
            )),
            SieveSpecification(id = "aashto_m147_d", name = "AASHTO M147 Grading D", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(9.5, 60.0, 100.0),
                SpecLimit(4.75, 50.0, 85.0),
                SpecLimit(2.0, 40.0, 70.0),
                SpecLimit(0.425, 25.0, 45.0),
                SpecLimit(0.075, 5.0, 20.0)
            )),
            SieveSpecification(id = "aashto_m147_e", name = "AASHTO M147 Grading E", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(4.75, 55.0, 100.0),
                SpecLimit(2.0, 40.0, 100.0),
                SpecLimit(0.425, 20.0, 50.0),
                SpecLimit(0.075, 6.0, 20.0)
            )),
            SieveSpecification(id = "aashto_m147_f", name = "AASHTO M147 Grading F", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(4.75, 70.0, 100.0),
                SpecLimit(2.0, 55.0, 100.0),
                SpecLimit(0.425, 30.0, 70.0),
                SpecLimit(0.075, 8.0, 25.0)
            )),

            // --- ASTM D1241 (Soil-Aggregate Courses) - SOIL ---
            SieveSpecification(id = "astm_d1241_a", name = "ASTM D1241 Type I Grading A", type = SampleType.SOIL, limits = listOf(
                SpecLimit(50.0, 100.0, 100.0),
                SpecLimit(9.5, 30.0, 65.0),
                SpecLimit(4.75, 25.0, 55.0),
                SpecLimit(2.0, 15.0, 40.0),
                SpecLimit(0.425, 8.0, 20.0),
                SpecLimit(0.075, 2.0, 8.0)
            )),
            SieveSpecification(id = "astm_d1241_b", name = "ASTM D1241 Type I Grading B", type = SampleType.SOIL, limits = listOf(
                SpecLimit(50.0, 100.0, 100.0),
                SpecLimit(25.0, 75.0, 95.0),
                SpecLimit(9.5, 40.0, 75.0),
                SpecLimit(4.75, 30.0, 60.0),
                SpecLimit(2.0, 20.0, 45.0),
                SpecLimit(0.425, 15.0, 30.0),
                SpecLimit(0.075, 5.0, 15.0)
            )),
            SieveSpecification(id = "astm_d1241_c", name = "ASTM D1241 Type I Grading C", type = SampleType.SOIL, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(9.5, 50.0, 85.0),
                SpecLimit(4.75, 35.0, 65.0),
                SpecLimit(2.0, 25.0, 50.0),
                SpecLimit(0.425, 15.0, 30.0),
                SpecLimit(0.075, 5.0, 15.0)
            )),
            SieveSpecification(id = "astm_d1241_d", name = "ASTM D1241 Type I Grading D", type = SampleType.SOIL, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(9.5, 60.0, 100.0),
                SpecLimit(4.75, 50.0, 85.0),
                SpecLimit(2.0, 40.0, 70.0),
                SpecLimit(0.425, 25.0, 45.0),
                SpecLimit(0.075, 8.0, 15.0)
            )),
            SieveSpecification(id = "astm_d1241_e", name = "ASTM D1241 Type II Grading E", type = SampleType.SOIL, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(4.75, 55.0, 100.0),
                SpecLimit(2.0, 40.0, 100.0),
                SpecLimit(0.425, 20.0, 50.0),
                SpecLimit(0.075, 6.0, 15.0)
            )),
            SieveSpecification(id = "astm_d1241_f", name = "ASTM D1241 Type II Grading F", type = SampleType.SOIL, limits = listOf(
                SpecLimit(25.0, 100.0, 100.0),
                SpecLimit(4.75, 70.0, 100.0),
                SpecLimit(2.0, 55.0, 100.0),
                SpecLimit(0.425, 30.0, 70.0),
                SpecLimit(0.075, 8.0, 15.0)
            )),

            // --- Saudi Arabia Ministry of Transport (MoT) - AGGREGATE ---
            SieveSpecification(id = "saudi_mot_base_a", name = "Saudi MoT Base Course (Class A)", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(50.0, 100.0, 100.0),
                SpecLimit(37.5, 70.0, 100.0),
                SpecLimit(25.0, 55.0, 85.0),
                SpecLimit(19.0, 50.0, 80.0),
                SpecLimit(4.75, 30.0, 60.0),
                SpecLimit(2.0, 20.0, 50.0),
                SpecLimit(0.425, 10.0, 30.0),
                SpecLimit(0.075, 5.0, 15.0)
            )),
            SieveSpecification(id = "saudi_mot_subbase_b", name = "Saudi MoT Subbase (Class B)", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(50.0, 100.0, 100.0),
                SpecLimit(25.0, 40.0, 100.0),
                SpecLimit(9.5, 26.0, 85.0),
                SpecLimit(4.75, 20.0, 65.0),
                SpecLimit(2.0, 15.0, 50.0),
                SpecLimit(0.425, 8.0, 35.0),
                SpecLimit(0.075, 2.0, 15.0)
            )),

            // --- Egyptian Code - AGGREGATE ---
            SieveSpecification(id = "egy_code_base_1", name = "Egyptian Code Base Course (Grading 1)", type = SampleType.AGGREGATE, limits = listOf(
                SpecLimit(50.0, 100.0, 100.0),
                SpecLimit(37.5, 95.0, 100.0),
                SpecLimit(25.0, 75.0, 95.0),
                SpecLimit(19.0, 60.0, 85.0),
                SpecLimit(9.5, 40.0, 70.0),
                SpecLimit(4.75, 30.0, 55.0),
                SpecLimit(2.0, 20.0, 45.0),
                SpecLimit(0.425, 10.0, 30.0),
                SpecLimit(0.075, 5.0, 15.0)
            )),

            // --- ASPHALT MIX SPECIFICATIONS ---
            SieveSpecification(id = "asphalt_wearing_a", name = "Asphalt Wearing Course (Class A)", type = SampleType.ASPHALT, limits = listOf(
                SpecLimit(19.0, 100.0, 100.0),
                SpecLimit(12.5, 90.0, 100.0),
                SpecLimit(9.5, 70.0, 90.0),
                SpecLimit(4.75, 45.0, 70.0),
                SpecLimit(2.36, 30.0, 50.0),
                SpecLimit(0.30, 10.0, 25.0),
                SpecLimit(0.075, 3.0, 8.0)
            )),
            SieveSpecification(id = "asphalt_base_b", name = "Asphalt Base Course (Class B)", type = SampleType.ASPHALT, limits = listOf(
                SpecLimit(37.5, 100.0, 100.0),
                SpecLimit(25.0, 75.0, 100.0),
                SpecLimit(19.0, 60.0, 90.0),
                SpecLimit(4.75, 30.0, 55.0),
                SpecLimit(2.36, 20.0, 40.0),
                SpecLimit(0.075, 2.0, 7.0)
            ))
        )
    }

    fun calculate(
        originalSieves: List<Sieve>,
        params: ClassificationParameters,
        selectedSpec: SieveSpecification? = null
    ): SieveCalculationResult {

        val totalOriginalMass = params.getInitialWeightDouble().coerceAtLeast(0.001) // Safety Guard
        
        val dryMassAfterWash = if (params.isWashed) params.getDryWeightAfterWashDouble().coerceIn(0.001, totalOriginalMass) else totalOriginalMass
        val washLossMass = if (params.isWashed) {
            (totalOriginalMass - dryMassAfterWash).coerceAtLeast(0.0)
        } else {
            0.0
        }

        var runningCumulative = 0.0
        val processedSieves = originalSieves.sortedByDescending { if (it.isPan) -1.0 else it.sizeMm }.map { sieve ->
            val inputValue = sieve.getRetainedDouble()
            val (cumulativeRetained, _) = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
                runningCumulative = inputValue
                Pair(inputValue, 0.0) // Individual not calculated here for simplicity if cumulative
            } else {
                runningCumulative += inputValue
                Pair(runningCumulative, inputValue)
            }

            if (sieve.isPan) {
                sieve.copy(cumulativeRetained = cumulativeRetained, percentRetained = 0.0, percentPassing = 0.0)
            } else {
                val percentRetained = (cumulativeRetained / totalOriginalMass * 100.0).coerceIn(0.0, 100.0)
                val percentPassing = (100.0 - percentRetained).coerceIn(0.0, 100.0)
                sieve.copy(cumulativeRetained = cumulativeRetained, percentRetained = percentRetained, percentPassing = percentPassing)
            }
        }

        val finalCumulative = processedSieves.firstOrNull { it.isPan }?.cumulativeRetained ?: runningCumulative
        val totalRecovered = finalCumulative + washLossMass
        val errorPercent = if (totalOriginalMass > 0) abs(totalOriginalMass - totalRecovered) / totalOriginalMass * 100.0 else 0.0
        val isQualityOk = errorPercent <= (if (params.sampleType == SampleType.AGGREGATE) 0.3 else 1.0)

        val p4 = getPercentPassing(processedSieves, 4.75)
        val p10 = getPercentPassing(processedSieves, 2.00)
        val p40 = getPercentPassing(processedSieves, 0.425)
        val p200 = getPercentPassing(processedSieves, 0.075)

        val percentGravel = (100.0 - p4).coerceAtLeast(0.0)
        val percentFines = p200
        val percentSand = (100.0 - percentGravel - percentFines).coerceAtLeast(0.0)

        // Calculate D-values with strict interpolation
        val d10 = calculateDx(processedSieves, 10.0)
        val d30 = calculateDx(processedSieves, 30.0)
        val d60 = calculateDx(processedSieves, 60.0)

        val cu = if (d10 != null && d60 != null && d10 > 0) d60 / d10 else null
        val cc = if (d10 != null && d30 != null && d60 != null && (d10 * d60) > 0) {
            (d30 * d30) / (d10 * d60)
        } else null

        val fm = calculateFinenessModulus(processedSieves)

        val classification = classifySoil(p4, p10, p40, p200, cu, cc, params.getLL(), params.getPI())
        val suitability = getSuitabilityRating(classification.aashto.groupName, classification.aashto.groupIndex)
        val commentary = generateAICommentary(classification, cu, cc, percentGravel, percentSand, percentFines, suitability, params.liquidLimit.isEmpty())
        val finalClassification = classification.copy(customCommentary = commentary)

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
            classification = finalClassification,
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
                return y1 + (sizeMm - x1) * (y2 - y1) / (x2 - x1)
            }
        }
        return if (sizeMm > (validSieves.firstOrNull()?.sizeMm ?: 0.0)) 100.0 else 0.0
    }

    private fun calculateDx(sieves: List<Sieve>, targetPercent: Double): Double? {
        val sorted = sieves.filter { !it.isPan && it.sizeMm > 0.0 && it.percentPassing >= 0.0 }
            .sortedByDescending { it.sizeMm }
        
        if (sorted.isEmpty()) return null
        
        val maxPassing = sorted.first().percentPassing
        val minPassing = sorted.last().percentPassing

        if (targetPercent > maxPassing + 0.001) return null
        if (targetPercent < minPassing - 0.001) return null

        val exact = sorted.find { abs(it.percentPassing - targetPercent) < 0.001 }
        if (exact != null) return exact.sizeMm

        for (i in 0 until sorted.size - 1) {
            val s1 = sorted[i]
            val s2 = sorted[i+1]
            
            val p1 = s1.percentPassing
            val p2 = s2.percentPassing
            
            if (targetPercent in p2..p1) {
                val d1 = s1.sizeMm
                val d2 = s2.sizeMm
                
                if (abs(p1 - p2) < 0.0001) return d1
                
                val logD1 = log10(d1)
                val logD2 = log10(d2)
                
                val logDx = logD1 + (targetPercent - p1) * (logD2 - logD1) / (p2 - p1)
                
                return 10.0.pow(logDx)
            }
        }

        return null
    }

    private fun calculateFinenessModulus(sieves: List<Sieve>): Double? {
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
        return if (foundCount >= 5) sumCumulativeRetained / 100.0 else null
    }

    private fun checkSpecifications(sieves: List<Sieve>, spec: SieveSpecification): SpecificationCheckResult {
        val failed = mutableListOf<String>()
        var isPassing = true
        spec.limits.forEach { limit ->
            val actualPassing = getPercentPassing(sieves, limit.sizeMm)
            if (actualPassing < (limit.minPassing - 0.01) || actualPassing > (limit.maxPassing + 0.01)) {
                isPassing = false
                failed.add(context.getString(R.string.spec_fail_message, limit.sizeMm, String.format(Locale.US, "%.1f", actualPassing), limit.minPassing, limit.maxPassing))
            }
        }
        return SpecificationCheckResult(isPassing, failed)
    }

    private fun classifySoil(
        p4: Double, p10: Double, p40: Double, p200: Double,
        cu: Double?, cc: Double?, ll: Double, pi: Double
    ): SoilClassificationResult {
        val uscs = getUscsClassification(p4, p200, cu, cc, ll, pi)
        val aashto = AashtoClassifier.classify(
            AashtoClassifier.AashtoInputs(
                p10 = p10,
                p40 = p40,
                p200 = p200,
                ll = ll,
                pi = pi
            )
        )
        return SoilClassificationResult(uscs = uscs, aashto = aashto)
    }

    private fun getSuitabilityRating(group: String, gi: Double): String {
        return when {
            group in listOf("A-1-a", "A-1-b", "A-3", "A-2-4", "A-2-5") -> "Excellent to Good"
            group in listOf("A-2-6", "A-2-7", "A-4", "A-5") && gi <= 4 -> "Fair to Poor"
            group in listOf("A-6", "A-7-5", "A-7-6") || gi > 4 -> "Poor to Subgrade"
            else -> "General Fill"
        }
    }

    private fun getUscsClassification(
        p4: Double, p200: Double, cu: Double?, cc: Double?, ll: Double, pi: Double
    ): USCSResult {
        if (p200 >= 50.0) { // Fine-Grained
            return if (ll < 50) {
                if (pi > 7 && pi >= 0.73 * (ll - 20)) USCSResult("CL", R.string.uscs_cl_name, context.getString(R.string.uscs_cl_desc))
                else if (pi < 4 || pi < 0.73 * (ll - 20)) USCSResult("ML", R.string.uscs_ml_name, context.getString(R.string.uscs_ml_desc))
                else USCSResult("CL-ML", R.string.uscs_cl_ml_name, context.getString(R.string.uscs_cl_ml_desc))
            } else {
                if (pi >= 0.73 * (ll - 20)) USCSResult("CH", R.string.uscs_ch_name, context.getString(R.string.uscs_ch_desc))
                else USCSResult("MH", R.string.uscs_mh_name, context.getString(R.string.uscs_mh_desc))
            }
        } else { // Coarse-Grained
            val gravel = 100.0 - p4
            val sand = p4 - p200
            if (gravel > sand) { // Gravel
                return when {
                    p200 < 5 -> {
                        if (cu != null && cc != null && cu >= 4 && cc >= 1 && cc <= 3) USCSResult("GW", R.string.uscs_gw, context.getString(R.string.uscs_gw_desc))
                        else USCSResult("GP", R.string.uscs_gp, context.getString(R.string.uscs_gp_desc))
                    }
                    p200 > 12 -> {
                        if (pi > 7 && pi >= 0.73 * (ll - 20)) USCSResult("GC", R.string.uscs_gc, context.getString(R.string.uscs_gc_desc))
                        else USCSResult("GM", R.string.uscs_gm, context.getString(R.string.uscs_gm_desc))
                    }
                    else -> USCSResult("GW-GM", R.string.uscs_gw_gm_desc, context.getString(R.string.uscs_dual_desc))
                }
            } else { // Sand
                return when {
                    p200 < 5 -> {
                        if (cu != null && cc != null && cu >= 6 && cc >= 1 && cc <= 3) USCSResult("SW", R.string.uscs_sw, context.getString(R.string.uscs_sw_desc))
                        else USCSResult("SP", R.string.uscs_sp, context.getString(R.string.uscs_sp_desc))
                    }
                    p200 > 12 -> {
                        if (pi > 7 && pi >= 0.73 * (ll - 20)) USCSResult("SC", R.string.uscs_sc, context.getString(R.string.uscs_sc_desc))
                        else USCSResult("SM", R.string.uscs_sm, context.getString(R.string.uscs_sm_desc))
                    }
                    else -> USCSResult("SW-SM", R.string.uscs_sw_sm_desc, context.getString(R.string.uscs_dual_desc))
                }
            }
        }
    }

    private fun generateAICommentary(
        classification: SoilClassificationResult,
        cu: Double?, cc: Double?,
        gravel: Double, sand: Double, fines: Double,
        suitability: String,
        isConsistencyMissing: Boolean
    ): String {
        val sb = StringBuilder()
        
        if (fines > 5.0 && isConsistencyMissing) {
            sb.append("WARNING: Atterberg Limits (LL/PI) missing. Classification for fines-rich soil may be imprecise. ")
        }

        sb.append("AASHTO Rating: $suitability. ")

        if (cu != null && cc != null) {
            if (cc in 1.0..3.0 && ((gravel > sand && cu >= 4.0) || (sand >= gravel && cu >= 6.0))) {
                sb.append(context.getString(R.string.commentary_well_graded))
            } else {
                sb.append(context.getString(R.string.commentary_poorly_graded))
            }
        }
        if (fines > 35.0) {
            sb.append(context.getString(R.string.commentary_high_fines_moisture_sensitivity))
            if (classification.uscs.groupSymbol.contains("C")) sb.append(context.getString(R.string.commentary_significant_clay_behavior))
            if (classification.uscs.groupSymbol.contains("M")) sb.append(context.getString(R.string.commentary_silty_behavior_frost))
        }
        if (gravel > 50.0) sb.append(context.getString(R.string.commentary_dominant_gravel_stability))
        return sb.toString().trim()
    }
}
