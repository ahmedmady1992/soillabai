package com.example.soillab.sieveanalysis

import android.content.Context
import com.example.soillab.R
import dagger.hilt.android.qualifiers.ApplicationContext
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
                Sieve(name = context.getString(R.string.sieve_1_inch), sizeMm = 25.0),
                Sieve(name = context.getString(R.string.sieve_3_4_inch), sizeMm = 19.0),
                Sieve(name = context.getString(R.string.sieve_3_8_inch), sizeMm = 9.5),
                Sieve(name = context.getString(R.string.sieve_no_4), sizeMm = 4.75),
                Sieve(name = context.getString(R.string.sieve_no_10), sizeMm = 2.00),
                Sieve(name = context.getString(R.string.sieve_no_20), sizeMm = 0.85),
                Sieve(name = context.getString(R.string.sieve_no_40), sizeMm = 0.425),
                Sieve(name = context.getString(R.string.sieve_no_60), sizeMm = 0.25),
                Sieve(name = context.getString(R.string.sieve_no_100), sizeMm = 0.15),
                Sieve(name = context.getString(R.string.sieve_no_200), sizeMm = 0.075),
                Sieve(name = context.getString(R.string.sieve_pan), sizeMm = 0.0, isPan = true)
            )
            SampleType.AGGREGATE -> listOf(
                Sieve(name = context.getString(R.string.sieve_2_inch), sizeMm = 50.0),
                Sieve(name = context.getString(R.string.sieve_1_1_2_inch), sizeMm = 37.5),
                Sieve(name = context.getString(R.string.sieve_1_inch), sizeMm = 25.0),
                Sieve(name = context.getString(R.string.sieve_3_4_inch), sizeMm = 19.0),
                Sieve(name = context.getString(R.string.sieve_1_2_inch), sizeMm = 12.5),
                Sieve(name = context.getString(R.string.sieve_3_8_inch), sizeMm = 9.5),
                Sieve(name = context.getString(R.string.sieve_no_4), sizeMm = 4.75),
                Sieve(name = context.getString(R.string.sieve_no_8), sizeMm = 2.36),
                Sieve(name = context.getString(R.string.sieve_no_16), sizeMm = 1.18),
                Sieve(name = context.getString(R.string.sieve_no_30), sizeMm = 0.60),
                Sieve(name = context.getString(R.string.sieve_no_50), sizeMm = 0.30),
                Sieve(name = context.getString(R.string.sieve_no_100), sizeMm = 0.15),
                Sieve(name = context.getString(R.string.sieve_no_200), sizeMm = 0.075),
                Sieve(name = context.getString(R.string.sieve_pan), sizeMm = 0.0, isPan = true)
            )
        }
    }

    fun getStandardSpecifications(): List<SieveSpecification> {
        return listOf(
            SieveSpecification(name = context.getString(R.string.spec_astm_d1241_type1_base), limits = listOf(
                SpecLimit(50.0, 100.0, 100.0), SpecLimit(4.75, 30.0, 65.0),
                SpecLimit(0.425, 15.0, 40.0), SpecLimit(0.075, 4.0, 12.0)
            )),
            SieveSpecification(name = context.getString(R.string.spec_astm_c33_fine), limits = listOf(
                SpecLimit(9.5, 100.0, 100.0), SpecLimit(4.75, 95.0, 100.0),
                SpecLimit(0.075, 0.0, 3.0)
            )),
            SieveSpecification(name = context.getString(R.string.spec_saudi_base_a), limits = listOf(
                SpecLimit(50.0, 100.0, 100.0), SpecLimit(37.5, 70.0, 95.0),
                SpecLimit(25.0, 55.0, 85.0), SpecLimit(4.75, 30.0, 55.0),
                SpecLimit(2.0, 20.0, 40.0), SpecLimit(0.425, 10.0, 25.0),
                SpecLimit(0.075, 5.0, 12.0)
            ))
        )
    }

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
                sieve.copy(cumulativeRetained = cumulativeRetained, percentRetained = 0.0, percentPassing = 0.0)
            } else {
                val percentRetained = (cumulativeRetained / totalOriginalMass) * 100.0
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

        val classification = classifySoil(p4, p10, p40, p200, d10, d30, d60, cu, cc, params.getLL(), params.getPI())
        val commentary = generateAICommentary(classification, cu, cc, percentGravel, percentSand, percentFines)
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
        // Filter valid sieves. We include percentPassing >= 0 to allow interpolation down to 0%.
        // Exclude Pan from size calculation, but ensure we have sizeMm > 0.
        val sorted = sieves.filter { !it.isPan && it.sizeMm > 0.0 && it.percentPassing >= 0.0 }
            .sortedByDescending { it.sizeMm }
        
        if (sorted.isEmpty()) return null
        
        // Strict Boundary Checks:
        // We cannot accurately interpolate if the target percent is outside the range of our data points.
        val maxPassing = sorted.first().percentPassing
        val minPassing = sorted.last().percentPassing

        // If target > maxPassing (e.g., target 60%, max passing 50%), we return null.
        if (targetPercent > maxPassing + 0.001) return null
        // If target < minPassing (e.g., target 10%, min passing 15%), we return null (D10 undefined).
        if (targetPercent < minPassing - 0.001) return null

        // Check for exact match first
        val exact = sorted.find { abs(it.percentPassing - targetPercent) < 0.001 }
        if (exact != null) return exact.sizeMm

        // Interpolation
        for (i in 0 until sorted.size - 1) {
            val s1 = sorted[i]
            val s2 = sorted[i+1]
            
            val p1 = s1.percentPassing
            val p2 = s2.percentPassing
            
            // Because sorted descending by size, usually p1 >= p2.
            if (p1 >= targetPercent && p2 <= targetPercent) {
                val d1 = s1.sizeMm
                val d2 = s2.sizeMm
                
                // Log-Linear Interpolation
                // P = m * log(D) + c
                if (abs(p1 - p2) < 0.0001) return d1 // Avoid division by zero
                
                val logD1 = log10(d1)
                val logD2 = log10(d2)
                
                // Formula: log(Dx) = log(D1) + (Target - P1) * (log(D2) - log(D1)) / (P2 - P1)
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
                failed.add(context.getString(R.string.spec_fail_message, limit.sizeMm, String.format("%.1f", actualPassing), limit.minPassing, limit.maxPassing))
            }
        }
        return SpecificationCheckResult(isPassing, failed)
    }

    private fun classifySoil(
        p4: Double, p10: Double, p40: Double, p200: Double,
        d10: Double?, d30: Double?, d60: Double?,
        cu: Double?, cc: Double?, ll: Double, pi: Double
    ): SoilClassificationResult {
        val uscs = getUscsClassification(p4, p200, cu, cc, ll, pi)
        val aashto = getAashtoClassification(p10, p40, p200, ll, pi)
        return SoilClassificationResult(uscs = uscs, aashto = aashto)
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

    private fun getAashtoClassification(p10: Double, p40: Double, p200: Double, ll: Double, pi: Double): AASHTOResult {
        val f = p200
        val giPartial1 = (f - 35).coerceAtLeast(0.0) * (0.2 + 0.005 * (ll - 40))
        val giPartial2 = 0.01 * (f - 15).coerceAtLeast(0.0) * (pi - 10).coerceAtLeast(0.0)
        var gi = giPartial1 + giPartial2
        var group = context.getString(R.string.not_available_abbr)
        var groupDescription = context.getString(R.string.uscs_na_desc) // Default description

        if (f <= 35) {
            when {
                p10 <= 50 && p40 <= 30 && f <= 15 && pi <= 6 -> {
                    group = "A-1-a"
                    groupDescription = context.getString(R.string.desc_stone_fragments)
                }
                p40 <= 50 && f <= 25 && pi <= 6 -> {
                    group = "A-1-b"
                    groupDescription = context.getString(R.string.desc_stone_fragments)
                }
                p40 >= 51 && f <= 10 && pi == 0.0 -> {
                    group = "A-3"
                    groupDescription = context.getString(R.string.desc_fine_sand)
                }
                else -> {
                    if (ll <= 40) {
                        group = if (pi <= 10) "A-2-4" else "A-2-6"
                        groupDescription = context.getString(R.string.desc_silty_clayey_gravel)
                    } else {
                        group = if (pi <= 10) "A-2-5" else "A-2-7"
                        groupDescription = context.getString(R.string.desc_silty_clayey_gravel)
                    }
                }
            }
        } else { // Fines > 35%
            when {
                ll <= 40 -> {
                    group = if (pi <= 10) "A-4" else "A-6"
                    groupDescription = if (pi <= 10) context.getString(R.string.desc_silty_soils) else context.getString(R.string.desc_clayey_soils)
                }
                else -> {
                    group = if (pi <= (ll - 30)) "A-7-5" else "A-7-6"
                    groupDescription = context.getString(R.string.desc_clayey_high_plasticity)
                }
            }
        }

        if (group == "A-2-6" || group == "A-2-7") gi = giPartial2
        if (group.startsWith("A-1") || group == "A-3" || group == "A-2-4" || group == "A-2-5") gi = 0.0
        return AASHTOResult(groupName = group, groupIndex = gi.coerceAtLeast(0.0), descriptionFallback = groupDescription)
    }

    private fun generateAICommentary(
        classification: SoilClassificationResult,
        cu: Double?, cc: Double?,
        gravel: Double, sand: Double, fines: Double
    ): String {
        val sb = StringBuilder()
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