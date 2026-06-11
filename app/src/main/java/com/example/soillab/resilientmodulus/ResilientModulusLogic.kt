package com.example.soillab.resilientmodulus

import com.example.soillab.consolidation.simpleLinearRegression
import com.example.soillab.data.*
import java.util.Locale
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.random.Random

object ResilientModulusCalculator {

    // AASHTO T307 Equation
    // Mr = (k1 * Theta^k2)
    // We need to transform it to log-log: log(Mr) = log(k1) + k2 * log(Theta)
    // This is a linear regression: Y = b + mX
    // Y = log(Mr), X = log(Theta), b = log(k1), m = k2
    fun calculate(
        testId: String,
        sequences: List<ModulusTestPoint>,
        sampleHeightMm: Double,
        sampleDiameterMm: Double
    ): ResilientModulusResult? {
        if (sampleHeightMm <= 0 || sampleDiameterMm <= 0) return null
        val area = (PI * sampleDiameterMm.pow(2)) / 4.0 // mm²

        val points = mutableListOf<CalculatedMrPoint>()

        // Calculate Mr and Theta for each point
        sequences.forEach {
            val deformation_mm = it.resilientDeformation_mm.toDoubleOrNull()
            if (deformation_mm != null && deformation_mm > 0) {
                // Convert cyclic stress (kPa) to deviator stress (MPa)
                val deviatorStress_MPa = it.cyclicStress / 1000.0 // kPa -> MPa

                val resilientStrain = deformation_mm / sampleHeightMm // (mm/mm)

                if (resilientStrain == 0.0) return@forEach // Avoid division by zero

                val mr = deviatorStress_MPa / resilientStrain // (MPa)

                // Theta (kPa) = 3 * confining + deviator (kPa)
                val theta = 3 * it.confiningStress + it.cyclicStress // (kPa)

                if (mr > 0 && theta > 0) {
                    points.add(CalculatedMrPoint(theta, mr))
                }
            }
        }

        if (points.size < 2) return null // Need at least two points for regression

        // Transform to log-log
        val logPoints = points.map {
            FloatPair(log10(it.bulkStress_kPa.toFloat()), log10(it.mr_MPa.toFloat()))
        }

        // Perform linear regression
        val regression = simpleLinearRegression(logPoints)

        val k2 = regression.slope // m = k2
        val k1 = 10.0.pow(regression.intercept.toDouble()) // b = log(k1) => k1 = 10^b

        // Calculate R^2
        val yMean = logPoints.map { it.dd }.average().toFloat()
        var ssr = 0.0 // Sum of squares of residuals
        var sst = 0.0 // Total sum of squares
        logPoints.forEach {
            val yPred = regression.slope * it.mc + regression.intercept
            ssr += (it.dd - yPred).pow(2)
            sst += (it.dd - yMean).pow(2)
        }
        val rSquared = if (sst <= 0.0) 1.0 else (1.0 - (ssr / sst))

        return ResilientModulusResult(
            testId = testId,
            calculatedPoints = points,
            k1 = k1,
            k2 = k2.toDouble(),
            rSquared = rSquared
        )
    }
}

// --- Example Data Generator for Resilient Modulus ---
object ResilientModulusExampleDataGenerator {

    // Helper function to get standard sequences
    fun getStandardSequences(type: ModulusTestType): List<ModulusTestPoint> {
        return if (type == ModulusTestType.SUBGRADE) {
            // AASHTO T307 - Fine-grained soil sequences
            listOf(
                ModulusTestPoint(1, 41.4, 20.7),
                ModulusTestPoint(2, 41.4, 41.4),
                ModulusTestPoint(3, 41.4, 62.1),
                ModulusTestPoint(4, 27.6, 20.7),
                ModulusTestPoint(5, 27.6, 41.4),
                ModulusTestPoint(6, 27.6, 62.1),
                ModulusTestPoint(7, 13.8, 20.7),
                ModulusTestPoint(8, 13.8, 41.4),
                ModulusTestPoint(9, 13.8, 62.1)
            )
        } else {
            // AASHTO T307 - Base material sequences
            listOf(
                ModulusTestPoint(1, 103.4, 31.0),
                ModulusTestPoint(2, 103.4, 62.1),
                ModulusTestPoint(3, 103.4, 93.1),
                ModulusTestPoint(4, 69.0, 31.0),
                ModulusTestPoint(5, 69.0, 62.1),
                ModulusTestPoint(6, 69.0, 93.1),
                ModulusTestPoint(7, 34.5, 31.0),
                ModulusTestPoint(8, 34.5, 62.1),
                ModulusTestPoint(9, 34.5, 93.1)
            )
        }
    }

    fun generate(type: ModulusTestType): List<ModulusTestPoint> {
        val sequences = getStandardSequences(type)
        // Default K1 and K2 for a decent soil
        val k1 = Random.nextDouble(20.0, 40.0) // (MPa)
        val k2 = Random.nextDouble(0.5, 0.7)
        val height_mm = 140.0

        return sequences.map {
            val theta = 3 * it.confiningStress + it.cyclicStress
            val mr_mpa = k1 * theta.pow(k2)
            
            val deviatorStress_mpa = it.cyclicStress / 1000.0 // kPa -> MPa
            val resilientStrain = deviatorStress_mpa / mr_mpa // (MPa / MPa)
            val deformation_mm = resilientStrain * height_mm

            // Add some noise
            val noisyDeformation = deformation_mm * (1.0 + Random.nextDouble(-0.03, 0.03))

            it.copy(
                resilientDeformation_mm = String.format(Locale.US, "%.4f", noisyDeformation)
            )
        }
    }
}
