package com.example.soillab.cbr

import kotlin.math.log10
import kotlin.math.pow

// --- A comprehensive result object for a single CBR test calculation. ---
// This is the single source of truth for calculation results.
data class CBRCalculationResult(
    val stressAt2_5: Double,
    val stressAt5_0: Double,
    val cbrAt2_5: Double,
    val cbrAt5_0: Double,
    val finalCbrValue: Double,
    val isCorrected: Boolean,
    val insights: List<String>,
    val correctedPoints: List<CBRDataPoint>
)


// --- Main Calculation Engine ---

object CBRCalculator {

    private const val PENETRATION_2_5_MM = 2.5
    private const val PENETRATION_5_0_MM = 5.0

    fun calculate(
        points: List<CBRDataPoint>,
        params: CBRTestParameters
    ): CBRCalculationResult {

        val refLoad25 = params.refLoad25.toDoubleOrNull() ?: 13.34
        val refLoad50 = params.refLoad50.toDoubleOrNull() ?: 20.01

        val (correctedPoints, isCorrectionApplied, correctionInsight) = applyZeroCorrection(points)

        val loadAt2_5 = getLoadAtPenetration(correctedPoints, PENETRATION_2_5_MM)
        val loadAt5_0 = getLoadAtPenetration(correctedPoints, PENETRATION_5_0_MM)

        // Handle cases where interpolation is not possible
        if (loadAt2_5 == null || loadAt5_0 == null) {
            val insight = "Could not determine load at standard penetrations. Check data range."
            return CBRCalculationResult(
                stressAt2_5 = 0.0, stressAt5_0 = 0.0, cbrAt2_5 = 0.0, cbrAt5_0 = 0.0,
                finalCbrValue = 0.0, isCorrected = isCorrectionApplied,
                insights = listOfNotNull(correctionInsight, insight),
                correctedPoints = correctedPoints
            )
        }

        val cbrAt2_5 = (loadAt2_5 / refLoad25) * 100
        val cbrAt5_0 = (loadAt5_0 / refLoad50) * 100

        val (finalCbr, cbrSelectionInsight) = selectFinalCBR(cbrAt2_5, cbrAt5_0)

        val insights = listOfNotNull(correctionInsight, cbrSelectionInsight)

        return CBRCalculationResult(
            stressAt2_5 = loadAt2_5,
            stressAt5_0 = loadAt5_0,
            cbrAt2_5 = cbrAt2_5,
            cbrAt5_0 = cbrAt5_0,
            finalCbrValue = finalCbr,
            isCorrected = isCorrectionApplied,
            insights = insights,
            correctedPoints = correctedPoints
        )
    }

    private fun applyZeroCorrection(
        originalPoints: List<CBRDataPoint>
    ): Triple<List<CBRDataPoint>, Boolean, String?> {
        if (originalPoints.size < 3) {
            return Triple(originalPoints, false, "Not enough data for curve correction.")
        }

        // Find the point of maximum slope (inflection point of the concave curve)
        var maxSlope = -1.0
        var inflectionIndex = 0
        for (i in 1 until originalPoints.size) {
            val p1 = originalPoints[i - 1]
            val p2 = originalPoints[i]
            val dx = p2.penetration - p1.penetration
            if (dx > 0) {
                val slope = (p2.load - p1.load) / dx
                if (slope > maxSlope) {
                    maxSlope = slope
                    inflectionIndex = i -1 // The start of the segment with max slope
                } else {
                    // As soon as the slope decreases, we've found our tangent
                    break
                }
            }
        }
        
        // If the max slope is at the beginning, the curve is convex, no correction needed.
        if (inflectionIndex == 0) {
            val p0 = originalPoints[0]
            val p1 = originalPoints[1]
            val firstSlope = (p1.load - p0.load) / (p1.penetration - p0.penetration)
            if (maxSlope <= firstSlope) {
                 return Triple(originalPoints, false, "Initial curve is convex. No correction applied.")
            }
        }

        if (maxSlope <= 0) return Triple(originalPoints, false, "Cannot correct with a non-positive slope.")

        // Correct the origin by extending the tangent to the x-axis
        val tangentPoint = originalPoints[inflectionIndex]
        val xOffset = tangentPoint.penetration - (tangentPoint.load / maxSlope)

        if (xOffset <= 0) return Triple(originalPoints, false, "Correction not applied as new origin is not positive.")

        val correctedPoints = originalPoints.map {
            it.copy(penetration = it.penetration - xOffset)
        }.filter { it.penetration >= -0.01 } // Keep a small tolerance

        val insight = "Curve corrected for initial concavity. New zero established at ${"%.2f".format(xOffset)} mm."
        return Triple(correctedPoints, true, insight)
    }

    private fun getLoadAtPenetration(points: List<CBRDataPoint>, targetPenetration: Double): Double? {
        if (points.isEmpty()) return null
        
        // Find the two points that bracket the target penetration
        for (i in 1 until points.size) {
            val p1 = points[i - 1]
            val p2 = points[i]
            if (p1.penetration <= targetPenetration && p2.penetration >= targetPenetration) {
                // Linear interpolation
                if (p2.penetration == p1.penetration) return p1.load
                val ratio = (targetPenetration - p1.penetration) / (p2.penetration - p1.penetration)
                return p1.load + ratio * (p2.load - p1.load)
            }
        }
        // If target is beyond the range of data, return null.
        return null
    }

    private fun selectFinalCBR(cbr2_5: Double, cbr5_0: Double): Pair<Double, String> {
        return if (cbr5_0 > cbr2_5) {
            val insight = "CBR @ 5.0mm is higher. Per standards, test should be repeated. Using 5.0mm value."
            Pair(cbr5_0, insight)
        } else {
            val insight = "CBR @ 2.5mm is the controlling value."
            Pair(cbr2_5, insight)
        }
    }
}


// --- Design CBR Calculation Logic ---

object DesignCbrCalculator {

    data class SpecimenResult(
        val achievedDryDensity: Double,
        val cbrValue: Double
    )

    fun calculate(results: List<SpecimenResult>, targetDryDensity: Double): Double? {
        if (results.size < 2) return null

        val sortedResults = results.sortedBy { it.achievedDryDensity }

        // Find the two specimen results that bracket the target density
        for (i in 0 until sortedResults.size - 1) {
            val p1 = sortedResults[i]
            val p2 = sortedResults[i + 1]

            if (targetDryDensity >= p1.achievedDryDensity && targetDryDensity <= p2.achievedDryDensity) {
                // Interpolate on a semi-log plot (log for CBR value)
                val logCbr1 = log10(p1.cbrValue)
                val logCbr2 = log10(p2.cbrValue)

                val densityRange = p2.achievedDryDensity - p1.achievedDryDensity
                if (densityRange == 0.0) return p1.cbrValue // Avoid division by zero

                val ratio = (targetDryDensity - p1.achievedDryDensity) / densityRange
                val interpolatedLogCbr = logCbr1 + ratio * (logCbr2 - logCbr1)

                return 10.0.pow(interpolatedLogCbr)
            }
        }
        // If target density is outside the range of the tested specimens.
        return null
    }
}
