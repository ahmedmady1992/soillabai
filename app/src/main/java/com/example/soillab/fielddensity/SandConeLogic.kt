package com.example.soillab.fielddensity

import com.example.soillab.data.*
import java.util.Locale
import com.example.soillab.R
import kotlin.random.Random

object SandConeCalculator {
    // حساب نتائج اختبار المخروط الرملي (AASHTO T 191)
    fun calculate(
        calib: SandConeCalibrationData,
        field: SandConeFieldData,
        proctorMDD: Double? // MDD من اختبار بروكتور (t/m³)
    ): SandConeResult? {
        val sandDensity = calib.sandDensity.toDoubleOrNull()
        val coneWeight = calib.coneWeight.toDoubleOrNull()
        val initialWeight = field.initialWeight.toDoubleOrNull()
        val finalWeight = field.finalWeight.toDoubleOrNull()
        val wetSoilWeight = field.wetSoilWeight.toDoubleOrNull()
        val moistureContent = field.moistureContent.toDoubleOrNull()
        val requiredCompaction = field.requiredCompaction.toDoubleOrNull() ?: 95.0

        if (sandDensity == null || coneWeight == null || initialWeight == null ||
            finalWeight == null || wetSoilWeight == null || moistureContent == null || sandDensity <= 0) {
            return null
        }

        // 1. كتلة الرمل المستخدمة لملء الحفرة والمخروط
        val totalSandUsed = initialWeight - finalWeight
        // 2. كتلة الرمل في الحفرة فقط
        val sandInHole = totalSandUsed - coneWeight
        // 3. حجم الحفرة
        val holeVolume = sandInHole / sandDensity // (g / (g/cm³)) = cm³
        // 4. الكثافة الرطبة للتربة
        val wetDensity = wetSoilWeight / holeVolume // g/cm³ (or t/m³)
        // 5. الكثافة الجافة
        val dryDensity = wetDensity / (1 + (moistureContent / 100.0))

        // 6. نسبة الدمك
        val compactionPercentage = if (proctorMDD != null && proctorMDD > 0) {
            (dryDensity / proctorMDD) * 100.0
        } else {
            null
        }

        return SandConeResult(
            sandInHoleWeight = sandInHole,
            holeVolume = holeVolume,
            wetDensity = wetDensity,
            dryDensity = dryDensity,
            proctorMDD = proctorMDD,
            compactionPercentage = compactionPercentage,
            requiredCompaction = requiredCompaction
        )
    }
}

// إنشاء بيانات مثال لاختبار المخروط الرملي
object SandConeExampleDataGenerator {
    fun generate(): ExampleSandConeData {
        val sandDensity = Random.nextDouble(1.35, 1.45)
        val coneWeight = Random.nextDouble(1800.0, 1900.0)
        val holeVolume = Random.nextDouble(1500.0, 2000.0) // cm³
        val dryDensity = Random.nextDouble(1.85, 2.05) // t/m³
        val moisture = Random.nextDouble(8.0, 12.0)

        val wetDensity = dryDensity * (1 + moisture / 100.0)
        val wetSoilWeight = wetDensity * holeVolume // g
        val sandInHole = holeVolume * sandDensity // g
        val totalSandUsed = sandInHole + coneWeight

        val initialWeight = Random.nextDouble(7000.0, 8000.0)
        val finalWeight = initialWeight - totalSandUsed

        return ExampleSandConeData(
            calibrationData = SandConeCalibrationData(
                sandDensity = String.format(Locale.US, "%.3f", sandDensity),
                coneWeight = String.format(Locale.US, "%.1f", coneWeight)
            ),
            fieldTestData = SandConeFieldData(
                initialWeight = String.format(Locale.US, "%.1f", initialWeight),
                finalWeight = String.format(Locale.US, "%.1f", finalWeight),
                wetSoilWeight = String.format(Locale.US, "%.1f", wetSoilWeight),
                moistureContent = String.format(Locale.US, "%.1f", moisture),
                requiredCompaction = "95.0"
            ),
            descriptionResId = R.string.example_sand_cone // 🟢 (تصحيح)
        )
    }
}