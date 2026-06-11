package com.example.soillab.proctor

import com.example.soillab.R
import com.example.soillab.data.*
import kotlin.math.pow
import kotlin.random.Random
import java.util.UUID

object ProctorCalculator {

    /**
     * Professional Proctor Compaction Calculation Engine.
     * Uses 2nd Degree Polynomial Regression for MDD/OMC determination.
     * Implements ASTM D4718 Oversize Correction.
     */
    fun calculate(
        points: List<ProctorDataPoint>,
        test: ProctorTest
    ): ProctorResult? {
        val validPoints = points.filter { it.dryDensity > 0 && it.moistureContent > 0 }
        if (validPoints.size < 3) return null

        // Normalize inputs: Center X around mean and scale down
        val meanX = validPoints.map { it.moistureContent }.average()
        val xNorm = validPoints.map { (it.moistureContent - meanX) / 5.0 }
        val y = validPoints.map { it.dryDensity }

        // 1. Polynomial Regression (y = ax^2 + bx + c)
        val coefficients = fitParabola(xNorm, y)
        
        var mdd: Double
        var omc: Double
        val fittedCurve = mutableListOf<FloatPair>()

        if (coefficients != null && coefficients.first < 0) {
            val (a, b, c) = coefficients
            
            // Peak of centered parabola: xNorm_peak = -b / 2a
            val xNormPeak = -b / (2.0 * a)
            omc = (xNormPeak * 5.0) + meanX
            mdd = a * xNormPeak.pow(2) + b * xNormPeak + c

            // Sanity check: MDD should be within a realistic soil range (1.0 to 2.8)
            // And not too far from the actual max lab point
            val maxLabDD = validPoints.maxOf { it.dryDensity }
            if (mdd > 3.0 || mdd < 0.5 || mdd > maxLabDD * 1.5) {
                val peak = validPoints.maxByOrNull { it.dryDensity }!!
                mdd = peak.dryDensity
                omc = peak.moistureContent
            }

            // Generate smooth fitted curve
            val minX = validPoints.minOf { it.moistureContent }
            val maxX = validPoints.maxOf { it.moistureContent }
            val curveRange = (maxX - minX + 6.0)
            for (i in 0..60) {
                val xi = (minX - 3.0) + i * (curveRange / 60.0)
                val xiNorm = (xi - meanX) / 5.0
                val yi = a * xiNorm.pow(2) + b * xiNorm + c
                if (yi > 0.5 && yi < 3.0) fittedCurve.add(FloatPair(xi.toFloat(), yi.toFloat()))
            }
        } else {
            // Fallback to max point if regression fails or curve is inverted
            val peak = validPoints.maxByOrNull { it.dryDensity } ?: return null
            mdd = peak.dryDensity
            omc = peak.moistureContent
            fittedCurve.addAll(validPoints.map { FloatPair(it.moistureContent.toFloat(), it.dryDensity.toFloat()) }.sortedBy { it.mc })
        }

        // 2. Zero Air Voids (ZAV) Curve - (REMOVED)
        val gammaW = 1.0 // g/cm3
        val zavCurve = emptyList<FloatPair>()

        // 3. ASTM D4718 Oversize Correction
        val pc = test.oversizePercentage.toDoubleOrNull() ?: 0.0
        var correctedMDD: Double? = null
        var correctedOMC: Double? = null
        var isCorrectionApplied = false

        if (pc > 2.0) { // Apply if more than 2% oversize
            val gs_c = test.oversizeGs.toDoubleOrNull() ?: 2.65
            val absorption = (test.oversizeAbsorption.toDoubleOrNull() ?: 1.0) / 100.0
            
            // Corrected MDD = (100 * MDD * Gs_c * GammaW) / (MDD * Pc + Gs_c * GammaW * (100 - Pc))
            correctedMDD = (100.0 * mdd * gs_c * gammaW) / (mdd * pc + gs_c * gammaW * (100.0 - pc))
            
            // Corrected OMC = (OMC * (100 - Pc) + Absorption * Pc) / 100
            correctedOMC = (omc * (100.0 - pc) + (absorption * 100.0) * pc) / 100.0
            isCorrectionApplied = true
        }

        val ninetyFiveMDD = mdd * 0.95
        val compactionBand = getMoistureRangeForCompaction(fittedCurve, ninetyFiveMDD.toFloat())
        val predictedCbr = (80.0 / ((omc * 0.5).pow(0.8))).coerceIn(2.0, 40.0)

        return ProctorResult(
            testId = test.testId,
            maxDryDensity = mdd.toFloat(),
            optimumMoistureContent = omc.toFloat(),
            correctedMDD = correctedMDD?.toFloat(),
            correctedOMC = correctedOMC?.toFloat(),
            isOversizeCorrectionApplied = isCorrectionApplied,
            fittedCurvePoints = fittedCurve,
            zavCurvePoints = zavCurve,
            ninetyFivePercentMDD = ninetyFiveMDD.toFloat(),
            achievableDryDensity = mdd.toFloat() * 0.98f,
            compactionBand = compactionBand,
            predictedSoakedCBR = predictedCbr.toFloat(),
            swellPotential = if (omc > 18) SwellPotential.MEDIUM else SwellPotential.LOW
        )
    }

    /**
     * Least Squares Method for Parabolic Fitting.
     * Solves the system:
     * [Σx^4 Σx^3 Σx^2] [a]   [Σx^2*y]
     * [Σx^3 Σx^2 Σx  ] [b] = [Σx*y  ]
     * [Σx^2 Σx   n   ] [c]   [Σy    ]
     */
    private fun fitParabola(x: List<Double>, y: List<Double>): Triple<Double, Double, Double>? {
        val n = x.size.toDouble()
        var sX = 0.0; var sX2 = 0.0; var sX3 = 0.0; var sX4 = 0.0
        var sY = 0.0; var sXY = 0.0; var sX2Y = 0.0

        for (i in 0 until x.size) {
            val xi = x[i]; val yi = y[i]
            val xi2 = xi * xi
            sX += xi; sX2 += xi2; sX3 += xi2 * xi; sX4 += xi2 * xi2
            sY += yi; sXY += xi * yi; sX2Y += xi2 * yi
        }

        // Correct Cramer's Rule for 3x3 System
        // [ sX4 sX3 sX2 ] [a]   [ sX2Y ]
        // [ sX3 sX2 sX  ] [b] = [ sXY  ]
        // [ sX2 sX  n   ] [c]   [ sY   ]
        
        val det = sX4 * (sX2 * n - sX * sX) - 
                  sX3 * (sX3 * n - sX2 * sX) + 
                  sX2 * (sX3 * sX - sX2 * sX2)

        if (kotlin.math.abs(det) < 1e-12) return null

        val detA = sX2Y * (sX2 * n - sX * sX) - 
                   sX3 * (sXY * n - sY * sX) + 
                   sX2 * (sXY * sX - sY * sX2)

        val detB = sX4 * (sXY * n - sY * sX) - 
                   sX2Y * (sX3 * n - sX2 * sX) + 
                   sX2 * (sX3 * sY - sX2 * sXY)

        val detC = sX4 * (sX2 * sY - sX * sXY) - 
                   sX3 * (sX3 * sY - sX2 * sXY) + 
                   sX2Y * (sX3 * sX - sX2 * sX2)

        return Triple(detA / det, detB / det, detC / det)
    }

    /**
     * Interpolates density at a specific moisture content from curve points.
     */
    fun getDensityAtMoisture(curvePoints: List<FloatPair>, moisture: Double): Double? {
        val points = curvePoints.sortedBy { it.mc }
        for (i in 0 until points.size - 1) {
            val p1 = points[i]; val p2 = points[i+1]
            if (moisture >= p1.mc && moisture <= p2.mc) {
                val t = (moisture - p1.mc) / (p2.mc - p1.mc)
                return p1.dd + t * (p2.dd - p1.dd)
            }
        }
        return null
    }

    fun getMoistureRangeForCompaction(
        curvePoints: List<FloatPair>,
        targetDensity: Float
    ): MoistureRange? {
        val points = curvePoints.sortedBy { it.mc }
        val intersections = mutableListOf<Float>()

        for (i in 0 until points.size - 1) {
            val p1 = points[i]; val p2 = points[i + 1]
            if ((p1.dd <= targetDensity && p2.dd > targetDensity) || (p1.dd >= targetDensity && p2.dd < targetDensity)) {
                val t = (targetDensity - p1.dd) / (p2.dd - p1.dd)
                val intersectionMc = p1.mc + t * (p2.mc - p1.mc)
                intersections.add(intersectionMc)
            }
        }

        return if (intersections.size >= 2) {
            MoistureRange(intersections.minOrNull()!!, intersections.maxOrNull()!!)
        } else null
    }
}

object ProctorExampleDataGenerator {
    private enum class ProctorProfile(
        val type: ProctorTestType,
        val mdd: Double, 
        val omc: Double,
        val descriptionResId: Int
    ) {
        SAND_SP(ProctorTestType.MODIFIED, 2.15, 8.5, R.string.example_proctor_sp),
        CLAY_CL(ProctorTestType.STANDARD, 1.80, 15.0, R.string.example_proctor_cl),
        WELL_GRADED_GW(ProctorTestType.MODIFIED, 2.25, 7.0, R.string.example_proctor_gw)
    }

    fun generate(): ExampleProctorData {
        val profile = ProctorProfile.values().random()
        val points = mutableListOf<ProctorDataPoint>()
        val testId = UUID.randomUUID().toString()

        val moisturePoints = listOf(profile.omc - 4.0, profile.omc - 2.0, profile.omc, profile.omc + 2.0, profile.omc + 4.0)
        val sharpness = 0.02 + Random.nextDouble(0.0, 0.01)

        moisturePoints.forEach { mc ->
            val deviation = mc - profile.omc
            val dryDensity = profile.mdd - sharpness * deviation.pow(2)
            val noisyDD = dryDensity + Random.nextDouble(-0.01, 0.01)
            val noisyMC = mc + Random.nextDouble(-0.1, 0.1)
            val wetDensity = noisyDD * (1 + noisyMC / 100.0)

            points.add(ProctorDataPoint(moistureContent = noisyMC, wetDensity = wetDensity, dryDensity = noisyDD))
        }

        return ExampleProctorData(
            test = ProctorTest(
                testId = testId,
                boreholeId = UUID.randomUUID().toString(),
                testType = profile.type,
                moldType = if (profile.type == ProctorTestType.STANDARD) MoldType.FOUR_INCH else MoldType.SIX_INCH,
                compactionMethod = if (profile.type == ProctorTestType.STANDARD) CompactionMethod.METHOD_A else CompactionMethod.MODIFIED_C,
                moldWeight = "4340",
                moldVolume = if (profile.type == ProctorTestType.STANDARD) "944" else "2124",
                specificGravity = "2.68"
            ),
            points = points.mapIndexed { index, point -> point.toEntity(testId, index + 1) },
            descriptionResId = profile.descriptionResId
        )
    }
}
