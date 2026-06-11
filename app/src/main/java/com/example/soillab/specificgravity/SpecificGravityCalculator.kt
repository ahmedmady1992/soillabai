package com.example.soillab.specificgravity

import kotlin.math.*

object SpecificGravityCalculator {

    /**
     * Performs Specific Gravity (Gs) calculation for fine-grained soils
     * strictly according to ASTM D854 with 20°C temperature correction.
     */
    fun calculateStandard(trials: List<GsFineSoilData>): GsResult? {
        val validResults = trials.mapNotNull { trial ->
            val w1 = trial.massPycnometer.toDoubleOrNull() ?: return@mapNotNull null
            val w2 = trial.massPycnometerSoil.toDoubleOrNull() ?: return@mapNotNull null
            val w3 = trial.massPycnometerSoilWater.toDoubleOrNull() ?: return@mapNotNull null
            val w4 = trial.massPycnometerWater.toDoubleOrNull() ?: return@mapNotNull null
            val temp = trial.temperature

            // ASTM Sanity Checks: Ms = W2 - W1
            if (w2 <= w1 || w3 <= w2 || w4 <= w1) return@mapNotNull null

            val ms = w2 - w1
            val denominator = ms + w4 - w3
            
            if (denominator <= 0 || ms <= 0) return@mapNotNull null
            
            val gsAtT = ms / denominator
            val k = getTemperatureCorrectionFactor(temp)
            val gsAt20 = gsAtT * k
            
            gsAt20
        }

        if (validResults.isEmpty()) return null

        val averageGs = validResults.average()
        
        // Standard Deviation for quality check
        val stdDev = if (validResults.size > 1) {
            val sumSq = validResults.sumOf { (it - averageGs).pow(2) }
            sqrt(sumSq / (validResults.size - 1))
        } else 0.0

        return GsResult(
            specificGravityAt20C = averageGs,
            standardDeviation = stdDev
        )
    }

    /**
     * ASTM D854 Table 2: Temperature Correction Factor (K)
     * Corrects Gs measured at Test Temperature (T) to 20°C.
     */
    fun getTemperatureCorrectionFactor(temp: Double): Double {
        return when {
            temp < 15.5 -> 1.0010
            temp < 16.5 -> 1.0009
            temp < 17.5 -> 1.0007
            temp < 18.5 -> 1.0004
            temp < 19.5 -> 1.0002
            temp < 20.5 -> 1.0000 // Standard 20°C
            temp < 21.5 -> 0.9998
            temp < 22.5 -> 0.9996
            temp < 23.5 -> 0.9993
            temp < 24.5 -> 0.9991
            temp < 25.5 -> 0.9989
            temp < 26.5 -> 0.9986
            temp < 27.5 -> 0.9983
            temp < 28.5 -> 0.9980
            temp < 29.5 -> 0.9977
            else -> 0.9974
        }
    }

    /**
     * Performs Specific Gravity (Gs) calculation for coarse aggregate
     * according to ASTM C127.
     */
    fun calculateCoarse(massDry: Double?, massSSD: Double?, massSubmerged: Double?): GsResult? {
        if (massDry == null || massSSD == null || massSubmerged == null) return null
        if (massDry <= 0 || massSSD <= 0 || massSubmerged <= 0 || massSSD <= massSubmerged) return null
        
        val bulkSg = massDry / (massSSD - massSubmerged)
        val bulkSgSsd = massSSD / (massSSD - massSubmerged)
        val apparentSg = massDry / (massDry - massSubmerged)
        val absorption = ((massSSD - massDry) / massDry) * 100.0

        return GsResult(
            specificGravityAt20C = apparentSg, 
            bulkSpecificGravity = bulkSg,
            bulkSpecificGravitySSD = bulkSgSsd,
            apparentSpecificGravity = apparentSg,
            absorptionPercent = absorption
        )
    }
}
