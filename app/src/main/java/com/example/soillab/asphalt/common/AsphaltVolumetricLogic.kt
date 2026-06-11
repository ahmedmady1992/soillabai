package com.example.soillab.asphalt.common

import java.util.Locale
import kotlin.math.*

object AsphaltVolumetricLogic {

    /**
     * Calculates Bulk Specific Gravity (Gmb) of a compacted specimen.
     * Gmb = WeightInAir / (WeightSSD - WeightInWater)
     */
    fun calculateGmb(air: Double, water: Double, ssd: Double): Double {
        val volume = ssd - water
        return if (volume > 0) air / volume else 0.0
    }

    /**
     * Calculates Specimen Volume (cc)
     */
    fun calculateSpecimenVolume(ssd: Double, water: Double): Double {
        return (ssd - water).coerceAtLeast(0.0)
    }

    /**
     * Calculates Theoretical Maximum Specific Gravity (Gmm) - Rice Method.
     * Gmm = A / (A - (C - B))  [A: Air weight, B: Pycnometer+Water, C: Pycnometer+Water+Sample]
     */
    fun calculateGmm(sampleInAir: Double, pycWater: Double, pycWaterSample: Double): Double {
        val denom = sampleInAir - (pycWaterSample - pycWater)
        return if (denom > 0) sampleInAir / denom else 0.0
    }

    /**
     * Marshall Stability Thickness Correction Factor (Table from MS-2).
     * Based on sample thickness in mm. Standard is 63.5mm (factor 1.0).
     */
    fun getMarshallCorrectionFactor(thicknessMm: Double): Double {
        return when {
            thicknessMm < 35.0 -> 3.00 // Values below 38mm are interpolated or capped
            thicknessMm <= 38.1 -> 2.25
            thicknessMm <= 41.3 -> 2.00
            thicknessMm <= 44.4 -> 1.78
            thicknessMm <= 47.6 -> 1.62
            thicknessMm <= 50.8 -> 1.47
            thicknessMm <= 54.0 -> 1.32
            thicknessMm <= 57.2 -> 1.19
            thicknessMm <= 60.3 -> 1.09
            thicknessMm <= 63.5 -> 1.00
            thicknessMm <= 66.7 -> 0.93
            thicknessMm <= 69.8 -> 0.86
            thicknessMm <= 73.0 -> 0.81
            thicknessMm <= 76.2 -> 0.76
            else -> 0.70
        }
    }

    /**
     * Marshall Quotient (Stiffness Index)
     * MQ = Stability / Flow
     */
    fun calculateMarshallQuotient(stabilityKn: Double, flowMm: Double): Double {
        return if (flowMm > 0) stabilityKn / flowMm else 0.0
    }

    /**
     * Unit conversion for Stability
     */
    fun convertStability(value: Double, from: String, to: String = "kN"): Double {
        val inKn = when (from.lowercase()) {
            "kg" -> value * 0.00980665
            "lbs" -> value * 0.00444822
            else -> value
        }
        return when (to.lowercase()) {
            "kg" -> inKn / 0.00980665
            "lbs" -> inKn / 0.00444822
            else -> inKn
        }
    }

    /**
     * Unit conversion for Flow
     */
    fun convertFlow(value: Double, from: String, to: String = "mm"): Double {
        val inMm = when (from.lowercase()) {
            "0.25mm", "units" -> value * 0.25
            "inch" -> value * 25.4
            else -> value
        }
        return when (to.lowercase()) {
            "0.25mm", "units" -> inMm / 0.25
            "inch" -> inMm / 25.4
            else -> inMm
        }
    }

    /**
     * Compliance Check against Saudi MOT Specifications (General)
     */
    fun checkMotCompliance(
        traffic: String, // "Heavy", "Medium", "Light"
        stabilityKn: Double,
        flowMm: Double,
        vtm: Double,
        vma: Double,
        vfa: Double
    ): Map<String, Boolean> {
        val minStability = if (traffic == "Heavy") 10.0 else 8.0 // kN
        val flowMin = 2.0
        val flowMax = 4.0
        val vtmMin = 3.0
        val vtmMax = 5.0
        val vmaMin = 14.0
        val vfaMin = 65.0
        val vfaMax = 75.0

        return mapOf(
            "stability" to (stabilityKn >= minStability),
            "flow" to (flowMm in flowMin..flowMax),
            "vtm" to (vtm in vtmMin..vtmMax),
            "vma" to (vma >= vmaMin),
            "vfa" to (vfa in vfaMin..vfaMax)
        )
    }

    /**
     * Volumetric Analysis:
     * VTM (%) = (1 - Gmb/Gmm) * 100
     * VMA (%) = 100 - (Gmb * Ps / Gsb) [Ps: Aggregate weight %, Gsb: Bulk specific gravity of agg]
     * VFA (%) = (VMA - VTM) / VMA * 100
     */
    fun calculateVolumetrics(
        gmb: Double,
        gmm: Double,
        gsb: Double,
        asphaltContent: Double
    ): Triple<Double, Double, Double> {
        if (gmm <= 0 || gsb <= 0) return Triple(0.0, 0.0, 0.0)

        val vtm = (1.0 - (gmb / gmm)) * 100.0
        val aggregateContent = 100.0 - asphaltContent
        val vma = 100.0 - (gmb * aggregateContent / gsb)
        val vfa = if (vma > 0) ((vma - vtm) / vma) * 100.0 else 0.0

        return Triple(vtm, vma, vfa)
    }

    /**
     * Comprehensive Volumetric Analysis (Excel Template Mirror)
     */
    fun calculateDetailedVolumetrics(
        gmb: Double,
        gmm: Double,
        gsb: Double,
        gb: Double,
        pb: Double
    ): MarshallResult {
        if (gmm <= 0 || gsb <= 0 || gb <= 0) return MarshallResult()

        // 1. Air Voids (VTM)
        val vtm = (1.0 - (gmb / gmm)) * 100.0
        
        // 2. Bitumen by Volume (Vb)
        val vb = (pb * gmb) / gb
        
        // 3. Voids in Mineral Aggregate (VMA)
        // VMA = VTM + Vb
        val vma = vtm + vb
        
        // 4. Voids Filled with Asphalt (VFA / VFB)
        val vfa = if (vma > 0) (vb / vma) * 100.0 else 0.0
        
        // 5. Effective Specific Gravity of Aggregate (Gse)
        // Gse = (100 - Pb) / ( (100/Gmm) - (Pb/Gb) )
        val ps = 100.0 - pb
        val gseDenom = (100.0 / gmm) - (pb / gb)
        val gse = if (gseDenom > 0) ps / gseDenom else 0.0
        
        // 6. Absorbed Bitumen (Pba)
        // Pba = 100 * ( (Gse - Gsb) / (Gsb * Gse) ) * Gb
        val pba = if (gsb * gse > 0) 100.0 * ((gse - gsb) / (gsb * gse)) * gb else 0.0
        
        // 7. Effective Bitumen Content (Pbe)
        // Pbe = Pb - (Pba/100 * Ps)
        val pbe = pb - (pba / 100.0 * ps)

        return MarshallResult(
            gmb = gmb,
            gmm = gmm,
            vtm = vtm,
            vma = vma,
            vfa = vfa,
            bitumenByVolume = vb,
            gse = gse,
            pba = pba,
            pbe = pbe
        )
    }

    /**
     * Quantitative Extraction of Bitumen by Centrifuge (ASTM D2172)
     * Pb = ((W1 - W2 - W3) / W1) * 100
     * W1: Initial Mix, W2: Dry Agg, W3: Filler in filter
     */
    fun calculateCentrifugePb(
        w1_mix: Double,
        w2_dryAgg: Double,
        w3_filler: Double,
        useAggregateBasis: Boolean = false
    ): Double {
        if (w1_mix <= 0) return 0.0
        val bitumenMass = w1_mix - (w2_dryAgg + w3_filler)
        if (bitumenMass <= 0) return 0.0
        
        return if (useAggregateBasis) {
            val totalAgg = w2_dryAgg + w3_filler
            if (totalAgg > 0) (bitumenMass / totalAgg) * 100.0 else 0.0
        } else {
            (bitumenMass / w1_mix) * 100.0
        }
    }

    /**
     * Bituminous Spray Rate (ASTM D2995)
     */
    fun calculateSprayRate(
        weightEmpty: Double,
        weightFull: Double,
        lengthCm: Double,
        widthCm: Double
    ): Double {
        val trayAreaM2 = (lengthCm * widthCm) / 10000.0
        val sprayWeightKg = (weightFull - weightEmpty) / 1000.0
        return if (trayAreaM2 > 0) sprayWeightKg / trayAreaM2 else 0.0
    }

    /**
     * Superpave SGC Relative Density (%Gmm)
     * Correction Factor C = Gmb_measured / Gmb_estimated_at_Ndes
     */
    fun calculateSgcRelativeDensity(
        massG: Double,
        measuredGmb: Double,
        gmm: Double,
        heights: List<GyratoryPoint>,
        nDesign: Int
    ): List<GyratoryPoint> {
        if (gmm <= 0 || massG <= 0) return heights
        
        val radiusCm = 7.5 // Standard SGC mold is 150mm diameter
        val areaCm2 = Math.PI * radiusCm * radiusCm
        
        // 1. Find estimated Gmb at N-design
        val hDes = heights.find { it.gyration == nDesign }?.heightMm ?: return heights
        val gmbEstDes = massG / (areaCm2 * (hDes / 10.0)) // h in cm
        
        // 2. Correction factor
        val correctionFactor = if (measuredGmb > 0) measuredGmb / gmbEstDes else 1.0
        
        // 3. Calculate %Gmm for all points
        return heights.map { p ->
            val gmbEst = massG / (areaCm2 * (p.heightMm / 10.0))
            val gmbCorr = gmbEst * correctionFactor
            val pctGmm = (gmbCorr / gmm) * 100.0
            p.copy(percentGmm = pctGmm)
        }
    }

    /**
     * Indirect Tensile Strength (ITS) - ASTM D4867
     */
    fun calculateITS(peakLoadKn: Double, thicknessMm: Double, diameterMm: Double): Double {
        if (thicknessMm <= 0 || diameterMm <= 0) return 0.0
        return (2000.0 * peakLoadKn) / (Math.PI * thicknessMm * diameterMm)
    }

    /**
     * Degree of Saturation - ASTM D4867
     */
    fun calculateSaturation(
        weightAir: Double,
        weightSSD: Double,
        weightInWater: Double,
        gmm: Double
    ): Double {
        if (gmm <= 0) return 0.0
        val gmb = calculateGmb(weightAir, weightInWater, weightSSD)
        val volumeAirVoids = (1.0 - (gmb / gmm)) * (weightAir / gmb)
        val volumeWaterAbsorbed = weightSSD - weightAir
        return if (volumeAirVoids > 0) (volumeWaterAbsorbed / volumeAirVoids) * 100.0 else 0.0
    }

    /**
     * 2nd Order Polynomial Regression Engine (Ordinary Least Squares)
     * Fits y = ax^2 + bx + c
     * Returns Triple(a, b, c)
     */
    fun fitPolynomial(x: List<Double>, y: List<Double>): Triple<Double, Double, Double> {
        if (x.size < 3 || x.size != y.size) return Triple(0.0, 0.0, 0.0)

        var sumX = 0.0; var sumX2 = 0.0; var sumX3 = 0.0; var sumX4 = 0.0
        var sumY = 0.0; var sumXY = 0.0; var sumX2Y = 0.0

        for (i in x.indices) {
            val xi = x[i]; val yi = y[i]
            val x2 = xi * xi
            sumX += xi; sumX2 += x2; sumX3 += x2 * xi; sumX4 += x2 * x2
            sumY += yi; sumXY += xi * yi; sumX2Y += x2 * yi
        }

        val n = x.size.toDouble()

        // Solve system using Cramer's Rule for 3x3 matrix
        // [ sumX4  sumX3  sumX2 ] [ a ]   [ sumX2Y ]
        // [ sumX3  sumX2  sumX  ] [ b ] = [ sumXY  ]
        // [ sumX2  sumX   n     ] [ c ]   [ sumY   ]

        val det = sumX4 * (sumX2 * n - sumX * sumX) - 
                  sumX3 * (sumX3 * n - sumX2 * sumX) + 
                  sumX2 * (sumX3 * sumX - sumX2 * sumX2)

        if (Math.abs(det) < 1e-10) return Triple(0.0, 0.0, 0.0)

        val detA = sumX2Y * (sumX2 * n - sumX * sumX) - 
                   sumX3 * (sumXY * n - sumY * sumX) + 
                   sumX2 * (sumXY * sumX - sumY * sumX2)

        val detB = sumX4 * (sumXY * n - sumY * sumX) - 
                   sumX2Y * (sumX3 * n - sumX2 * sumX) + 
                   sumX2 * (sumX3 * sumY - sumX2 * sumXY)

        val detC = sumX4 * (sumX2 * sumY - sumX * sumXY) - 
                   sumX3 * (sumX3 * sumY - sumX2 * sumXY) + 
                   sumX2Y * (sumX3 * sumX - sumX2 * sumX2)

        return Triple(detA / det, detB / det, detC / det)
    }

    /**
     * Bituminous Binder Content by Ignition Oven Method (ASTM D6307)
     * Pb = ((W1 - W2) / W1) * 100 - Cf
     */
    fun calculateIgnitionExtraction(
        w1_initialMix: Double,
        w2_finalAgg: Double,
        calibrationFactor: Double = 0.0
    ): Double {
        if (w1_initialMix <= 0) return 0.0
        val rawPb = ((w1_initialMix - w2_finalAgg) / w1_initialMix) * 100.0
        return max(0.0, rawPb - calibrationFactor)
    }

    /**
     * Combined Bulk Specific Gravity (Gsb) of an aggregate blend.
     * Uses weighted harmonic mean.
     * components: List of Pair(Percentage, Specific Gravity)
     */
    fun calculateCombinedGsb(components: List<Pair<Double, Double>>): Double {
        var denom = 0.0
        var totalPct = 0.0
        components.forEach { (pct, gs) ->
            if (gs > 0) {
                denom += (pct / gs)
                totalPct += pct
            }
        }
        return if (denom > 0) totalPct / denom else 0.0
    }

    /**
     * Combined Absorption of an aggregate blend.
     * Uses weighted arithmetic mean.
     * components: List of Pair(Percentage, Absorption %)
     */
    fun calculateCombinedAbsorption(components: List<Pair<Double, Double>>): Double {
        var sum = 0.0
        var totalPct = 0.0
        components.forEach { (pct, abs) ->
            sum += (pct * abs)
            totalPct += pct
        }
        return if (totalPct > 0) sum / totalPct else 0.0
    }

    /**
     * Professional analysis of Bitumen Content against JMF.
     */
    fun analyzeBitumenCompliance(
        actualPb: Double,
        targetPb: Double,
        tolerance: Double = 0.3
    ): Pair<Boolean, String> {
        val diff = actualPb - targetPb
        val isPassing = abs(diff) <= tolerance
        val status = if (isPassing) "✅ PASS" else "❌ FAIL"
        val msg = "$status (Diff: ${String.format(Locale.US, "%.2f%%", diff)})"
        return isPassing to msg
    }

    /**
     * Solves quadratic equation ax^2 + bx + (c - targetY) = 0
     * Returns the x value within the specified range [minX, maxX]
     */
    fun solveForX(a: Double, b: Double, c: Double, targetY: Double, minX: Double, maxX: Double): Double {
        val cPrime = c - targetY
        val discriminant = b * b - 4 * a * cPrime
        
        if (discriminant < 0) return 0.0

        val x1 = (-b + sqrt(discriminant)) / (2 * a)
        val x2 = (-b - sqrt(discriminant)) / (2 * a)

        return when {
            x1 in minX..maxX -> x1
            x2 in minX..maxX -> x2
            else -> 0.0
        }
    }
}

