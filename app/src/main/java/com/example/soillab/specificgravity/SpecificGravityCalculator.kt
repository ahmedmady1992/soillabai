package com.example.soillab.specificgravity

import kotlin.math.abs

object SpecificGravityCalculator {

    /**
     * Performs Specific Gravity (Gs) calculation for fine-grained soils
     * according to ASTM D854 (Pycnometer Method).
     */
    fun calculate(w1: Double?, w2: Double?, w3: Double?, w4: Double?, temp: Double?): GsResult? {
        if (w1 == null || w2 == null || w3 == null || w4 == null || temp == null) {
            return null
        }

        val warnings = mutableListOf<String>()

        if (w1 <= 0 || w2 <= 0 || w3 <= 0 || w4 <= 0) {
            warnings.add("All mass values must be positive.")
        }
        val massOfSoil = w2 - w1
        if (massOfSoil <= 0) {
            warnings.add("Mass of Soil (W2 - W1) must be positive.")
        }

        if (w3 < w2) {
            warnings.add("Warning: Mass of (Pycnometer + Soil + Water) is less than (Pycnometer + Soil). Check for measurement errors.")
        }
        
        if (warnings.isNotEmpty()) {
            return GsResult(
                specificGravityAt20C = 0.0, 
                massOfSoil = massOfSoil, 
                specificGravityAtTempT = 0.0, 
                testTemperature = temp, 
                correctionFactorK = 0.0, 
                warnings = warnings
            )
        }

        val denominator = (w2 - w1) - (w3 - w4)
        if (abs(denominator) < 1e-9) {
            warnings.add("Calculation failed: Division by zero. Check inputs, (W2-W1) cannot equal (W3-W4).")
            return GsResult(
                specificGravityAt20C = 0.0, 
                massOfSoil = massOfSoil, 
                specificGravityAtTempT = 0.0, 
                testTemperature = temp, 
                correctionFactorK = 0.0, 
                warnings = warnings
            )
        }

        val gsAtTempT = massOfSoil / denominator
        val k = getCorrectionFactorK(temp)
        val gsAt20C = gsAtTempT * k

        if (gsAt20C !in 2.0..3.5) {
            warnings.add("Warning: Resulting Gs (${"%.3f".format(gsAt20C)}) is outside typical range (2.0-3.5).")
        }

        return GsResult(
            specificGravityAt20C = gsAt20C,
            massOfSoil = massOfSoil,
            specificGravityAtTempT = gsAtTempT,
            testTemperature = temp,
            correctionFactorK = k,
            warnings = warnings
        )
    }

    /**
     * Performs Specific Gravity (Gs) calculation for coarse aggregate
     * according to ASTM C127.
     * 
     * A = Mass of oven-dry sample in air (massDry)
     * B = Mass of SSD sample in air (massSSD)
     * C = Mass of saturated sample in water (massSubmerged)
     */
    fun calculateCoarse(massDry: Double?, massSSD: Double?, massSubmerged: Double?): GsResult? {
        if (massDry == null || massSSD == null || massSubmerged == null) return null

        val warnings = mutableListOf<String>()
        val a = massDry
        val b = massSSD
        val c = massSubmerged

        if (a <= 0 || b <= 0 || c <= 0) {
             warnings.add("All mass values must be positive.")
             return GsResult(warnings = warnings)
        }
        
        if (b < a) {
            warnings.add("Warning: SSD Mass should generally be greater than or equal to Dry Mass.")
        }
        
        if (b <= c) {
             warnings.add("Error: SSD Mass must be greater than Submerged Mass.")
             return GsResult(warnings = warnings)
        }

        val volumeWaterDisplaced = b - c // Volume of aggregate + permeable pores
        val volumeImpermeable = a - c    // Volume of aggregate solids (excluding permeable pores) for Apparent SG

        // Bulk Specific Gravity (Oven-Dry) = A / (B - C)
        val bulkSg = a / volumeWaterDisplaced

        // Bulk Specific Gravity (SSD) = B / (B - C)
        val bulkSgSsd = b / volumeWaterDisplaced

        // Apparent Specific Gravity = A / (A - C)
        val apparentSg = if (volumeImpermeable > 0) a / volumeImpermeable else 0.0

        // Absorption (%) = [(B - A) / A] * 100
        val absorption = ((b - a) / a) * 100

        return GsResult(
            // Use Apparent SG or Bulk Dry as the "main" Gs depending on interpretation, 
            // but for C127 usually Bulk Dry is the primary for mix design, Apparent for other things.
            // We'll store Bulk Dry in specificGravityAt20C for backward compatibility if needed, 
            // but the UI will display the specific fields.
            specificGravityAt20C = bulkSg, 
            massOfSoil = a,
            specificGravityAtTempT = bulkSg, // No temp correction typically applied this way for C127
            testTemperature = 20.0,
            correctionFactorK = 1.0,
            
            bulkSpecificGravity = bulkSg,
            bulkSpecificGravitySSD = bulkSgSsd,
            apparentSpecificGravity = apparentSg,
            absorptionPercent = absorption,

            warnings = warnings
        )
    }

    private fun getCorrectionFactorK(temperature: Double): Double {
        val temps = listOf(18.0, 20.0, 22.0, 24.0, 26.0, 28.0, 30.0)
        val factors = listOf(1.0004, 1.0000, 0.9995, 0.9990, 0.9984, 0.9978, 0.9971)

        if (temperature <= temps.first()) return factors.first()
        if (temperature >= temps.last()) return factors.last()

        val index = temps.indexOfFirst { it >= temperature }
        if (index == -1 || temps[index] == temperature) {
            return factors[if (index == -1) temps.size -1 else index]
        }

        val t1 = temps[index - 1]
        val t2 = temps[index]
        val k1 = factors[index - 1]
        val k2 = factors[index]
        return k1 + (temperature - t1) * (k2 - k1) / (t2 - t1)
    }
}
