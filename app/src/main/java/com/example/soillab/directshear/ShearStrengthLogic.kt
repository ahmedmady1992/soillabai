package com.example.soillab.directshear

import com.example.soillab.data.FloatPair
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.max // Import max for coherence

object DirectShearCalculator {

    fun calculate(data: DirectShearData, testId: String): DirectShearResult? {
        // 1. تحويل البيانات والتحقق من صحتها
        val points = data.specimens.mapNotNull {
            val normal = it.normalStress.toFloatOrNull()
            val peak = it.peakShearStress.toFloatOrNull()
            if (normal != null && peak != null) FloatPair(normal, peak) else null
        }

        if (points.size < 2) return null // نحتاج نقطتين على الأقل لرسم خط

        // 2. حساب الذروة (Peak)
        val regression = simpleLinearRegression(points)
        // منع القيم السالبة للتماسك نظرياً في هذا الاختبار إلا إذا كان هناك خطأ في البيانات
        val cohesion = regression.intercept.coerceAtLeast(0f)
        val frictionAngle = atan(regression.slope).toDegrees().coerceAtLeast(0f)

        // توليد نقاط الرسم البياني (تمتد قليلاً من 0 إلى أقصى نقطة)
        val maxNormal = points.maxOf { it.mc }
        val linePoints = listOf(
            FloatPair(0f, cohesion), // نقطة التقاطع مع المحور الصادي
            FloatPair(maxNormal * 1.1f, (regression.slope * maxNormal * 1.1f) + cohesion)
        )

        // 3. حساب المتبقي (Residual) - اختياري
        val residualPoints = data.specimens.mapNotNull {
            val normal = it.normalStress.toFloatOrNull()
            val residual = it.residualShearStress.toFloatOrNull()
            if (normal != null && residual != null) FloatPair(normal, residual) else null
        }

        var resResultData: Pair<Float, Float>? = null
        var resLinePoints: List<FloatPair>? = null

        if (residualPoints.size >= 2) {
            val resRegression = simpleLinearRegression(residualPoints)
            val resCohesion = resRegression.intercept.coerceAtLeast(0f)
            val resFrictionAngle = atan(resRegression.slope).toDegrees().coerceAtLeast(0f)

            resResultData = resCohesion to resFrictionAngle
            resLinePoints = listOf(
                FloatPair(0f, resCohesion),
                FloatPair(maxNormal * 1.1f, (resRegression.slope * maxNormal * 1.1f) + resCohesion)
            )
        }

        return DirectShearResult(
            testId = testId, // Pass testId here
            peakFrictionAngle = frictionAngle.toDouble(),
            peakCohesion = cohesion.toDouble(),
            residualFrictionAngle = resResultData?.second?.toDouble(),
            residualCohesion = resResultData?.first?.toDouble(),
            peakRegressionPoints = linePoints,
            residualRegressionPoints = resLinePoints
        )
    }

    // --- دوال مساعدة (Private) ---

    private data class LinearRegressionResult(val slope: Float, val intercept: Float)

    private fun simpleLinearRegression(points: List<FloatPair>): LinearRegressionResult {
        val n = points.size // Use .size
        if (n < 2) return LinearRegressionResult(0f, 0f)

        val sumX = points.sumOf { it.mc.toDouble() }
        val sumY = points.sumOf { it.dd.toDouble() }
        val sumXY = points.sumOf { (it.mc * it.dd).toDouble() } // Explicit toDouble
        val sumX2 = points.sumOf { (it.mc * it.mc).toDouble() } // Explicit toDouble

        val denominator = (n * sumX2 - sumX * sumX)

        // حماية ضد القسمة على صفر (خط رأسي)
        if (abs(denominator) < 1e-9) {
            return LinearRegressionResult(0f, (sumY / n).toFloat())
        }

        val slope = (n * sumXY - sumX * sumY) / denominator
        val intercept = (sumY - slope * sumX) / n

        return LinearRegressionResult(slope.toFloat(), intercept.toFloat())
    }

    private fun Float.toDegrees(): Float = (this * 180f / PI).toFloat()
}
