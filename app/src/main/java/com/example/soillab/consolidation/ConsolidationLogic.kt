package com.example.soillab.consolidation

import com.example.soillab.data.FloatPair
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

fun calculateConsolidation(data: ConsolidationTestWithDetails): ConsolidationResult? {
    val test = data.test
    val readings = data.readings

    val h = test.data.sampleHeight.toDoubleOrNull()
    val d = test.data.sampleDiameter.toDoubleOrNull()
    val gs = test.data.specificGravity.toDoubleOrNull()
    val wInitial = test.data.initialMoisture.toDoubleOrNull()?.div(100.0)

    if (h == null || d == null || gs == null || wInitial == null) return null

    val e0 = wInitial * gs
    val h0 = h // (mm)

    val logPePoints = mutableListOf<FloatPair>()

    readings.forEach { reading ->
        val p = reading.pressure.toDoubleOrNull()
        val dHmm = reading.finalDialReading.toDoubleOrNull()

        if (p != null && dHmm != null && p > 0) {
            val deltaE = (dHmm / h0) * (1 + e0)
            val eCurrent = e0 - deltaE
            logPePoints.add(FloatPair(mc = log10(p.toFloat()), dd = eCurrent.toFloat()))
        }
    }

    if (logPePoints.size < 4) return null

    val regressionCr = simpleLinearRegression(logPePoints.take(2))
    val cr = -regressionCr.slope

    val regressionCc = simpleLinearRegression(logPePoints.takeLast(2))
    val cc = -regressionCc.slope

    val mCr = regressionCr.slope
    val bCr = regressionCr.intercept
    val mCc = regressionCc.slope
    val bCc = regressionCc.intercept

    val denominator = mCr - mCc
    if (abs(denominator) < 1e-6) return null

    val logPc = (bCc - bCr) / denominator
    val pc = 10.0.pow(logPc.toDouble())

    return ConsolidationResult(
        testId = test.testId,
        initialVoidRatio = e0,
        compressionIndex = cc.toDouble(),
        recompressionIndex = cr.toDouble(),
        preconsolidationPressure = pc,
        logPressureVoidRatioPoints = logPePoints
    )
}

fun simpleLinearRegression(points: List<FloatPair>): LinearRegressionResult {
    val n = points.size
    if (n < 2) return LinearRegressionResult(0f, 0f)

    val sumX = points.sumOf { it.mc.toDouble() }
    val sumY = points.sumOf { it.dd.toDouble() }
    val sumXY = points.sumOf { (it.mc * it.dd).toDouble() }
    val sumX2 = points.sumOf { (it.mc * it.mc).toDouble() }

    val denominator = (n * sumX2 - sumX * sumX)
    if (abs(denominator) < 1e-9) return LinearRegressionResult(0f, (sumY / n).toFloat())

    val slope = (n * sumXY - sumX * sumY) / denominator
    val intercept = (sumY - slope * sumX) / n

    return LinearRegressionResult(slope.toFloat(), intercept.toFloat())
}

data class LinearRegressionResult(val slope: Float, val intercept: Float)
