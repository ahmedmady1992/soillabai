package com.example.soillab.specificgravity

import com.example.soillab.R
import com.example.soillab.data.*
import java.util.Locale
import kotlin.math.pow
import kotlin.random.Random

object SpecificGravityCalculator {
    // عامل تصحيح درجة حرارة كثافة الماء
    internal fun getCorrectionFactor(temp: Double): Double {
        // (ASTM D854 - Table 1)
        // K = (Density of water at Tx) / (Density of water at 20°C)
        // (T, K): (15.6, 1.0008), (20, 1.0000), (25, 0.9989), (30, 0.9975)
        // تبسيط خطي بين 20 و 25
        if (temp < 20.0) {
            return 1.0 + (20.0 - temp) * (0.0008 / 4.4)
        } else if (temp > 20.0) {
            return 1.0 - (temp - 20.0) * (0.0011 / 5.0)
        }
        return 1.0
    }

    // حساب Gs للتربة الناعمة (ASTM D854)
    fun calculateFineSoil(data: GsFineSoilData): GsResult? {
        val m_p = data.massPycnometer.toDoubleOrNull()
        val m_ps = data.massPycnometerDrySoil.toDoubleOrNull()
        val m_psw = data.massPycnometerSoilWater.toDoubleOrNull()
        val m_pw = data.massPycnometerWater.toDoubleOrNull()
        val temp = data.temperature.toDoubleOrNull() ?: 20.0

        if (m_p == null || m_ps == null || m_psw == null || m_pw == null) return null

        val m_s = m_ps - m_p // كتلة التربة الجافة
        val m_w = m_pw - m_p // كتلة الماء في القنينة
        val m_w_at_tx = m_w + (m_ps - m_psw) // كتلة الماء عند درجة حرارة الاختبار

        val k = getCorrectionFactor(temp)
        val denominator = m_s + m_w - (m_psw - m_p) // (طريقة أخرى)

        if (m_s <= 0 || (m_w_at_tx) <= 0 || denominator <= 0) return null

        // Gs = (Ms * K) / (Ms + M_pw,T - M_psw,T)
        // Gs = (Ms / (Ms + M_pw - M_psw)) * K  (تبسيط)
        val gs = (m_s / (m_s + m_pw - m_psw)) * k

        return GsResult(specificGravity = gs)
    }

    // حساب Gs للركام الخشن (ASTM C127)
    fun calculateCoarseSoil(data: GsCoarseSoilData): GsResult? {
        val a = data.massDry.toDoubleOrNull()
        val b = data.massSSD.toDoubleOrNull()
        val c = data.massSubmerged.toDoubleOrNull()

        if (a == null || b == null || c == null) return null
        if ((b - c) == 0.0 || (a - c) == 0.0 || a == 0.0) return null // تجنب القسمة على صفر

        // Gs (Bulk Dry) = A / (B - C)
        val gsDry = a / (b - c)
        // Gs (Bulk SSD) = B / (B - C)
        val gsSSD = b / (b - c)
        // Gs (Apparent) = A / (A - C)
        val gsApparent = a / (a - c)
        // Absorption (%) = [(B - A) / A] * 100
        val absorption = ((b - a) / a) * 100.0

        return GsResult(
            specificGravity = gsDry,
            specificGravitySSD = gsSSD,
            absorption = absorption
        )
    }
}

// إنشاء بيانات مثال لاختبار الوزن النوعي
object GsExampleDataGenerator {
    // إنشاء مثال للتربة الناعمة
    fun generateFine(): ExampleGsFineData {
        val gs = Random.nextDouble(2.65, 2.75) // Gs مستهدف
        val m_p = Random.nextDouble(150.0, 160.0) // كتلة القنينة
        val m_s = Random.nextDouble(50.0, 60.0) // كتلة التربة
        val m_w = Random.nextDouble(250.0, 260.0) // كتلة الماء
        val temp = Random.nextDouble(18.0, 22.0)
        // 🟢 (تصحيح) خطأ Unresolved Reference
        val k = SpecificGravityCalculator.getCorrectionFactor(temp)

        val m_ps = m_p + m_s
        val m_pw = m_p + m_w
        // m_psw = m_s + m_pw - (m_s / (gs / k))
        // 🟢 (تصحيح) خطأ Overload Resolution
        val m_psw = m_s.toDouble() + m_pw.toDouble() - (m_s.toDouble() / (gs.toDouble() / k.toDouble()))

        return ExampleGsFineData(
            data = GsFineSoilData(
                pycnometerNumber = "P-101",
                massPycnometer = String.format(Locale.US, "%.2f", m_p),
                massPycnometerDrySoil = String.format(Locale.US, "%.2f", m_ps),
                massPycnometerSoilWater = String.format(Locale.US, "%.2f", m_psw),
                massPycnometerWater = String.format(Locale.US, "%.2f", m_pw),
                temperature = String.format(Locale.US, "%.1f", temp)
            ),
            descriptionResId = R.string.example_gs_fine // 🟢 (تصحيح)
        )
    }

    // إنشاء مثال للركام الخشن
    fun generateCoarse(): ExampleGsCoarseData {
        val gs = Random.nextDouble(2.60, 2.70) // Gs مستهدف
        val absorption = Random.nextDouble(1.0, 2.5) // امتصاص مستهدف
        val a = Random.nextDouble(2000.0, 3000.0) // كتلة جافة

        // B = A * (1 + Absorption/100)
        val b = a * (1 + absorption / 100.0)
        // Gs = A / (B - C) => C = B - (A / Gs)
        val c = b - (a / gs)

        return ExampleGsCoarseData(
            data = GsCoarseSoilData(
                massDry = String.format(Locale.US, "%.1f", a),
                massSSD = String.format(Locale.US, "%.1f", b),
                massSubmerged = String.format(Locale.US, "%.1f", c)
            ),
            descriptionResId = R.string.example_gs_coarse // 🟢 (تصحيح)
        )
    }
}