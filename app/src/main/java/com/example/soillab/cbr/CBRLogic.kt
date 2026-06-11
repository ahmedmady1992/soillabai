package com.example.soillab.cbr

import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.max

// --- A comprehensive result object for a single CBR test calculation. ---
data class CBRCalculationResult(
    val stressAt2_5: Double,
    val stressAt5_0: Double,
    val cbrAt2_5: Double,
    val cbrAt5_0: Double,
    val finalCbrValue: Double,
    val isCorrected: Boolean,
    val correctionOffset: Double,
    val needsRetest: Boolean,
    val insights: List<String>,
    val correctedPoints: List<CBRDataPoint>
)


// --- Main Calculation Engine ---

object CBRCalculator {

    private const val PENETRATION_2_5_MM = 2.54 // ASTM Standard
    private const val PENETRATION_5_0_MM = 5.08 // ASTM Standard

    fun calculate(
        points: List<CBRDataPoint>,
        params: CBRTestParameters
    ): CBRCalculationResult {

        val refLoad25 = params.refLoad25.toDoubleOrNull() ?: 13.2
        val refLoad50 = params.refLoad50.toDoubleOrNull() ?: 19.8

        val (correctedPoints, isCorrectionApplied, correctionOffset, correctionInsight) = applyZeroCorrection(points)

        val loadAt2_5 = getLoadAtPenetration(correctedPoints, PENETRATION_2_5_MM)
        val loadAt5_0 = getLoadAtPenetration(correctedPoints, PENETRATION_5_0_MM)

        // Handle cases where interpolation is not possible
        if (loadAt2_5 == null || loadAt5_0 == null) {
            val insight = "Could not determine load at standard penetrations. Check data range."
            return CBRCalculationResult(
                stressAt2_5 = 0.0, stressAt5_0 = 0.0, cbrAt2_5 = 0.0, cbrAt5_0 = 0.0,
                finalCbrValue = 0.0, isCorrected = isCorrectionApplied, correctionOffset = correctionOffset,
                needsRetest = false,
                insights = listOfNotNull(correctionInsight, insight),
                correctedPoints = correctedPoints
            )
        }

        val cbrAt2_5 = (loadAt2_5 / refLoad25) * 100.0
        val cbrAt5_0 = (loadAt5_0 / refLoad50) * 100.0

        val finalCbr = max(cbrAt2_5, cbrAt5_0)
        val needsRetest = cbrAt5_0 > cbrAt2_5
        
        val cbrSelectionInsight = if (needsRetest) {
            "CBR at 5.08mm is higher than at 2.54mm. Retest is recommended. Using maximum value."
        } else {
            "CBR at 2.54mm is the controlling value."
        }

        val insights = listOfNotNull(correctionInsight, cbrSelectionInsight)

        return CBRCalculationResult(
            stressAt2_5 = loadAt2_5,
            stressAt5_0 = loadAt5_0,
            cbrAt2_5 = cbrAt2_5,
            cbrAt5_0 = cbrAt5_0,
            finalCbrValue = finalCbr,
            isCorrected = isCorrectionApplied,
            correctionOffset = correctionOffset,
            needsRetest = needsRetest,
            insights = insights,
            correctedPoints = correctedPoints
        )
    }

    private fun applyZeroCorrection(
        originalPoints: List<CBRDataPoint>
    ): DataCorrectionResult {
        if (originalPoints.size < 3) {
            return DataCorrectionResult(originalPoints, false, 0.0, "Not enough data for curve correction.")
        }

        val sortedPoints = originalPoints.sortedBy { it.penetration }

        // Find the point of maximum slope (inflection point of the concave curve)
        var maxSlope = 0.0
        var inflectionIndex = 0
        for (i in 1 until sortedPoints.size) {
            val p1 = sortedPoints[i - 1]
            val p2 = sortedPoints[i]
            val dx = p2.penetration - p1.penetration
            if (dx > 0) {
                val slope = (p2.load - p1.load) / dx
                if (slope > maxSlope) {
                    maxSlope = slope
                    inflectionIndex = i - 1
                }
            }
        }
        
        if (maxSlope <= 0) return DataCorrectionResult(sortedPoints, false, 0.0, "Cannot correct with a non-positive slope.")

        // Correct the origin by extending the tangent to the x-axis
        val tangentPoint = sortedPoints[inflectionIndex]
        val xOffset = tangentPoint.penetration - (tangentPoint.load / maxSlope)

        // Threshold for correction (typically if offset > 0.1 mm)
        if (xOffset <= 0.1) return DataCorrectionResult(sortedPoints, false, 0.0, "Initial curve is convex. No correction applied.")

        val correctedPoints = sortedPoints.map {
            it.copy(penetration = it.penetration - xOffset)
        }.filter { it.penetration >= -0.01 }

        val insight = "Curve corrected for initial concavity. New zero established at ${"%.2f".format(xOffset)} mm."
        return DataCorrectionResult(correctedPoints, true, xOffset, insight)
    }

    data class DataCorrectionResult(
        val points: List<CBRDataPoint>,
        val isApplied: Boolean,
        val offset: Double,
        val insight: String?
    )

    private fun getLoadAtPenetration(points: List<CBRDataPoint>, targetPenetration: Double): Double? {
        if (points.isEmpty()) return null
        
        for (i in 1 until points.size) {
            val p1 = points[i - 1]
            val p2 = points[i]
            if (p1.penetration <= targetPenetration && p2.penetration >= targetPenetration) {
                if (p2.penetration == p1.penetration) return p1.load
                val ratio = (targetPenetration - p1.penetration) / (p2.penetration - p1.penetration)
                return p1.load + ratio * (p2.load - p1.load)
            }
        }
        return null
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

        for (i in 0 until sortedResults.size - 1) {
            val p1 = sortedResults[i]
            val p2 = sortedResults[i + 1]

            if (targetDryDensity >= p1.achievedDryDensity && targetDryDensity <= p2.achievedDryDensity) {
                val logCbr1 = log10(p1.cbrValue)
                val logCbr2 = log10(p2.cbrValue)

                val densityRange = p2.achievedDryDensity - p1.achievedDryDensity
                if (densityRange == 0.0) return p1.cbrValue

                val ratio = (targetDryDensity - p1.achievedDryDensity) / densityRange
                val interpolatedLogCbr = logCbr1 + ratio * (logCbr2 - logCbr1)

                return 10.0.pow(interpolatedLogCbr)
            }
        }
        return null
    }
}
