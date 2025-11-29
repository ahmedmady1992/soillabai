package com.example.soillab.specificgravity

import kotlin.math.abs

object SpecificGravityCalculator {

    // 🟢 حساب الوزن النوعي للتربة الناعمة (ASTM D854)
    fun calculateFine(data: GsFineSoilData): GsResult? {
        val m1 = data.massPycnometer.toDoubleOrNull()
        val m2 = data.massPycnometerWater.toDoubleOrNull()
        val m3 = data.massPycnometerSoilWater.toDoubleOrNull()
        val mo = data.massDrySoil.toDoubleOrNull()
        val temp = data.temperature ?: 20.0

        // التحقق من صحة المدخلات
        if (m2 == null || m3 == null || mo == null || mo <= 0) return null

        // المعادلة: Gs = (Mo) / (M2 - (M3 - Mo))
        val denominator = m2 - (m3 - mo)

        if (abs(denominator) < 0.001) return null // تجنب القسمة على صفر

        val gs = mo / denominator

        // حساب عامل تصحيح الحرارة K
        val k = getCorrectionFactorK(temp)
        val gsCorrected = gs * k

        return GsResult(
            specificGravity = gsCorrected,
            waterTemp = temp,
            kFactor = k
        )
    }

    // 🟢 (اختياري) حساب الركام الخشن (ASTM C127)
    fun calculateCoarse(data: GsCoarseSoilData): GsResult? {
        val a = data.massDry.toDoubleOrNull()
        val b = data.massSSD.toDoubleOrNull()
        val c = data.massSubmerged.toDoubleOrNull()

        if (a == null || b == null || c == null || (b - c) <= 0) return null

        val bulkDry = a / (b - c)
        val bulkSsd = b / (b - c)
        val apparent = a / (a - c)
        val absorption = ((b - a) / a) * 100.0

        return GsResult(
            specificGravity = bulkDry, // Bulk Dry هو الأكثر استخداماً
            specificGravitySSD = bulkSsd,
            absorption = absorption
        )
    }

    // جدول تصحيح كثافة الماء (ASTM D854 - Table 1 التقريبي)
    fun getCorrectionFactorK(temperature: Double): Double {
        // ASTM D854 correction factors, simplified for example
        return when (temperature) {
            20.0 -> 1.0
            25.0 -> 0.9991 // Approximate density ratio of water 25C/20C
            27.0 -> 0.9985 // Approximate density ratio of water 27C/20C
            else -> {
                // For other temperatures, a proper interpolation or formula would be needed.
                // Using a linear approximation as in SpecificGravityLogic.kt
                when {
                    temperature >= 18.0 && temperature <= 22.0 -> 1.0000
                    temperature > 22.0 -> 1.0 - (temperature - 20.0) * 0.0002
                    temperature < 18.0 -> 1.0 + (20.0 - temperature) * 0.0002
                    else -> 1.0
                }
            }
        }
    }
}