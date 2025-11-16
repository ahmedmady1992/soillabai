package com.example.soillab.strength

import com.example.soillab.data.*


import kotlin.math.PI
import kotlin.math.pow

object MaterialStrengthCalculator {
    fun calculate(data: MaterialStrengthData, testType: StrengthTestType): MaterialStrengthResult? {
        val d = data.sampleDiameter.toDoubleOrNull()
        val h = data.sampleHeight.toDoubleOrNull()
        val p_kN = data.peakLoad.toDoubleOrNull()

        if (d == null || h == null || p_kN == null || d <= 0 || h <= 0 || p_kN <= 0) {
            return null
        }

        val p_N = p_kN * 1000.0
        var resultStress: Double
        var resultUnit: String

        if (testType == StrengthTestType.UCS) {
            val deformation = data.deformationAtPeak.toDoubleOrNull() ?: 0.0
            val initialArea = PI * (d / 2.0).pow(2.0) // (mm²)
            val strain = if (h > 0) deformation / h else 0.0

            // (ASTM D2166)
            val correctedArea = if (strain < 1.0) initialArea / (1.0 - strain) else initialArea

            resultStress = p_N / correctedArea // (N/mm² = MPa)
            resultUnit = "MPa"
        } else {
            // ITS (ASTM D6931)
            // ITS = (2 * P) / (pi * D * H)
            val its_MPa = (2.0 * p_N) / (PI * d * h) // (N/mm² = MPa)
            resultStress = its_MPa * 1000.0 // (convert to kPa as per spec)
            resultUnit = "kPa"
        }

        return MaterialStrengthResult(
            calculatedStress = resultStress,
            resultUnit = resultUnit
        )
    }
}