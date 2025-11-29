package com.example.soillab.cbr


// This is a new, enhanced result model that includes more details
// It is NOT stored in the database directly
data class AdvancedCbrResult(
    val loadAt2_5: Double,
    val loadAt5_0: Double,
    val cbrAt2_5: Double,
    val cbrAt5_0: Double,
    val finalCbrValue: Double,
    val isCorrected: Boolean,
    val insights: List<String>,
    val correctedPoints: List<CBRDataPoint>?,
    val calibratedPoints: List<CBRDataPoint>? = null, // The final points after all factors
    val calculatedSwellPercent: Double?
)


object CbrAdvancedEngine {

    /**
     * --- REFACTORED (TASK #1): Engine is now the Single Source of Truth for load calcs ---
     * This is the main calculation entry point. It takes the test parameters and raw UI data.
     * @param test The CbrTest entity containing all parameters.
     * @param rawPoints The list of data points with RAW dial readings (not loads).
     * @param loadFactor The single, validated factor (either from calibration or proving ring) to apply.
     * @return An [AdvancedCbrResult] containing all computed values.
     */
    fun compute(test: CbrTest, rawPoints: List<CBRDataPoint>, loadFactor: Double): AdvancedCbrResult {
        // Step 1: Apply the load factor to the raw dial readings to get the actual loads.
        // This is now the ONLY place this multiplication happens.
        val calibratedPoints = rawPoints.map {
            it.copy(load = it.load * loadFactor)
        }

        // Step 2: Use the legacy CBRCalculator for the core curve correction and CBR calculation logic.
        // This preserves the existing calculation algorithm for backward compatibility.
        val params = CBRTestParameters(
            provingRingFactor = test.provingRingFactor, // Kept for legacy data model
            // --- FIXED: Pass the original String values as expected by the constructor ---
            refLoad25 = test.refLoad25,
            refLoad50 = test.refLoad50
        )
        val (calcResult, correctedPoints) = CBRCalculator.calculate(calibratedPoints, params)
        
        // Step 3: Compute additional values like swell percentage
        val swellPercent = test.swellInitialDial?.let { initial ->
            test.swellFinalDial?.let { final ->
                calculateSwell(initial, final)
            }
        }

        // Step 4: Assemble the comprehensive result object
        return AdvancedCbrResult(
            // Use calculated values, with fallbacks for safety
            loadAt2_5 = calcResult?.loadAt2_5 ?: 0.0,
            loadAt5_0 = calcResult?.loadAt5_0 ?: 0.0,
            cbrAt2_5 = calcResult?.cbrAt2_5 ?: 0.0,
            cbrAt5_0 = calcResult?.cbrAt5_0 ?: 0.0,
            finalCbrValue = calcResult?.finalCbrValue ?: 0.0,
            isCorrected = calcResult?.isCorrected ?: false,
            insights = calcResult?.insights ?: emptyList(),
            
            // Include the final, corrected points for charting
            correctedPoints = correctedPoints,
            calibratedPoints = calibratedPoints,
            
            // Include newly calculated advanced data
            calculatedSwellPercent = swellPercent
        )
    }

    private fun calculateSwell(initial: Double, final: Double): Double {
        val specimenHeightMm = 127.3 // Standard specimen height
        // Ensure we don't divide by zero and the result is non-negative
        if (specimenHeightMm <= 0) return 0.0
        return ((final - initial) / specimenHeightMm).coerceAtLeast(0.0) * 100.0
    }
}
