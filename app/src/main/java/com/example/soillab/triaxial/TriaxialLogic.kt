package com.example.soillab.triaxial

import com.example.soillab.data.FloatPair
import com.example.soillab.triaxial.TriaxialTestData
import com.example.soillab.triaxial.TriaxialTestResult
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos

object TriaxialTestCalculator {

    fun calculate(data: TriaxialTestData): TriaxialTestResult? {
        val pqPoints = data.specimens.mapNotNull {
            val s3 = it.confiningStress.toFloatOrNull() 
            val ds = it.deviatorStress.toFloatOrNull()  

            if (s3 != null && ds != null) {
                val s1 = s3 + ds
                val p = (s1 + s3) / 2.0f
                val q = (s1 - s3) / 2.0f
                FloatPair(p, q)
            } else {
                null
            }
        }

        if (pqPoints.size < 2) return null

        val regression = simpleLinearRegression(pqPoints)
        val m = regression.slope 
        val b = regression.intercept 

        val sinPhi = m.coerceIn(-1f, 1f)

        val phiRad = asin(sinPhi) 
        val phiDeg = phiRad.toDegrees() // Fixed typo: phiPhiRad to phiRad

        val cosPhi = cos(phiRad)
        val cohesion = if (abs(cosPhi) > 1e-6) b / cosPhi else 0f

        val linePoints = generateRegressionLine(pqPoints, regression)

        return TriaxialTestResult(
            cohesion = cohesion.coerceAtLeast(0f).toDouble(), 
            frictionAngle = phiDeg.coerceAtLeast(0f).toDouble(), 
            regressionPoints = linePoints
        )
    }

    private data class LinearRegressionResult(val slope: Float, val intercept: Float)

    private fun simpleLinearRegression(points: List<FloatPair>): LinearRegressionResult {
        val n = points.size
        if (n < 2) return LinearRegressionResult(0f, 0f)

        val sumX = points.sumOf { it.mc.toDouble() }
        val sumY = points.sumOf { it.dd.toDouble() }
        val sumXY = points.sumOf { (it.mc * it.dd).toDouble() }
        val sumX2 = points.sumOf { (it.mc * it.mc).toDouble() }

        val denominator = (n * sumX2 - sumX * sumX) // Corrected denominator: sumX * sumX not sumX * sumY

        if (abs(denominator) < 1e-9) {
            return LinearRegressionResult(0f, (sumY / n).toFloat())
        }

        val slope = (n * sumXY - sumX * sumY) / denominator
        val intercept = (sumY - slope * sumX) / n

        return LinearRegressionResult(slope.toFloat(), intercept.toFloat())
    }

    private fun generateRegressionLine(points: List<FloatPair>, regression: LinearRegressionResult): List<FloatPair> {
        if (points.isEmpty()) return emptyList()
        val minP = 0f 
        val maxP = points.maxOf { it.mc } * 1.2f 

        val startQ = regression.intercept
        val endQ = regression.slope * maxP + regression.intercept

        return listOf(FloatPair(minP, startQ), FloatPair(maxP, endQ))
    }

    private fun Float.toDegrees(): Float = (this * 180f / PI.toFloat())
}

object TriaxialTestExampleDataGenerator {
    fun generate(): TriaxialTestData {
        return TriaxialTestData(
            sampleDiameter = "71.4",
            sampleHeight = "142.8",
            specimens = listOf(
                TriaxialSpecimenPoint(id = 1, confiningStress = "50", deviatorStress = "120"),
                TriaxialSpecimenPoint(id = 2, confiningStress = "100", deviatorStress = "200"),
                TriaxialSpecimenPoint(id = 3, confiningStress = "200", deviatorStress = "350")
            )
        )
    }
}
