package com.example.soillab.triaxial

import com.example.soillab.data.FloatPair
import com.example.soillab.triaxial.TriaxialTestData
import com.example.soillab.triaxial.TriaxialTestResult
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos

object TriaxialTestCalculator {

    fun calculate(data: TriaxialTestData): TriaxialTestResult? {
        // 1. تحويل البيانات إلى أرقام (تجاهل القيم الفارغة)
        // p = (sigma1 + sigma3) / 2
        // q = (sigma1 - sigma3) / 2 (نصف قطر الدائرة)
        // sigma1 = sigma3 + deviatorStress

        val pqPoints = data.specimens.mapNotNull {
            val s3 = it.confiningStress.toFloatOrNull() // Sigma 3 (Cell Pressure)
            val ds = it.deviatorStress.toFloatOrNull()  // Deviator Stress

            if (s3 != null && ds != null) {
                val s1 = s3 + ds
                val p = (s1 + s3) / 2.0f
                val q = (s1 - s3) / 2.0f
                FloatPair(p, q)
            } else {
                null
            }
        }

        // نحتاج نقطتين على الأقل لعمل انحدار خطي
        if (pqPoints.size < 2) return null

        // 2. الانحدار الخطي لنقاط (p, q)
        // المعادلة: q = m*p + b
        // حيث زاوية ميل الخط (alpha) = arctan(m)
        val regression = simpleLinearRegression(pqPoints)
        val m = regression.slope // tan(alpha)
        val b = regression.intercept // a

        // 3. استنتاج معاملات القص (Shear Strength Parameters)
        // العلاقة الهندسية بين خط p-q (modified failure envelope) وخط Mohr-Coulomb:
        // sin(phi) = tan(alpha) = m
        // c = a / cos(phi)

        // حماية القيم (sin(phi) يجب أن لا يتجاوز 1)
        val sinPhi = m.coerceIn(-1f, 1f)

        val phiRad = asin(sinPhi) // phi بالراديان
        val phiDeg = phiRad.toDegrees() // phi بالدرجات

        // تجنب القسمة على صفر إذا كانت phi = 90 (نظرياً مستحيل للتربة)
        val cosPhi = cos(phiRad)
        val cohesion = if (abs(cosPhi) > 1e-6) b / cosPhi else 0f

        // 4. توليد نقاط لرسم خط الانحدار (p-q line)
        val linePoints = generateRegressionLine(pqPoints, regression)

        return TriaxialTestResult(
            cohesion = cohesion.coerceAtLeast(0f).toDouble(), // التماسك لا يكون سالب
            frictionAngle = phiDeg.coerceAtLeast(0f).toDouble(), // زاوية الاحتكاك لا تكون سالبة
            regressionPoints = linePoints
        )
    }

    // --- دوال مساعدة للانحدار الخطي (نسخة خاصة لهذا الملف لتجنب الاعتمادية) ---

    private data class LinearRegressionResult(val slope: Float, val intercept: Float)

    private fun simpleLinearRegression(points: List<FloatPair>): LinearRegressionResult {
        val n = points.size
        if (n < 2) return LinearRegressionResult(0f, 0f)

        val sumX = points.sumOf { it.mc.toDouble() }
        val sumY = points.sumOf { it.dd.toDouble() }
        val sumXY = points.sumOf { (it.mc * it.dd).toDouble() }
        val sumX2 = points.sumOf { (it.mc * it.mc).toDouble() }

        val denominator = (n * sumX2 - sumX * sumX)

        if (abs(denominator) < 1e-9) {
            return LinearRegressionResult(0f, (sumY / n).toFloat())
        }

        val slope = (n * sumXY - sumX * sumY) / denominator
        val intercept = (sumY - slope * sumX) / n

        return LinearRegressionResult(slope.toFloat(), intercept.toFloat())
    }

    private fun generateRegressionLine(points: List<FloatPair>, regression: LinearRegressionResult): List<FloatPair> {
        if (points.isEmpty()) return emptyList()
        val minP = 0f // نبدأ الرسم من المحور الصادي
        val maxP = points.maxOf { it.mc } * 1.2f // نمد الخط قليلاً

        val startQ = regression.intercept
        val endQ = regression.slope * maxP + regression.intercept

        return listOf(FloatPair(minP, startQ), FloatPair(maxP, endQ))
    }

    private fun Float.toDegrees(): Float = (this * 180f / PI).toFloat()
}