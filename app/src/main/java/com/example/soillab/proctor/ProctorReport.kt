package com.example.soillab.proctor

data class ProctorReport(
    val parameters: ProctorTest,
    val result: ProctorReportResult?
)

data class ProctorReportResult(
    val maxDryDensity: Float = 0f,
    val optimumMoistureContent: Float = 0f,
    val correctedMDD: Float? = null,
    val correctedOMC: Float? = null,
    val isCorrectionApplied: Boolean = false,
    val fittedCurvePoints: List<com.example.soillab.data.FloatPair> = emptyList(),
    val zavCurvePoints: List<com.example.soillab.data.FloatPair> = emptyList(),
    val points: List<ProctorDataPoint> = emptyList(),
    val achievableDryDensity: Float? = null
)
