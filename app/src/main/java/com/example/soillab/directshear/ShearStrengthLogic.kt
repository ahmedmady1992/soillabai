package com.example.soillab.directshear

import com.example.soillab.data.*


import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.pow

// --- (إضافة جديدة) حساب القص المباشر (Direct Shear) ---

fun calculateDirectShear(data: DirectShearData): DirectShearResult? {
    val points = data.specimens.mapNotNull {
        val normal = it.normalStress.toFloatOrNull()
        val peak = it.peakShearStress.toFloatOrNull()
        if (normal == null || peak == null) null else FloatPair(normal, peak)
    }

    if (points.size < 2) return null // نحتاج نقطتين على الأقل

    // الانحدار الخطي لنقاط الذروة
    val regression = simpleLinearRegression(points)
    val cohesion = regression.intercept // (c = b)
    val frictionAngle = atan(regression.slope).toDegrees() // (phi = atan(m))
    val linePoints = generateRegressionLine(points, regression)

    // (اختياري) حساب الانحدار لنقاط البقايا (Residual)
    val residualPoints = data.specimens.mapNotNull {
        val normal = it.normalStress.toFloatOrNull()
        val residual = it.residualShearStress.toFloatOrNull()
        if (normal == null || residual == null) null else FloatPair(normal, residual)
    }

    var resResult: DirectShearResult? = null
    if (residualPoints.size >= 2) {
        val resRegression = simpleLinearRegression(residualPoints)
        val resCohesion = resRegression.intercept
        val resFrictionAngle = atan(resRegression.slope).toDegrees()
        val resLinePoints = generateRegressionLine(residualPoints, resRegression)

        return DirectShearResult(
            peakFrictionAngle = frictionAngle,
            peakCohesion = cohesion,
            residualFrictionAngle = resFrictionAngle,
            residualCohesion = resCohesion,
            peakRegressionPoints = linePoints,
            residualRegressionPoints = resLinePoints
        )
    }

    return DirectShearResult(
        peakFrictionAngle = frictionAngle,
        peakCohesion = cohesion,
        peakRegressionPoints = linePoints
    )
}

// (دالة مدمجة في object SoilLogic الرئيسي)
fun calculateUnconfinedTest(data: UnconfinedTestData): UnconfinedTestResult? {
    val d_mm = data.sampleDiameter.toDoubleOrNull()
    val h_mm = data.sampleHeight.toDoubleOrNull()
    val p_N = data.peakLoad.toDoubleOrNull()
    val strain_percent = data.strainAtFailure.toDoubleOrNull()

    if (d_mm == null || h_mm == null || p_N == null || strain_percent == null) return null

    val d_m = d_mm / 1000.0
    val h_m = h_mm / 1000.0
    val strain_decimal = strain_percent / 100.0

    val area_m2 = PI * (d_m / 2.0).pow(2)
    val correctedArea_m2 = area_m2 / (1.0 - strain_decimal)

    // Qu (kPa) = P (N) / A (m²) / 1000 (لـ N/m² -> kN/m² = kPa)
    val qu_kPa = (p_N / correctedArea_m2) / 1000.0
    val su_kPa = qu_kPa / 2.0 // Su = Qu / 2

    return UnconfinedTestResult(
        sampleArea = area_m2,
        strainAtFailure = strain_decimal,
        correctedArea = correctedArea_m2,
        unconfinedCompressiveStrength = qu_kPa,
        shearStrength = su_kPa
    )
}

// (دالة مدمجة في object SoilLogic الرئيسي)
fun calculateTriaxialTest(data: TriaxialTestData): TriaxialTestResult? {
    // تحويل بيانات UU إلى نقاط (p, q) لرسم دائرة مور
    // p = (sigma1 + sigma3) / 2
    // q = (sigma1 - sigma3) / 2
    val pqPoints = data.specimens.mapNotNull {
        val s3 = it.confiningStress.toFloatOrNull() // (kPa)
        val ds = it.deviatorStress.toFloatOrNull() // (kPa)
        if (s3 == null || ds == null) null else {
            val s1 = s3 + ds
            val p = (s1 + s3) / 2.0f
            val q = (s1 - s3) / 2.0f // (نصف قطر الدائرة)
            FloatPair(p, q)
        }
    }

    if (pqPoints.size < 2) return null

    // انحدار خطي لنقاط (p, q)
    val regression = simpleLinearRegression(pqPoints)
    val m = regression.slope
    val b = regression.intercept

    // حساب c و phi من (m) و (b)
    // m = sin(phi)
    // b = c * cos(phi)
    val frictionAngleRad = asin(m)
    val frictionAngleDeg = frictionAngleRad.toDegrees()
    val cohesion = b / cos(frictionAngleRad)

    val linePoints = generateRegressionLine(pqPoints, regression)

    return TriaxialTestResult(
        cohesion = cohesion,
        frictionAngle = frictionAngleDeg,
        regressionPoints = linePoints
    )
}

// --- (إضافة جديدة) دوال مساعدة للانحدار الخطي ---

/**
 * حساب الانحدار الخطي البسيط (y = mx + b)
 * (mc = x, dd = y)
 */
private fun simpleLinearRegression(points: List<FloatPair>): LinearRegressionResult {
    val n = points.size
    if (n < 2) return LinearRegressionResult(0f, 0f)

    val sumX = points.sumOf { it.mc.toDouble() }
    val sumY = points.sumOf { it.dd.toDouble() }
    val sumXY = points.sumOf { (it.mc * it.dd).toDouble() }
    val sumX2 = points.sumOf { (it.mc * it.mc).toDouble() }

    val denominator = (n * sumX2 - sumX * sumX)
    if (abs(denominator) < 1e-9) return LinearRegressionResult(
        0f,
        (sumY / n).toFloat()
    ) // خط رأسي أو نقطة واحدة

    val slope = (n * sumXY - sumX * sumY) / denominator
    val intercept = (sumY - slope * sumX) / n

    return LinearRegressionResult(slope.toFloat(), intercept.toFloat())
}

private data class LinearRegressionResult(val slope: Float, val intercept: Float)

/**
 * إنشاء نقاط لرسم خط الانحدار
 */
private fun generateRegressionLine(
    points: List<FloatPair>,
    regression: LinearRegressionResult
): List<FloatPair> {
    if (points.isEmpty()) return emptyList()
    val minX = points.minOf { it.mc }
    val maxX = points.maxOf { it.mc }
    val startY = regression.slope * minX + regression.intercept
    val endY = regression.slope * maxX + regression.intercept
    return listOf(FloatPair(minX, startY), FloatPair(maxX, endY))
}

private fun Float.toDegrees(): Float = (this * 180f / PI).toFloat()
private fun Float.toRadians(): Float = (this * PI / 180f).toFloat()