package com.example.soillab.aggregate

import com.example.soillab.data.UnitWeightDataCore
import com.example.soillab.data.UnitWeightResultCore
import kotlin.math.absoluteValue

object AggregateSgCalculator {
    fun calculate(data: AggregateSgData, testType: AggregateSgTestType): AggregateSgResult? {
        var bulkDry: Double? = null
        var bulkSsd: Double? = null
        var apparent: Double? = null
        var absorp: Double? = null

        if (testType == AggregateSgTestType.COARSE) {
            // ASTM C127
            val a = data.coarseDryMass.toDoubleOrNull()
            val b = data.coarseSsdMass.toDoubleOrNull()
            val c = data.coarseSubmergedMass.toDoubleOrNull()

            if (a != null && b != null && c != null &&
                (b - c).absoluteValue > 0.001 &&
                (a - c).absoluteValue > 0.001 &&
                a > 0) {

                bulkDry = a / (b - c)
                bulkSsd = b / (b - c)
                apparent = a / (a - c)
                absorp = ((b - a) / a) * 100.0
            }
        } else {
            // ASTM C128
            val a = data.fineDryMass.toDoubleOrNull()
            val b = data.pycnometerWaterMass.toDoubleOrNull()
            val c = data.pycnometerSampleWaterMass.toDoubleOrNull()
            val s = data.fineSsdMass.toDoubleOrNull()

            if (a != null && b != null && c != null && s != null &&
                (b + s - c).absoluteValue > 0.001 &&
                (b + a - c).absoluteValue > 0.001 &&
                s > 0) {

                bulkDry = a / (b + s - c)
                bulkSsd = s / (b + s - c)
                apparent = a / (b + a - c)
                absorp = ((s - a) / a) * 100.0
            }
        }

        if (bulkDry == null || bulkSsd == null || apparent == null || absorp == null) {
            return null
        }

        return AggregateSgResult(
            bulkDryGs = bulkDry,
            bulkSsdGs = bulkSsd,
            apparentGs = apparent,
            absorption = absorp
        )
    }
}

object UnitWeightCalculator {
    /**
     * Calculator for the new Core model (used by AggregateUnitWeightViewModel)
     */
    fun calculate(data: UnitWeightDataCore): UnitWeightResultCore? {
        val m = data.weightMold.toDoubleOrNull()
        val s = data.weightMoldAndSample.toDoubleOrNull()
        val v = data.volumeMold.toDoubleOrNull()

        if (m == null || s == null || v == null || v <= 0 || s <= m) {
            return null
        }

        val aggMass = s - m
        val unitWeightVal = aggMass / v

        return UnitWeightResultCore(
            unitWeight = unitWeightVal,
            voidContent = 0.0
        )
    }

    /**
     * Calculator for the Aggregate Property model (used by UnitWeightViewModel)
     */
    fun calculate(data: UnitWeightData): UnitWeightResult? {
        val m = data.measureMass.toDoubleOrNull()
        val s = data.measurePlusAggMass.toDoubleOrNull()
        val v = data.measureVolume.toDoubleOrNull()
        val gs = data.bulkDrySpecificGravity.toDoubleOrNull()

        if (m == null || s == null || v == null || v <= 0 || s <= m) {
            return null
        }

        val aggMass = s - m
        val unitWeightVal = aggMass / v

        var voidsVal: Double? = null
        if (gs != null && gs > 0) {
            val waterDensity = 1000.0 // kg/m3
            voidsVal = (1.0 - (unitWeightVal / (gs * waterDensity))) * 100.0
        }

        return UnitWeightResult(
            unitWeight = unitWeightVal,
            voidsPercent = voidsVal
        )
    }
}
