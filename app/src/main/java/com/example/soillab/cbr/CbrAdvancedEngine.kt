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
     * This is the main calculation entry point. It takes the test parameters and raw UI data.
     * @param test The CbrTest entity containing all parameters.
     * @param rawPoints The list of data points with RAW dial readings (not loads).
     * @param loadFactor The single, validated factor (either from calibration or proving ring) to apply.
     * @return An [AdvancedCbrResult] containing all computed values.
     */
    fun compute(test: CbrTest, rawPoints: List<CBRDataPoint>, loadFactor: Double): AdvancedCbrResult {
        // Step 1: Apply the load factor to the raw dial readings to get the actual loads.
        val calibratedPoints = rawPoints.map {
            it.copy(load = it.load * loadFactor)
        }

        // Step 2: Use the unified CBRCalculator for the core calculation logic.
        val params = CBRTestParameters(
            refLoad25 = "13.34",
            refLoad50 = "20.01"
        )
        // --- FIXED: The new calculate function returns a single result object ---
        val calcResult = CBRCalculator.calculate(calibratedPoints, params)

        // Step 3: Compute additional values like swell percentage
        val swellPercent = test.initialSwellReading.toDoubleOrNull()?.let { initial ->
            test.finalSwellReading.toDoubleOrNull()?.let { final ->
                calculateSwell(initial, final)
            }
        }

        // Step 4: Assemble the comprehensive result object
        return AdvancedCbrResult(
            loadAt2_5 = calcResult.stressAt2_5,
            loadAt5_0 = calcResult.stressAt5_0,
            cbrAt2_5 = calcResult.cbrAt2_5,
            cbrAt5_0 = calcResult.cbrAt5_0,
            finalCbrValue = calcResult.finalCbrValue,
            isCorrected = calcResult.isCorrected,
            // --- FIXED: Accessing insights from the new result object ---
            insights = calcResult.insights,
            correctedPoints = calcResult.correctedPoints,
            calibratedPoints = calibratedPoints,
            calculatedSwellPercent = swellPercent
        )
    }

    private fun calculateSwell(initial: Double, final: Double): Double {
        // As per ASTM D1883, specimen height is approx 4.584 in (116.43 mm).
        // A common lab practice uses the mould height of 127.3 mm as the initial height.
        val specimenHeightMm = 116.43
        if (specimenHeightMm <= 0) return 0.0
        // The difference in dial readings (in mm) divided by initial height.
        return ((final - initial) / specimenHeightMm).coerceAtLeast(0.0) * 100.0
    }
}
