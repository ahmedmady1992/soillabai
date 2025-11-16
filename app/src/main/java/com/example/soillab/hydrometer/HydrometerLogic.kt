package com.example.soillab.hydrometer

import com.example.soillab.data.*
import kotlin.math.absoluteValue
import kotlin.math.pow
import kotlin.math.sqrt

object HydrometerCalculator {

    // دالة الحساب الرئيسية
    fun calculate(data: HydrometerData): HydrometerResult? {
        val gs = data.specificGravity.toDoubleOrNull() ?: 2.65
        val ws = data.soilWeight.toDoubleOrNull()
        val cm = data.meniscusCorrection.toDoubleOrNull() ?: 0.0
        val cz = data.zeroCorrection.toDoubleOrNull() ?: 0.0
        val cd = data.dispersingAgentCorrection.toDoubleOrNull() ?: 0.0
        val calibTemp = data.testTemperature.toDoubleOrNull() ?: 20.0

        if (ws == null || ws == 0.0) return null

        val resultsList = mutableListOf<HydrometerResultPoint>()

        // (a) - معامل التصحيح لـ Gs
        val a = getGsCorrectionFactor(gs)

        for (reading in data.hydrometerReadings) {
            val t = reading.elapsedTime.toDoubleOrNull()
            val R = reading.hydrometerReading.toDoubleOrNull()
            val T = reading.temperature.toDoubleOrNull()

            if (t == null || R == null || T == null) continue

            // 1. تصحيح درجة الحرارة (Ct)
            val ct = getTemperatureCorrection(T, calibTemp)

            // 2. القراءة المصححة (Rc)
            // Rc = R_actual + Cm - Cz + Ct - Cd
            val rc = R + cm - cz + ct - cd

            // 3. النسبة المئوية المارة (Percent Finer)
            // P = (Rc * a / Ws) * 100
            val percentFiner = (rc * a / ws) * 100

            // 4. العمق الفعال (L) - يعتمد على نوع الهيدروميتر
            val L = getEffectiveDepth(R, data.hydrometerType) // بالـ cm

            // 5. لزوجة الماء (Viscosity - η)
            val viscosity = getWaterViscosity(T) // (Pa·s)

            // 6. ثابت K (لحساب D)
            val K = getKFactor(gs, T)

            // 7. قطر الحبيبة (D)
            // D = K * sqrt(L / t)
            val particleDiameter = K * sqrt(L / t) // D in mm, L in cm, t in min

            resultsList.add(
                HydrometerResultPoint(
                    reading = reading,
                    correctedReading = rc,
                    effectiveDepth = L,
                    particleDiameter = particleDiameter,
                    percentFiner = percentFiner,
                    viscosity = viscosity,
                    K = K
                )
            )
        }
        if (resultsList.isEmpty()) return null
        return HydrometerResult(hydrometerResultPoints = resultsList)
    }


    // معامل تصحيح الوزن النوعي (a)
    fun getGsCorrectionFactor(gs: Double): Double {
        // a = (Gs_assumed * (Gs - Gs_water)) / (Gs * (Gs_assumed - Gs_water))
        // Assuming Gs_assumed = 2.65, Gs_water = 1
        return (2.65 * (gs - 1.0)) / (gs * (2.65 - 1.0))
    }

    // تصحيح درجة الحرارة (Ct)
    fun getTemperatureCorrection(testTemp: Double, calibTemp: Double): Double {
        // (Linear interpolation based on standard ASTM D422 table)
        // (T, Ct): (16, -1.1), (20, 0), (24, 1.3), (28, 2.7)
        val ct_test = when {
            testTemp < 20 -> -1.1 + (testTemp - 16) * (1.1 / 4.0)
            testTemp > 20 -> (testTemp - 20) * (1.3 / 4.0)
            else -> 0.0
        }
        // (تصحيح إضافي إذا كانت درجة حرارة المعايرة مختلفة عن 20)
        val ct_calib = when {
            calibTemp < 20 -> -1.1 + (calibTemp - 16) * (1.1 / 4.0)
            calibTemp > 20 -> (calibTemp - 20) * (1.3 / 4.0)
            else -> 0.0
        }
        return ct_test - ct_calib
    }

    // العمق الفعال (L) لـ 152H
    fun getEffectiveDepth(reading: Double, type: HydrometerType): Double {
        // (Based on ASTM D7928, Table 4 for 152H)
        // L = 16.294 - (0.164 * R_actual) [R is the uncorrected reading]
        return if (type == HydrometerType.H152) {
            16.294 - (0.164 * reading) // L in cm
        } else {
            // (Formula for 151H - an approximation)
            16.0 * (1.0 - (reading / 1000.0) * 0.5)
        }
    }

    // لزوجة الماء (η) بالـ Pa·s
    fun getWaterViscosity(temp: Double): Double {
        // (Approximate formula)
        // (Using a simplified polynomial fit for viscosity in cP (mPa·s))
        // 1.792 (at 0C), 1.002 (at 20C), 0.653 (at 40C)
        // 1 mPa·s = 0.001 Pa·s
        val viscosity_mPas = 1.002 * (20.0/temp).pow(1.1) // Simple approximation
        return viscosity_mPas / 1000.0 // Convert mPa·s to Pa·s
    }

    // وزن وحدة الماء (γw) بالـ g/cm³
    fun getWaterUnitWeight(temp: Double): Double {
        // (Approximate formula)
        return 1.0 - (7.0e-6 * (temp - 4.0).pow(2))
    }

    // ثابت K (ASTM D7928, Equation 13)
    fun getKFactor(gs: Double, temp: Double): Double {
        val viscosity_Pas = getWaterViscosity(temp) // Pa·s
        val unitWeightWater = getWaterUnitWeight(temp) // g/cm³

        // Need viscosity in g·s/cm² (Poise)
        // 1 Pa·s = 10 Poise (g/(cm·s))
        val viscosityPoise = viscosity_Pas * 10.0

        val denominator = 980.7 * (gs - unitWeightWater) // 980.7 cm/s² (g_accel)
        if (denominator.absoluteValue < 1e-9) return 0.0

        // K (for D in mm, L in cm, t in min)
        // D_mm = K * sqrt(L / t_min)
        // K = [ (1800 * η_poise) / (g * (Gs - γw)) ] ^ 0.5 * (10 / sqrt(60))

        val K_cm_s = sqrt((1800.0 * viscosityPoise) / denominator)
        val K_mm_min = (K_cm_s / sqrt(60.0)) * 10.0

        return K_mm_min
    }
}