package com.example.soillab.dcp

import com.example.soillab.data.*


import kotlin.math.pow

object DcpCalculator {
    fun calculateDcpAndCbr(readings: List<DcpReadingPoint>): List<DcpLayerResult> {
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
            .sortedBy { it.second } // تأكد من الترتيب حسب العمق

        if (validReadings.size < 2) return emptyList()

        val resultsList = mutableListOf<DcpLayerResult>()

        for (i in 1 until validReadings.size) {
            val (prevBlows, prevPen) = validReadings[i - 1]
            val (currBlows, currPen) = validReadings[i]

            val blowsInLayer = currBlows - prevBlows
            val penetrationInLayer = currPen - prevPen

            if (blowsInLayer >= 0 && penetrationInLayer > 0) { // Allow 0 blows if penetration happened
                // 1. حساب مؤشر DCP
                val dcpIndex = if (blowsInLayer > 0) {
                    penetrationInLayer / blowsInLayer // (mm/blow)
                } else {
                    Double.POSITIVE_INFINITY // Penetration with 0 blows (very soft)
                }

                // 2. تقدير CBR (معادلة شائعة لجميع أنواع التربة)
                // CBR = 292 / (DCP_Index_mm_blow ^ 1.12)
                val estimatedCbr = if (dcpIndex.isInfinite()) {
                    0.1 // Assign a very small CBR
                } else {
                    292.0 / (dcpIndex.pow(1.12))
                }

                resultsList.add(
                    DcpLayerResult(
                        startDepth = prevPen,
                        endDepth = currPen,
                        dcpIndex = if(dcpIndex.isInfinite()) 999.0 else dcpIndex, // Cap for display
                        estimatedCbr = estimatedCbr
                    )
                )
            }
        }
        return resultsList
    }
}