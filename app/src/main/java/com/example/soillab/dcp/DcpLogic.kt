package com.example.soillab.dcp

import kotlin.math.pow
import kotlin.math.log10

object DcpCalculator {
    fun calculateDcpAndCbr(readings: List<DcpReadingPoint>): List<DcpLayerResult> {
        // تحويل النصوص إلى أرقام وفلترة القيم الفارغة
        val validReadings = readings
            .mapNotNull {
                val blows = it.cumulativeBlows.toDoubleOrNull()
                val penetration = it.cumulativePenetration.toDoubleOrNull()
                if (blows != null && penetration != null) {
                    Pair(blows, penetration)
                } else {
                    null
                }
            }
            .sortedBy { it.second } // ترتيب حسب العمق (Penetration)

        if (validReadings.size < 2) return emptyList()

        val resultsList = mutableListOf<DcpLayerResult>()

        // البدء من النقطة الثانية لحساب الفرق (Delta)
        for (i in 1 until validReadings.size) {
            val (prevBlows, prevPen) = validReadings[i - 1]
            val (currBlows, currPen) = validReadings[i]

            val blowsInLayer = currBlows - prevBlows
            val penetrationInLayer = currPen - prevPen

            if (blowsInLayer >= 0 && penetrationInLayer > 0) {
                // 1. حساب مؤشر DCP (معدل الاختراق)
                val dcpIndex = if (blowsInLayer > 0) {
                    penetrationInLayer / blowsInLayer // (mm/blow)
                } else {
                    // اختراق بدون ضربات (تربة رخوة جداً)
                    // نعطي قيمة عالية جداً لتقليل CBR
                    100.0
                }

                // 2. تقدير CBR باستخدام معادلة فيلق المهندسين الأمريكي أو TRRL
                // Log10(CBR) = 2.465 - 1.12 * Log10(DCP)
                val estimatedCbr = if (dcpIndex > 0) {
                    10.0.pow(2.465 - 1.12 * log10(dcpIndex))
                } else {
                    0.0
                }

                resultsList.add(
                    DcpLayerResult(
                        depthStart = prevPen,
                        depthEnd = currPen,
                        avgDcpIndex = dcpIndex,
                        estimatedCbr = estimatedCbr
                    )
                )
            }
        }

        // ملاحظة: في الواقع العملي يتم تجميع الطبقات المتشابهة،
        // هنا نعيد النتائج لكل قراءة (Point-to-Point) للتبسيط.
        return resultsList
    }
}