package com.example.soillab.resilientmodulus

import com.example.soillab.consolidation.simpleLinearRegression
import com.example.soillab.data.*
import java.util.Locale
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.random.Random

object ResilientModulusCalculator {

    // معادلة AASHTO T307
    // Mr = (k1 * Theta^k2)
    // نحتاج إلى تحويلها إلى log-log: log(Mr) = log(k1) + k2 * log(Theta)
    // هذا انحدار خطي: Y = b + mX
    // Y = log(Mr), X = log(Theta), b = log(k1), m = k2
    fun calculate(
        sequences: List<ModulusTestPoint>,
        sampleHeightMm: Double, // 🟢 (تعديل)
        sampleDiameterMm: Double // 🟢 (تعديل)
    ): ResilientModulusResult? {
        if (sampleHeightMm <= 0 || sampleDiameterMm <= 0) return null // 🟢 (تعديل)
        val area = (PI * sampleDiameterMm.pow(2)) / 4.0 // mm² // 🟢 (تعديل)

        val points = mutableListOf<CalculatedMrPoint>()

        // حساب Mr و Theta لكل نقطة
        sequences.forEach {
            val deformation_mm = it.resilientDeformation_mm.toDoubleOrNull()
            if (deformation_mm != null && deformation_mm > 0) {
                // 🟢 (تصحيح) تحويل الإجهاد الدوري (kPa) إلى قوة (N) ثم إلى إجهاد (MPa)
                // P_N = (Stress_kPa * 1000 * Area_m2) = (Stress_kPa * Area_mm2 / 1000)
                val deviatorLoad_N = (it.cyclicStress * 1000.0) * (area / 1_000_000.0) // 🟢 هذا ليس صحيحاً
                // الإجهاد (MPa = N/mm²) = (القوة N) / (المساحة mm²)
                // الإجهاد (kPa) = الإجهاد (Pa) / 1000 = (القوة N / المساحة m²) / 1000
                // (Stress_kPa * 1000) = N / (Area_mm² / 1_000_000)
                // (Stress_kPa / 1000) = N / Area_mm² = MPa
                val deviatorStress_MPa = it.cyclicStress / 1000.0 // 🟢 (تصحيح) kPa -> MPa

                val resilientStrain = deformation_mm / sampleHeightMm // (mm/mm) // 🟢 (تعديل)

                if (resilientStrain == 0.0) return@forEach // تجنب القسمة على صفر

                val mr = deviatorStress_MPa / resilientStrain // (MPa)

                // Theta (kPa) = 3 * confining + deviator (kPa)
                val theta = 3 * it.confiningStress + it.cyclicStress // (kPa)

                if (mr > 0 && theta > 0) {
                    points.add(CalculatedMrPoint(theta, mr))
                }
            }
        }

        if (points.size < 2) return null // نحتاج نقطتين على الأقل للانحدار

        // تحويل إلى log-log
        val logPoints = points.map {
            FloatPair(log10(it.bulkStress_kPa.toFloat()), log10(it.mr_MPa.toFloat()))
        }

        // إجراء الانحدار الخطي
        val regression = simpleLinearRegression(logPoints)

        val k2 = regression.slope // m = k2
        val k1 = 10.0.pow(regression.intercept.toDouble()) // b = log(k1) => k1 = 10^b

        // حساب R^2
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
            calculatedPoints = points,
            k1 = k1,
            k2 = k2.toDouble(),
            rSquared = rSquared
        )
    }
}

// --- (إضافة) مولد بيانات مثال لمعامل المرونة ---
object ResilientModulusExampleDataGenerator {

    // 🟢 التصحيح: إضافة الدالة المساعدة المفقودة
    fun getStandardSequences(type: ModulusTestType): List<ModulusTestPoint> {
        return if (type == ModulusTestType.SUBGRADE) {
            // AASHTO T307 - تسلسل التربة الناعمة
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
            // AASHTO T307 - تسلسل مواد الأساس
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
        // K1 و K2 افتراضية لتربة جيدة
        val k1 = Random.nextDouble(20.0, 40.0) // (MPa)
        val k2 = Random.nextDouble(0.5, 0.7)
        val height_mm = 140.0

        return sequences.map {
            val theta = 3 * it.confiningStress + it.cyclicStress
            val mr_mpa = k1 * theta.pow(k2)
            val strain = it.cyclicStress / mr_mpa // (kPa / MPa -> خطأ، يجب توحيد الوحدات)

            val deviatorStress_mpa = it.cyclicStress / 1000.0 // kPa -> MPa
            val resilientStrain = deviatorStress_mpa / mr_mpa // (MPa / MPa)
            val deformation_mm = resilientStrain * height_mm

            // إضافة تشويش
            val noisyDeformation = deformation_mm * (1.0 + Random.nextDouble(-0.03, 0.03))

            it.copy(
                resilientDeformation_mm = String.format(Locale.US, "%.4f", noisyDeformation)
            )
        }
    }
}