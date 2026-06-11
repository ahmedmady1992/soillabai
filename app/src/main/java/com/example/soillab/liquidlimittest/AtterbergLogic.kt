package com.example.soillab.liquidlimittest

import com.example.soillab.R
import com.example.soillab.data.*
import java.util.Locale
import kotlin.math.*
import kotlin.math.roundToInt

object AtterbergCalculator {

    class CalculationException(val messageResId: Int) : Exception()

    private const val ONE_POINT_METHOD = "One-Point Method (ASTM D4318)"
    private const val MULTI_POINT_METHOD = "Multi-Point Method (ASTM D4318)"

    fun calculate(
        llSamples: List<LiquidLimitSample>,
        plSamples: List<PlasticLimitSample>
    ): Result<Pair<CalculationResult, List<Int>>> {

        // 1. Process Raw Weights to Moisture Contents
        val processedLL = llSamples.map { sample ->
            if (sample.waterContent.isEmpty() || sample.waterContent == "%") {
                val tare = sample.massContainer.toDoubleOrNull() ?: 0.0
                val wet = sample.massWetSoil.toDoubleOrNull() ?: 0.0
                val dry = sample.massDrySoil.toDoubleOrNull() ?: 0.0
                
                // VULNERABILITY FIX: Prevent division by zero and negative moisture
                if (dry > tare && wet >= dry) {
                    val wc = (wet - dry) / (dry - tare) * 100.0
                    sample.copy(waterContent = String.format(Locale.US, "%.1f", wc.coerceIn(0.0, 500.0)))
                } else sample
            } else sample
        }

        val processedPL = plSamples.map { sample ->
            if (sample.waterContent.isEmpty() || sample.waterContent == "%") {
                val tare = sample.massContainer.toDoubleOrNull() ?: 0.0
                val wet = sample.massWetSoil.toDoubleOrNull() ?: 0.0
                val dry = sample.massDrySoil.toDoubleOrNull() ?: 0.0
                
                // VULNERABILITY FIX: Prevent division by zero and negative moisture
                if (dry > tare && wet >= dry) {
                    val wc = (wet - dry) / (dry - tare) * 100.0
                    sample.copy(waterContent = String.format(Locale.US, "%.1f", wc.coerceIn(0.0, 500.0)))
                } else sample
            } else sample
        }

        // 2. Filter for TRULY valid samples (those that have both identifying data and valid moisture)
        val validLL = processedLL.filter {
            val blows = it.blows.toIntOrNull() ?: 0
            val wc = it.waterContent.toDoubleOrNull() ?: 0.0
            blows > 0 && wc > 0
        }
        
        val validPL = processedPL.filter {
            val wc = it.waterContent.toDoubleOrNull() ?: 0.0
            wc > 0
        }

        // 3. Strict Requirement: Must have at least ONE point for each type to show results
        if (validLL.isEmpty()) return Result.failure(CalculationException(R.string.error_add_ll_sample))
        if (validPL.isEmpty()) return Result.failure(CalculationException(R.string.error_add_pl_samples))

        // 4. Calculate Plastic Limit (Average of valid PL samples)
        val plValues = validPL.map { it.waterContent.toDouble() }
        val plasticLimit = (plValues.average() * 10.0).roundToInt() / 10.0f

        // 5. Calculate Liquid Limit (Using specialized engine)
        val llCalculation = calculateLiquidLimit(validLL)
        if (llCalculation.isFailure) {
            return Result.failure(llCalculation.exceptionOrNull() as CalculationException)
        }
        val llResult = llCalculation.getOrThrow()
        
        val liquidLimit = (llResult.liquidLimit * 10.0).roundToInt() / 10.0f
        val isNonPlastic = liquidLimit <= plasticLimit
        val plasticityIndex = if (isNonPlastic) 0f else ((liquidLimit - plasticLimit) * 10.0).roundToInt() / 10.0f

        // 6. Map points for the charts
        val mappedPoints = validLL.map {
            DataPoint(x = it.blows.toDouble(), y = it.waterContent.toDouble())
        }

        val mappedLine = llResult.bestFitLine.map { 
            DataPoint(x = it.blows.toDouble(), y = it.waterContent.toDouble()) 
        }

        val finalResult = CalculationResult(
            liquidLimit = liquidLimit,
            plasticLimit = plasticLimit,
            plasticityIndex = plasticityIndex,
            isNonPlastic = isNonPlastic,
            points = mappedPoints,
            bestFitLine = mappedLine,
            calculationMethod = llResult.method,
            correlationCoefficient = llResult.rSquared,
            advancedAnalysis = classifySoil(liquidLimit, plasticityIndex)
        )
        
        val warnings = llResult.warnings.toMutableList()
        if (isNonPlastic) {
            warnings.add(R.string.warning_non_plastic)
        }

        return Result.success(Pair(finalResult, warnings))
    }

    private fun classifySoil(ll: Float, pi: Float): AdvancedClassificationResult {
        // Fine-grained USCS Classification based on plasticity chart
        val uscsSymbol = when {
            ll < 50 -> {
                when {
                    pi > 7 && pi >= 0.73 * (ll - 20) -> "CL"
                    pi < 4 || pi < 0.73 * (ll - 20) -> "ML"
                    else -> "CL-ML"
                }
            }
            else -> { // LL >= 50
                if (pi >= 0.73 * (ll - 20)) "CH" else "MH"
            }
        }

        // AASHTO M 145 Classification (Partial - assumes soil is fine-grained)
        val aashtoSymbol = when {
            ll <= 40 -> {
                if (pi <= 10) "A-4" else "A-6"
            }
            else -> { // LL > 40
                if (pi <= 10) "A-5"
                else if (pi <= (ll - 30)) "A-7-5"
                else "A-7-6"
            }
        }

        return AdvancedClassificationResult(
            mainClassification = "$uscsSymbol ($aashtoSymbol)",
            description = "Soil classification based on Atterberg Limits alone (Assumes fine-grained material).",
            swellPotential = when {
                pi > 35 -> SwellPotential.VERY_HIGH
                pi > 25 -> SwellPotential.HIGH
                pi > 15 -> SwellPotential.MEDIUM
                else -> SwellPotential.LOW
            },
            compressibility = if (ll >= 50) Compressibility.HIGH else Compressibility.LOW
        )
    }

    private fun calculateLiquidLimit(samples: List<LiquidLimitSample>): Result<LlCalculationData> {
        val validPoints = samples.mapNotNull {
            val n = it.blows.toIntOrNull()
            val w = it.waterContent.toDoubleOrNull()
            if (n != null && w != null && n > 0 && w > 0) Pair(n, w) else null
        }
        if (validPoints.size != samples.size) {
            return Result.failure(CalculationException(R.string.error_invalid_ll_values))
        }

        if (validPoints.isEmpty()) {
            return Result.failure(CalculationException(R.string.error_add_ll_sample))
        }

        return if (validPoints.size == 1) {
            calculateOnePointLl(validPoints.first())
        } else {
            calculateMultiPointLl(validPoints)
        }
    }

    private fun calculateOnePointLl(point: Pair<Int, Double>): Result<LlCalculationData> {
        val (n, w) = point
        val ll = w * (n / 25.0).pow(0.121)
        val warnings = listOf<Int>(R.string.warning_one_point_method)
        
        // Create a line for visualization
        val constantC = w / n.toDouble().pow(-0.121)
        val linePoint1 = AtterbergDataPoint(blows = 15f, waterContent = (constantC * 15.0.pow(-0.121)).toFloat())
        val linePoint2 = AtterbergDataPoint(blows = 35f, waterContent = (constantC * 35.0.pow(-0.121)).toFloat())
        val bestFitLine = listOf(linePoint1, linePoint2)

        return Result.success(LlCalculationData(ll.toFloat(), ONE_POINT_METHOD, null, bestFitLine, warnings))
    }

    private fun calculateMultiPointLl(points: List<Pair<Int, Double>>): Result<LlCalculationData> {
        if (points.size < 2) {
            return Result.failure(CalculationException(R.string.error_at_least_two_points))
        }

        val regressionPoints = points.map { (n, w) -> Pair(log10(n.toDouble()), w) }
        val (slope, intercept, rSquared) = linearRegression(regressionPoints)

        if (slope.isNaN() || intercept.isNaN()) {
            return Result.failure(CalculationException(R.string.error_regression_failed))
        }
        if (slope >= 0) {
            return Result.failure(CalculationException(R.string.error_positive_slope))
        }

        val liquidLimit = slope * log10(25.0) + intercept

        val minLogN = regressionPoints.minOf { it.first }
        val maxLogN = regressionPoints.maxOf { it.first }
        val bestFitLine = listOf(
            AtterbergDataPoint(blows = 10f.pow(minLogN.toFloat()), waterContent = (slope * minLogN + intercept).toFloat()),
            AtterbergDataPoint(blows = 10f.pow(maxLogN.toFloat()), waterContent = (slope * maxLogN + intercept).toFloat())
        )
        
        val warnings = mutableListOf<Int>()
        if (points.size < 3) {
            warnings.add(R.string.warning_insufficient_points)
        }
        val blows = points.map { it.first }
        if (blows.none { it < 25 } || blows.none { it > 25 }) {
            warnings.add(R.string.warning_points_should_bracket)
        }

        return Result.success(LlCalculationData(liquidLimit.toFloat(), MULTI_POINT_METHOD, rSquared.toFloat(), bestFitLine, warnings))
    }

    private fun linearRegression(points: List<Pair<Double, Double>>): Triple<Double, Double, Double> {
        val n = points.size.toDouble()
        if (n < 2) return Triple(Double.NaN, Double.NaN, Double.NaN)

        val sumX = points.sumOf { it.first }
        val sumY = points.sumOf { it.second }
        val sumXY = points.sumOf { it.first * it.second }
        val sumX2 = points.sumOf { it.first.pow(2) }
        val sumY2 = points.sumOf { it.second.pow(2) }

        val denominator = (n * sumX2 - sumX * sumX)
        if (abs(denominator) < 1e-9) return Triple(Double.NaN, Double.NaN, Double.NaN)

        val slope = (n * sumXY - sumX * sumY) / denominator
        val intercept = (sumY - slope * sumX) / n
        
        val ssr = points.sumOf { (x, y) -> (y - (slope * x + intercept)).pow(2) }
        val sst = sumY2 - (sumY * sumY) / n
        val rSquared = if (sst > 1e-9) 1.0 - (ssr / sst) else 1.0

        return Triple(slope, intercept, rSquared)
    }

    private data class LlCalculationData(
        val liquidLimit: Float,
        val method: String,
        val rSquared: Float?,
        val bestFitLine: List<AtterbergDataPoint>,
        val warnings: List<Int>
    )
}
