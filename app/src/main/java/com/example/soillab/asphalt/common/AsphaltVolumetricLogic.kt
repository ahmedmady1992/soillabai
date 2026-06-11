package com.example.soillab.asphalt.common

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
            thicknessMm <= 25.4 -> 5.56
            thicknessMm <= 31.8 -> 3.00
            thicknessMm <= 38.1 -> 2.25
            thicknessMm <= 44.4 -> 1.78
            thicknessMm <= 50.8 -> 1.47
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
     * Quantitative Extraction of Bitumen (ASTM D2172)
     */
    fun calculateExtraction(
        w1_sample: Double,
        w2_water: Double,
        w3_dryAgg: Double,
        w4_recoveredFines: Double,
        useAggregateBasis: Boolean = false
    ): Double {
        val moistureFreeMix = w1_sample - w2_water
        val totalDryAgg = w3_dryAgg + w4_recoveredFines
        val bitumenMass = moistureFreeMix - totalDryAgg
        
        if (bitumenMass <= 0) return 0.0
        
        return if (useAggregateBasis) {
            if (totalDryAgg > 0) (bitumenMass / totalDryAgg) * 100.0 else 0.0
        } else {
            if (moistureFreeMix > 0) (bitumenMass / moistureFreeMix) * 100.0 else 0.0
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
     * Solves quadratic equation ax^2 + bx + (c - targetY) = 0
     * Returns the x value within the specified range [minX, maxX]
     */
    fun solveForX(a: Double, b: Double, c: Double, targetY: Double, minX: Double, maxX: Double): Double {
        val cPrime = c - targetY
        val discriminant = b * b - 4 * a * cPrime
        
        if (discriminant < 0) return 0.0

        val x1 = (-b + Math.sqrt(discriminant)) / (2 * a)
        val x2 = (-b - Math.sqrt(discriminant)) / (2 * a)

        return when {
            x1 in minX..maxX -> x1
            x2 in minX..maxX -> x2
            else -> 0.0
        }
    }
}

