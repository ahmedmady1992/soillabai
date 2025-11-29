package com.example.soillab.cbr

import kotlin.math.log10
import kotlin.math.pow

object CBRCalculator {

    private const val PENETRATION_2_5_MM = 2.5
    private const val PENETRATION_5_0_MM = 5.0

    fun calculate(
        points: List<CBRDataPoint>,
        params: CBRTestParameters
    ): Pair<CBRCalculationResult?, List<CBRDataPoint>?> {
        if (points.size < 2) return Pair(null, null)

        val refLoad25 = params.refLoad25.toDoubleOrNull() ?: 13.34
        val refLoad50 = params.refLoad50.toDoubleOrNull() ?: 20.01

        val (correctedPoints, isCorrectionApplied, correctionInsight) = applyZeroCorrection(points)

        val loadAt2_5 = getLoadAtPenetration(correctedPoints, PENETRATION_2_5_MM)
        val loadAt5_0 = getLoadAtPenetration(correctedPoints, PENETRATION_5_0_MM)

        if (loadAt2_5 == null || loadAt5_0 == null) {
            val insight = "Could not determine load at standard penetrations."
            val result = CBRCalculationResult(loadAt2_5 = 0.0, loadAt5_0 = 0.0, cbrAt2_5 = 0.0, cbrAt5_0 = 0.0, finalCbrValue = 0.0, isCorrected = isCorrectionApplied, insights = listOfNotNull(correctionInsight, insight))
            return Pair(result, correctedPoints)
        }

        val cbrAt2_5 = (loadAt2_5 / refLoad25) * 100
        val cbrAt5_0 = (loadAt5_0 / refLoad50) * 100

        val (finalCbr, cbrSelectionInsight) = selectFinalCBR(cbrAt2_5, cbrAt5_0)

        val insights = listOfNotNull(correctionInsight, cbrSelectionInsight)

        val result = CBRCalculationResult(
            loadAt2_5 = loadAt2_5,
            loadAt5_0 = loadAt5_0,
            cbrAt2_5 = cbrAt2_5,
            cbrAt5_0 = cbrAt5_0,
            finalCbrValue = finalCbr,
            isCorrected = isCorrectionApplied,
            insights = insights
        )
        return Pair(result, correctedPoints)
    }

    private fun applyZeroCorrection(
        originalPoints: List<CBRDataPoint>
    ): Triple<List<CBRDataPoint>, Boolean, String?> {
        val inflectionPointIndex = findInflectionPoint(originalPoints)

        if (inflectionPointIndex <= 0) {
            return Triple(originalPoints, false, "Initial curve is convex. No correction applied.")
        }
        if (inflectionPointIndex + 1 >= originalPoints.size) {
            return Triple(originalPoints, false, "Cannot determine tangent for correction.")
        }

        val p1 = originalPoints[inflectionPointIndex]
        val p2 = originalPoints[inflectionPointIndex + 1]

        val dx = p2.penetration - p1.penetration
        if (dx <= 0) return Triple(originalPoints, false, "Invalid data for tangent calculation.")
        
        val tangentSlope = (p2.load - p1.load) / dx
        if (tangentSlope <= 0) return Triple(originalPoints, false, "Cannot correct with a non-positive slope.")

        val xOffset = p1.penetration - (p1.load / tangentSlope)
        if (xOffset <= 0) return Triple(originalPoints, false, "Correction not applied as new origin is not positive.")

        val correctedPoints = originalPoints.map {
            it.copy(penetration = it.penetration - xOffset)
        }.filter { it.penetration >= -0.01 }

        val insight = "Curve corrected for initial concavity. New zero established at ${"%.2f".format(xOffset)} mm."
        return Triple(correctedPoints, true, insight)
    }

    private fun findInflectionPoint(points: List<CBRDataPoint>): Int {
        if (points.size < 3) return 0
        var maxSlope = -1.0
        var inflectionIndex = 0
        for (i in 1 until points.size) {
            val p1 = points[i - 1]
            val p2 = points[i]
            val dx = p2.penetration - p1.penetration
            if (dx > 0) {
                val slope = (p2.load - p1.load) / dx
                if (slope > maxSlope) {
                    maxSlope = slope
                } else {
                    inflectionIndex = i - 1
                    break
                }
            }
        }
        return inflectionIndex
    }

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
