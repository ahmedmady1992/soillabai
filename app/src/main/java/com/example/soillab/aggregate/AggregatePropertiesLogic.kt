package com.example.soillab.aggregate

import kotlin.math.absoluteValue
// 🟢 تأكد من وجود هذه الاستيرادات إذا كانت الملفات في حزم مختلفة
// import com.example.soillab.aggregate.AggregateSgData
// import com.example.soillab.aggregate.AggregateSgResult
// ...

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
    fun calculate(data: UnitWeightData): UnitWeightResult? {
        val m = data.measureMass.toDoubleOrNull()
        val s = data.measurePlusAggMass.toDoubleOrNull()
        val v = data.measureVolume.toDoubleOrNull()
        val gs = data.bulkDrySpecificGravity.toDoubleOrNull()

        // التحقق من صحة المدخلات الأساسية
        if (m == null || s == null || v == null || v <= 0 || s <= m) {
            return null
        }

        // حساب وزن الركام
        val aggMass = s - m

        // حساب الوزن الحجمي (Bulk Density)
        val unitWeightVal = aggMass / v

        // حساب الفراغات (Voids) إذا توفر الوزن النوعي
        var voidsVal: Double? = null
        if (gs != null && gs > 0) {
            val waterDensity = 997.0 // كثافة الماء عند 23 درجة مئوية تقريباً (أو 1000 حسب المواصفة)
            // Voids % = [(Gs * Rw) - Uw] / (Gs * Rw) * 100
            // أو: (1 - (Uw / (Gs * Rw))) * 100
            voidsVal = (1.0 - (unitWeightVal / (gs * waterDensity))) * 100.0
        }

        return UnitWeightResult(
            unitWeight = unitWeightVal,
            voidsPercent = voidsVal // يقبل null الآن
        )
    }
}