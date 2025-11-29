package com.example.soillab.consolidation

import kotlinx.serialization.Serializable

@Serializable
data class ConsolidationData(
    val sampleDiameter: String = "",
    val sampleHeight: String = "",
    val specificGravity: String = "2.70",
    val initialMoisture: String = "",
    val finalMoisture: String = "",
    val readings: List<ConsolidationReading> = listOf(ConsolidationReading())
){
    companion object {
        fun getExampleData(): ConsolidationData {
            return ConsolidationData(
                sampleDiameter = "63.5", // mm
                sampleHeight = "25.4", // mm
                specificGravity = "2.71",
                initialMoisture = "28.5", // %
                finalMoisture = "22.1", // %
                readings = listOf(
                    ConsolidationReading("0", "0.0"),
                    ConsolidationReading("25", "0.12"),
                    ConsolidationReading("50", "0.25"),
                    ConsolidationReading("100", "0.55"),
                    ConsolidationReading("200", "1.10"),
                    ConsolidationReading("400", "1.85"),
                    ConsolidationReading("800", "2.60"),
                    ConsolidationReading("200", "2.40"),
                    ConsolidationReading("50", "2.25")
                )
            )
        }
    }
}

@Serializable
data class ConsolidationReading(
    val pressure: String = "", // kPa
    val finalDialReading: String = "" // mm
)

data class ConsolidationResult(
    val initialVoidRatio: Double = 0.0,
    val compressionIndex: Double = 0.0,
    val recompressionIndex: Double = 0.0,
    val preconsolidationPressure: Double = 0.0,
    val voidRatioPoints: List<Pair<Double, Double>> = emptyList()
)
