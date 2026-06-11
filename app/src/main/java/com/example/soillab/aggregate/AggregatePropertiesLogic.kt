package com.example.soillab.aggregate

import com.example.soillab.aggquality.AggregateQualityCalculator
import kotlin.math.absoluteValue

object AggregateSgCalculator {
    fun calculate(data: AggregateSgData, testType: AggregateSgTestType): AggregateSgResult? {
        val validTrials = data.trials.mapNotNull { trial ->
            val a = trial.dryMass.toDoubleOrNull() ?: return@mapNotNull null
            
            var bulkDry: Double? = null
            var bulkSsd: Double? = null
            var apparent: Double? = null
            var absorp: Double? = null

            if (testType == AggregateSgTestType.COARSE) {
                // ASTM C127
                // A = dryMass, B = ssdMass, C = submergedMass
                val b = trial.ssdMass.toDoubleOrNull() ?: return@mapNotNull null
                val c = trial.submergedMass.toDoubleOrNull() ?: return@mapNotNull null

                if (b >= a && (b - c).absoluteValue > 0.001 && (a - c).absoluteValue > 0.001 && a > 0) {
                    bulkDry = a / (b - c)
                    bulkSsd = b / (b - c)
                    apparent = a / (a - c)
                    absorp = ((b - a) / a) * 100.0
                }
            } else {
                // ASTM C128
                // A = dryMass, S = ssdMass, B = pycWaterMass, C = pycSampleWaterMass
                val s = trial.ssdMass.toDoubleOrNull() ?: return@mapNotNull null
                val bPyc = trial.pycWaterMass.toDoubleOrNull() ?: return@mapNotNull null
                val cPyc = trial.pycSampleWaterMass.toDoubleOrNull() ?: return@mapNotNull null
                
                if (s >= a && (bPyc + s - cPyc).absoluteValue > 0.001 && (bPyc + a - cPyc).absoluteValue > 0.001 && a > 0) {
                    bulkDry = a / (bPyc + s - cPyc)
                    bulkSsd = s / (bPyc + s - cPyc)
                    apparent = a / (bPyc + a - cPyc)
                    absorp = ((s - a) / a) * 100.0
                }
            }

            if (bulkDry != null && bulkSsd != null && apparent != null && absorp != null) {
                TrialCalculations(bulkDry, bulkSsd, apparent, absorp)
            } else null
        }

        if (validTrials.isEmpty()) return null

        return AggregateSgResult(
            avgBulkDryGs = validTrials.map { it.bulkDryGs }.average(),
            avgBulkSsdGs = validTrials.map { it.bulkSsdGs }.average(),
            avgApparentGs = validTrials.map { it.apparentGs }.average(),
            avgAbsorption = validTrials.map { it.absorption }.average(),
            trialResults = validTrials
        )
    }
}

object UnitWeightCalculator {
    fun calculate(test: UnitWeightTest): UnitWeightResult? {
        return AggregateQualityCalculator.calculateUnitWeight(test)
    }
}
