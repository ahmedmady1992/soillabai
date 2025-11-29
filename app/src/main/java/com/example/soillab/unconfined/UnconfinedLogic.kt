package com.example.soillab.unconfined

import com.example.soillab.directshear.UnconfinedTestData
import com.example.soillab.directshear.UnconfinedTestResult
import kotlin.math.PI
import kotlin.math.pow

object UnconfinedTestCalculator {

    fun calculate(data: UnconfinedTestData): UnconfinedTestResult? {
        // 1. استخراج البيانات وتحويلها لأرقام
        val d_mm = data.sampleDiameter.toDoubleOrNull()
        val h_mm = data.sampleHeight.toDoubleOrNull()
        val load_N = data.maxLoad.toDoubleOrNull()
        val deformation_mm = data.axialDeformation.toDoubleOrNull()

        // التحقق من صحة البيانات (يجب أن تكون موجودة وغير صفرية للقطر والارتفاع)
        if (d_mm == null || h_mm == null || load_N == null || deformation_mm == null || h_mm == 0.0) {
            return null
        }

        // 2. التحويلات الوحدية
        val d_m = d_mm / 1000.0
        // val h_m = h_mm / 1000.0 // لا نحتاج الارتفاع بالمتر إلا إذا كنا نحسب الحجم

        // 3. حساب الانفعال (Axial Strain)
        // Strain = Delta H / H0
        val strainDecimal = deformation_mm / h_mm
        val strainPercent = strainDecimal * 100.0

        // 4. حساب المساحة المصححة (Corrected Area)
        // A0 = pi * r^2
        // Ac = A0 / (1 - strain)
        val radius_m = d_m / 2.0
        val originalArea_m2 = PI * radius_m.pow(2)

        // حماية من القسمة على صفر إذا كان الانفعال 1 (نظرياً مستحيل في المختبر ولكن برمجياً ممكن)
        val correctedArea_m2 = if (strainDecimal < 1.0) {
            originalArea_m2 / (1.0 - strainDecimal)
        } else {
            originalArea_m2 // حالة خطأ، نعود للمساحة الأصلية
        }

        // 5. حساب الإجهاد (Stress / Strength)
        // Stress = Load / Area
        // Unit: Newton / m² = Pascal -> /1000 -> kPa
        val qu_kPa = (load_N / correctedArea_m2) / 1000.0

        // 6. حساب مقاومة القص (Shear Strength - Su)
        // Su = Qu / 2
        val su_kPa = qu_kPa / 2.0

        return UnconfinedTestResult(
            sampleArea = originalArea_m2,
            axialStrain = strainPercent,
            correctedArea = correctedArea_m2,
            unconfinedCompressiveStrength = qu_kPa,
            shearStrength = su_kPa
        )
    }
}