package com.example.soillab.aggregate

import com.example.soillab.data.*
import kotlin.math.absoluteValue

object AggregateSgCalculator {
    fun calculate(data: AggregateSgData, testType: AggregateSgTestType): AggregateSgResult? {
        var bulkDry: Double? = null
        var bulkSsd: Double? = null
        var apparent: Double? = null
        var absorp: Double? = null

        if (testType == AggregateSgTestType.COARSE) {
            val a = data.coarseDryMass.toDoubleOrNull()
            val b = data.coarseSsdMass.toDoubleOrNull()
            val c = data.coarseSubmergedMass.toDoubleOrNull()

            if (a != null && b != null && c != null && (b - c).absoluteValue > 1e-6 && (a - c).absoluteValue > 1e-6 && a.absoluteValue > 1e-6) {
                bulkDry = a / (b - c)
                bulkSsd = b / (b - c)
                apparent = a / (a - c)
                absorp = ((b - a) / a) * 100.0
            }
        } else {
            val a = data.fineDryMass.toDoubleOrNull()
            val b = data.pycnometerWaterMass.toDoubleOrNull()
            val c = data.pycnometerSampleWaterMass.toDoubleOrNull()
            val s = data.fineSsdMass.toDoubleOrNull()

            if (a != null && b != null && c != null && s != null && (b + s - c).absoluteValue > 1e-6 && (b + a - c).absoluteValue > 1e-6 && a.absoluteValue > 1e-6) {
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

/**
 * 🟢 (جديد) منطق الوزن الحجمي للركام
 */
object UnitWeightCalculator {
    fun calculate(data: UnitWeightData): UnitWeightResult? {
        val m = data.measureMass.toDoubleOrNull()
        val s = data.measurePlusAggMass.toDoubleOrNull()
        val v = data.measureVolume.toDoubleOrNull()
        val gs = data.bulkDrySpecificGravity.toDoubleOrNull()

        if (m == null || s == null || v == null || v <= 0 || s <= m) {
            return null
        }

        val aggMass = s - m
        val unitWeightResult = aggMass / v // (kg/m³)

        var voidsResult: Double? = null
        if (gs != null && gs > 0) {
            val waterDensity = 998.0 // (kg/m³ at 20°C)
            // Voids, % = [1 - (UnitWeight / (Gs * WaterDensity))] * 100
            voidsResult = (1.0 - (unitWeightResult / (gs * waterDensity))) * 100.0
        }

        return UnitWeightResult(
            unitWeight = unitWeightResult,
            voidsPercent = voidsResult
        )
    }
}