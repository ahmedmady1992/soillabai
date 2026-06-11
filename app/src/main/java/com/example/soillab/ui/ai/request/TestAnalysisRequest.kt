package com.example.soillab.ui.ai.request

import com.example.soillab.sieveanalysis.SieveUiModel
import com.example.soillab.data.HydrometerResultPoint
import com.example.soillab.specificgravity.GsFineSoilData
import com.example.soillab.permeability.PermeabilityData

sealed interface TestAnalysisRequest {
    data class SieveAnalysis(
        val classification: String,
        val gravel: Double,
        val sand: Double,
        val fines: Double,
        val cu: Double?,
        val cc: Double?,
        val sieveData: List<SieveUiModel> = emptyList()
    ) : TestAnalysisRequest

    data class AtterbergLimits(
        val liquidLimit: Float?,
        val plasticLimit: Float?,
        val plasticityIndex: Float?,
        val classification: String = "N/A"
    ) : TestAnalysisRequest

    data class Proctor(
        val mdd: Float,
        val omc: Float,
        val type: String
    ) : TestAnalysisRequest

    data class CBR(
        val cbrValue: Double,
        val swell: Double?,
        val moisture: String,
        val density: String,
        val isDesign: Boolean = false
    ) : TestAnalysisRequest

    data class FieldDensity(
        val dryDensity: Double,
        val moisture: Double,
        val compactionPercent: Double?,
        val requiredCompaction: Double = 95.0
    ) : TestAnalysisRequest

    data class ShearStrength(
        val testType: String,
        val cohesion: Double?,
        val frictionAngle: Double?,
        val peakStress: Double? = null
    ) : TestAnalysisRequest

    data class SpecificGravity(
        val meanGs: Double,
        val stdDev: Double,
        val trials: List<GsFineSoilData>
    ) : TestAnalysisRequest

    data class Hydrometer(
        val soilWeight: Double,
        val gs: Double,
        val testTemp: Double,
        val resultPoints: List<HydrometerResultPoint>
    ) : TestAnalysisRequest

    data class Consolidation(
        val cc: Double,
        val pc: Double,
        val initialVoidRatio: Double,
        val cr: Double? = null
    ) : TestAnalysisRequest

    data class Permeability(
        val k: Double,
        val testType: String,
        val data: PermeabilityData
    ) : TestAnalysisRequest

    data class AggregateQuality(
        val testName: String,
        val resultValue: Double,
        val unit: String = "%",
        val isPassing: Boolean?,
        val additionalContext: String = ""
    ) : TestAnalysisRequest

    data class AdvancedGeotechnical(
        val testName: String,
        val metrics: Map<String, Any>,
        val engineeringGoal: String = "Engineering Assessment"
    ) : TestAnalysisRequest

    data class AsphaltMarshall(
        val stability: Double,
        val flow: Double,
        val vtm: Double,
        val mixType: String = "Marshall Mix"
    ) : TestAnalysisRequest

    data class AsphaltMarshallDesign(
        val oac: Double,
        val trafficCategory: String,
        val maxStability: Double,
        val flowAtOac: Double,
        val vtmAtOac: Double,
        val vmaAtOac: Double
    ) : TestAnalysisRequest

    data class AsphaltGmm(
        val gmm: Double,
        val targetGmm: Double
    ) : TestAnalysisRequest

    data class AsphaltExtraction(
        val bitumenPercent: Double,
        val targetBitumen: Double
    ) : TestAnalysisRequest

    data class AsphaltCore(
        val avgCompaction: Double,
        val stdDev: Double,
        val layer: String
    ) : TestAnalysisRequest

    data class DCP(
        val totalDepth: Double,
        val layerCount: Int,
        val metrics: Map<String, Any> = emptyMap()
    ) : TestAnalysisRequest

    data class RelativeDensity(
        val relativeDensity: Double,
        val dryDensity: Double,
        val moisture: Double
    ) : TestAnalysisRequest

    data class ResilientModulus(
        val testType: String,
        val bulkStressRange: String,
        val modulusRange: String,
        val finalResult: Double
    ) : TestAnalysisRequest

    data class AsphaltSprayRate(
        val actualRate: Double,
        val targetRate: Double,
        val deviation: Double
    ) : TestAnalysisRequest

    data class ExtractedSieve(
        val bitumenContent: Double,
        val passingSieves: List<String>
    ) : TestAnalysisRequest

    data class AsphaltTSR(
        val tsrPercent: Double,
        val dryStrength: Double,
        val wetStrength: Double
    ) : TestAnalysisRequest

    data class AsphaltSGC(
        val airVoids: Double,
        val nDesign: Int,
        val gmm: Double
    ) : TestAnalysisRequest

    data class AsphaltAggregateBlend(
        val combinedGsb: Double,
        val combinedAbs: Double,
        val binCount: Int,
        val totalPercentage: Double
    ) : TestAnalysisRequest
}
