package com.example.soillab.consolidation

import com.example.soillab.data.*


import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

// (دالة مدمجة في object SoilLogic الرئيسي)
fun calculateConsolidation(data: ConsolidationData): ConsolidationResult? {
    val h = data.sampleHeight.toDoubleOrNull()
    val d = data.sampleDiameter.toDoubleOrNull()
    val gs = data.specificGravity.toDoubleOrNull()
    val w_initial = data.initialMoisture.toDoubleOrNull()?.div(100.0)

    if (h == null || d == null || gs == null || w_initial == null) return null

    val area = PI * (d / 2.0).pow(2)
    val h_cm = h / 10.0
    val area_cm2 = area / 100.0
    val vol = h_cm * area_cm2

    // H_solids = (W_dry / (Gs * yw))
    // بما أنه لا يوجد وزن، سنستخدم: e0 = (V_total - V_solids) / V_solids
    // V_voids = V_total * n
    // e = w * Gs (بافتراض التشبع S=1، وهو افتراض شائع لبداية الاختبار)
    val e0 = w_initial * gs
    val h0 = h // (mm)

    val logP_e_Points = mutableListOf<FloatPair>()

    data.readings.forEach {
        val p = it.pressure.toDoubleOrNull()
        val dH_mm = it.finalDialReading.toDoubleOrNull()

        if (p != null && dH_mm != null && p > 0) {
            // delta_e = (dH / H0) * (1 + e0)
            val delta_e = (dH_mm / h0) * (1 + e0)
            val e_current = e0 - delta_e
            logP_e_Points.add(FloatPair(log10(p.toFloat()), e_current.toFloat()))
        }
    }

    if (logP_e_Points.size < 4) return null // نحتاج نقاط كافية

    // حساب Cc و Cr و Pc
    // (هذا يتطلب خوارزمية Casagrande، والتي هي معقدة للتبسيط هنا)
    // تبسيط: افتراض أن Cr هو ميل أول نقطتين، و Cc هو ميل آخر نقطتين
    val regression_cr = simpleLinearRegression(logP_e_Points.take(2))
    val cr = -regression_cr.slope // (سالب لأن الميل سالب)

    val regression_cc = simpleLinearRegression(logP_e_Points.takeLast(2))
    val cc = -regression_cc.slope

    // تقدير Pc (نقطة تقاطع الخطين)
    val m_cr = regression_cr.slope
    val b_cr = regression_cr.intercept
    val m_cc = regression_cc.slope
    val b_cc = regression_cc.intercept

    val denominator = m_cr - m_cc
    if (abs(denominator) < 1e-6) return null // الخطوط متوازية

    // log(P) = (b_cc - b_cr) / (m_cr - m_cc)
    val logPc = (b_cc - b_cr) / denominator
    val pc = 10.0.pow(logPc.toDouble())

    return ConsolidationResult(
        initialVoidRatio = e0,
        compressionIndex = cc.toDouble(),
        recompressionIndex = cr.toDouble(),
        preconsolidationPressure = pc,
        logPressureVoidRatioPoints = logP_e_Points
    )
}

// --- دوال مساعدة للانحدار الخطي ---
 fun simpleLinearRegression(points: List<FloatPair>): LinearRegressionResult {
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

data class LinearRegressionResult(val slope: Float, val intercept: Float)