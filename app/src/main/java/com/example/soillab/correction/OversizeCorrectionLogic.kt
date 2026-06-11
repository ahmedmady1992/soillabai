package com.example.soillab.correction

import com.example.soillab.data.*


object OversizeCorrectionCalculator {
    // γd,T = 1 / [ (Pc / (Gs,c * γw)) + (Pf / γd,f) ]
    // wT = (Pf * wf) + (Pc * wc)
    fun calculate(data: OversizeCorrectionData): OversizeCorrectionResult? {
        val pf = data.percentFine.toDoubleOrNull()?.div(100.0)
        val df = data.fineDryDensity.toDoubleOrNull()
        val wf = data.fineWaterContent.toDoubleOrNull()?.div(100.0)
        val gs_c = data.coarseSpecGravity.toDoubleOrNull()
        val wc = data.coarseWaterContent.toDoubleOrNull()?.div(100.0)
        val yw = data.unitWeightWater.toDoubleOrNull() // (g/cm³ or t/m³)

        if (pf == null || df == null || wf == null || gs_c == null || wc == null || yw == null) return null
        if (pf < 0 || pf > 1.0 || df <= 0 || gs_c <= 0 || yw <= 0) return null

        val pc = 1.0 - pf // النسبة المئوية للحصى (عشري)

        // 1. الكثافة الجافة المصححة
        val part1 = pc / (gs_c * yw)
        val part2 = pf / df
        if ((part1 + part2) == 0.0) return null
        val correctedDryDensity = 1.0 / (part1 + part2)

        // 2. المحتوى المائي المصحح
        val correctedWaterContent = (pf * wf + pc * wc) * 100.0 // (كنسبة مئوية)

        return OversizeCorrectionResult(
            percentFine = pf * 100.0,
            percentCoarse = pc * 100.0,
            correctedDryDensity = correctedDryDensity,
            correctedWaterContent = correctedWaterContent,
            isOversizeExceedingLimit = (pc * 100.0) > 30.0
        )
    }
}