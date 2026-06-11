package com.example.soillab.specificgravity

import kotlin.math.*

object SpecificGravityCalculator {

    /**
     * Performs Specific Gravity (Gs) calculation for fine-grained soils
     * supporting multiple trials and temperature correction.
     */
    fun calculateStandard(trials: List<GsFineSoilData>): GsResult {
        val validResults = trials.mapNotNull { trial ->
            calculateSingle(
                w4 = trial.massPycnometerWater.toDoubleOrNull(),
                w3 = trial.massPycnometerSoilWater.toDoubleOrNull(),
                w2 = trial.massPycnometerSoil.toDoubleOrNull(),
                w1 = trial.massPycnometer.toDoubleOrNull(),
                temp = trial.temperature
            )
        }

        if (validResults.isEmpty()) return GsResult(warnings = listOf("No valid trials to calculate."))

        val avgGs20 = validResults.map { it.specificGravityAt20C }.average()
        val avgMass = validResults.map { it.massOfSoil }.average()
        
        // Standard Deviation for quality check
        val stdDev = if (validResults.size > 1) {
            val sumSq = validResults.sumOf { (it.specificGravityAt20C - avgGs20).pow(2) }
            sqrt(sumSq / (validResults.size - 1))
        } else 0.0

        val warnings = mutableListOf<String>()
        if (stdDev > 0.02) warnings.add("High variation between trials (Std Dev > 0.02). Check measurements.")
        if (avgGs20 !in 2.4..3.0) warnings.add("Gs result is outside typical range for inorganic soils (2.4-3.0).")

        return GsResult(
            specificGravityAt20C = (avgGs20 * 1000.0).roundToInt() / 1000.0,
            massOfSoil = (avgMass * 10.0).roundToInt() / 10.0,
            standardDeviation = (stdDev * 10000.0).roundToInt() / 10000.0,
            warnings = warnings
        )
    }

    private fun calculateSingle(w4: Double?, w3: Double?, w2: Double?, w1: Double?, temp: Double): GsResult? {
        if (w4 == null || w3 == null || w2 == null || w1 == null) return null
        
        val massSoil = w2 - w1
        val denominator = massSoil - (w3 - w4)
        
        if (denominator <= 0 || massSoil <= 0) return null
        
        val gsAtT = massSoil / denominator
        val k = getCorrectionFactorK(temp)
        val gsAt20 = gsAtT * k
        
        return GsResult(
            specificGravityAt20C = gsAt20,
            massOfSoil = massSoil,
            specificGravityAtTempT = gsAtT,
            testTemperature = temp,
            correctionFactorK = k
        )
    }

    /**
     * Performs Specific Gravity (Gs) calculation for coarse aggregate
     * according to ASTM C127.
     */
    fun calculateCoarse(massDry: Double?, massSSD: Double?, massSubmerged: Double?): GsResult? {
        if (massDry == null || massSSD == null || massSubmerged == null) return null

        val warnings = mutableListOf<String>()
        val a = massDry
        val b = massSSD
        val c = massSubmerged

        if (a <= 0 || b <= 0 || c <= 0 || b <= c) {
             return GsResult(warnings = listOf("Invalid mass values for coarse Gs."))
        }
        
        val bulkSg = a / (b - c)
        val bulkSgSsd = b / (b - c)
        val apparentSg = a / (a - c)
        val absorption = ((b - a) / a) * 100

        return GsResult(
            specificGravityAt20C = (apparentSg * 1000.0).roundToInt() / 1000.0, 
            massOfSoil = a,
            bulkSpecificGravity = (bulkSg * 1000.0).roundToInt() / 1000.0,
            bulkSpecificGravitySSD = (bulkSgSsd * 1000.0).roundToInt() / 1000.0,
            apparentSpecificGravity = (apparentSg * 1000.0).roundToInt() / 1000.0,
            absorptionPercent = (absorption * 100.0).roundToInt() / 100.0,
            warnings = warnings
        )
    }

    private fun getCorrectionFactorK(temperature: Double): Double {
        // ASTM D854 Temperature Correction Factors for Water
        val temps = listOf(15.0, 16.0, 17.0, 18.0, 19.0, 20.0, 21.0, 22.0, 23.0, 24.0, 25.0, 26.0, 27.0, 28.0, 29.0, 30.0)
        val factors = listOf(1.0009, 1.0007, 1.0006, 1.0004, 1.0002, 1.0000, 0.9998, 0.9996, 0.9993, 0.9991, 0.9989, 0.9986, 0.9983, 0.9980, 0.9977, 0.9974)

        if (temperature <= temps.first()) return factors.first()
        if (temperature >= temps.last()) return factors.last()

        val index = temps.indexOfFirst { it >= temperature }
        if (index == -1 || temps[index] == temperature) return factors[index.coerceAtLeast(0)]

        val t1 = temps[index - 1]; val t2 = temps[index]
        val k1 = factors[index - 1]; val k2 = factors[index]
        return k1 + (temperature - t1) * (k2 - k1) / (t2 - t1)
    }
}
