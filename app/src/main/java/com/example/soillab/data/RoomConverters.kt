@file:OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)

package com.example.soillab.data

import androidx.room.TypeConverter
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual

// 🟢 استيرادات الكيانات الأساسية (بقيت في data)
import com.example.soillab.data.ClosedFloatRangeSerializer
import com.example.soillab.data.FloatPair
import com.example.soillab.data.MoistureRange
import com.example.soillab.data.AdvancedClassificationResult
import com.example.soillab.data.ConstructionRecommendation
import com.example.soillab.data.ComplianceLevel
import com.example.soillab.data.DataQuality
import com.example.soillab.data.Priority
import com.example.soillab.data.ReliabilityLevel
import com.example.soillab.data.Compressibility
import com.example.soillab.data.FrostSusceptibility
import com.example.soillab.data.Permeability
import com.example.soillab.data.ShearStrength
import com.example.soillab.data.SwellPotential
import com.example.soillab.data.SpecificationLimit

// 🟢 استيرادات الاختبارات من البكيجات الجديدة (Packages)
// يرجى التأكد من أن أسماء البكيجات تطابق مجلداتك

// Liquid Limit / Atterberg
import com.example.soillab.liquidlimittest.CalculationResult
import com.example.soillab.liquidlimittest.DataPoint
import com.example.soillab.liquidlimittest.LiquidLimitSample
import com.example.soillab.liquidlimittest.PlasticLimitSample

// CBR
import com.example.soillab.cbr.CBRCalculationResult
import com.example.soillab.cbr.CBRDataPoint
import com.example.soillab.cbr.CBRInsights
import com.example.soillab.cbr.TestPurpose

// Sieve Analysis
import com.example.soillab.sieveanalysis.SieveAnalysisResult
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SampleType

// Proctor
import com.example.soillab.proctor.ProctorDataPoint
import com.example.soillab.proctor.ProctorResult
import com.example.soillab.proctor.ProctorTestType

// Specific Gravity
import com.example.soillab.specificgravity.GsCoarseSoilData
import com.example.soillab.specificgravity.GsFineSoilData
import com.example.soillab.specificgravity.GsResult
import com.example.soillab.specificgravity.GsTestType

// Field Density (Sand Cone)
import com.example.soillab.fielddensity.SandConeCalibrationData
import com.example.soillab.fielddensity.SandConeFieldData
import com.example.soillab.fielddensity.SandConeResult

// Aggregate Quality
import com.example.soillab.aggquality.LAAbrasionData
import com.example.soillab.aggquality.LAAbrasionResult
import com.example.soillab.aggquality.ParticleShapeData
import com.example.soillab.aggquality.ParticleShapeResult
import com.example.soillab.aggquality.ParticleShapeType
import com.example.soillab.aggquality.ClayLumpsData
import com.example.soillab.aggquality.ClayLumpsResult
import com.example.soillab.aggquality.SandEquivalentData
import com.example.soillab.aggquality.SandEquivalentReading
import com.example.soillab.aggquality.SandEquivalentResult
import com.example.soillab.aggquality.SoundnessData
import com.example.soillab.aggquality.SoundnessFraction
import com.example.soillab.aggquality.SoundnessSolutionType
import com.example.soillab.aggquality.SoundnessTestResult

// Resilient Modulus
import com.example.soillab.resilientmodulus.ResilientModulusResult
import com.example.soillab.resilientmodulus.CalculatedMrPoint
import com.example.soillab.resilientmodulus.ModulusTestPoint
import com.example.soillab.resilientmodulus.ModulusTestType

// Oversize Correction
import com.example.soillab.correction.OversizeCorrectionData
import com.example.soillab.correction.OversizeCorrectionResult

// Direct Shear
import com.example.soillab.directshear.DirectShearData
import com.example.soillab.directshear.DirectShearResult
import com.example.soillab.directshear.DirectShearSpecimenPoint

// Unconfined Compression

// Triaxial

// Consolidation
import com.example.soillab.consolidation.ConsolidationData
import com.example.soillab.consolidation.ConsolidationResult
import com.example.soillab.consolidation.ConsolidationReading

// Hydrometer
import com.example.soillab.hydrometer.HydrometerData
import com.example.soillab.hydrometer.HydrometerResult
import com.example.soillab.hydrometer.HydrometerReadingPoint
import com.example.soillab.hydrometer.HydrometerResultPoint

// Permeability
import com.example.soillab.permeability.PermeabilityData
import com.example.soillab.permeability.PermeabilityResult
import com.example.soillab.permeability.PermeabilityTestType

// DCP
import com.example.soillab.dcp.DcpResult
import com.example.soillab.dcp.DcpLayerResult
import com.example.soillab.dcp.DcpReadingPoint

// Material Strength (UCS/ITS)
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.MaterialStrengthResult
import com.example.soillab.strength.StrengthTestType

// FWD
import com.example.soillab.fwd.FwdData
import com.example.soillab.fwd.FwdSensorReading

// Aggregate Properties (SG & Unit Weight)
import com.example.soillab.aggregate.AggregateSgData
import com.example.soillab.aggregate.AggregateSgResult
import com.example.soillab.aggregate.AggregateSgTestType
import com.example.soillab.aggregate.UnitWeightData
import com.example.soillab.aggregate.UnitWeightResult
import com.example.soillab.directshear.TriaxialSpecimenPoint
import com.example.soillab.directshear.TriaxialTestData
import com.example.soillab.directshear.TriaxialTestResult
import com.example.soillab.directshear.UnconfinedTestData
import com.example.soillab.directshear.UnconfinedTestResult
import com.example.soillab.sieveanalysis.FrostSusceptibilityResult
import com.example.soillab.sieveanalysis.PredictedProperties
import com.example.soillab.sieveanalysis.SoilClassificationResult
import kotlinx.serialization.builtins.serializer

/**
 * ملف يحتوي على جميع محولات الأنواع (TypeConverters) التي يحتاجها Room.
 */
class RoomConverters {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        serializersModule = SerializersModule {
            contextual(ClosedFloatRangeSerializer)
        }
    }

    // --- محولات الكائنات الفردية (Single Objects) ---

    @TypeConverter
    fun fromCalculationResult(value: CalculationResult?): String = json.encodeToString(CalculationResult.serializer().nullable, value)
    @TypeConverter
    fun toCalculationResult(value: String): CalculationResult? = json.decodeFromString(CalculationResult.serializer().nullable, value)

    @TypeConverter
    fun fromCBRCalculationResult(value: CBRCalculationResult?): String = json.encodeToString(CBRCalculationResult.serializer().nullable, value)
    @TypeConverter
    fun toCBRCalculationResult(value: String): CBRCalculationResult? = json.decodeFromString(CBRCalculationResult.serializer().nullable, value)

    @TypeConverter
    fun fromSieveAnalysisResult(value: SieveAnalysisResult?): String = json.encodeToString(SieveAnalysisResult.serializer().nullable, value)
    @TypeConverter
    fun toSieveAnalysisResult(value: String): SieveAnalysisResult? = json.decodeFromString(SieveAnalysisResult.serializer().nullable, value)

    @TypeConverter
    fun fromProctorResult(value: ProctorResult?): String = json.encodeToString(ProctorResult.serializer().nullable, value)
    @TypeConverter
    fun toProctorResult(value: String): ProctorResult? = json.decodeFromString(ProctorResult.serializer().nullable, value)

    @TypeConverter
    fun fromGsResult(value: GsResult?): String = json.encodeToString(GsResult.serializer().nullable, value)
    @TypeConverter
    fun toGsResult(value: String): GsResult? = json.decodeFromString(GsResult.serializer().nullable, value)

    @TypeConverter
    fun fromSandConeResult(value: SandConeResult?): String = json.encodeToString(SandConeResult.serializer().nullable, value)
    @TypeConverter
    fun toSandConeResult(value: String): SandConeResult? = json.decodeFromString(SandConeResult.serializer().nullable, value)

    @TypeConverter
    fun fromLAAbrasionResult(value: LAAbrasionResult?): String = json.encodeToString(LAAbrasionResult.serializer().nullable, value)
    @TypeConverter
    fun toLAAbrasionResult(value: String): LAAbrasionResult? = json.decodeFromString(LAAbrasionResult.serializer().nullable, value)

    @TypeConverter
    fun fromParticleShapeResult(value: ParticleShapeResult?): String = json.encodeToString(ParticleShapeResult.serializer().nullable, value)
    @TypeConverter
    fun toParticleShapeResult(value: String): ParticleShapeResult? = json.decodeFromString(ParticleShapeResult.serializer().nullable, value)

    @TypeConverter
    fun fromClayLumpsResult(value: ClayLumpsResult?): String = json.encodeToString(ClayLumpsResult.serializer().nullable, value)
    @TypeConverter
    fun toClayLumpsResult(value: String): ClayLumpsResult? = json.decodeFromString(ClayLumpsResult.serializer().nullable, value)

    @TypeConverter
    fun fromSandEquivalentResult(value: SandEquivalentResult?): String = json.encodeToString(SandEquivalentResult.serializer().nullable, value)
    @TypeConverter
    fun toSandEquivalentResult(value: String): SandEquivalentResult? = json.decodeFromString(SandEquivalentResult.serializer().nullable, value)

    @TypeConverter
    fun fromSoundnessTestResult(value: SoundnessTestResult?): String = json.encodeToString(SoundnessTestResult.serializer().nullable, value)
    @TypeConverter
    fun toSoundnessTestResult(value: String): SoundnessTestResult? = json.decodeFromString(SoundnessTestResult.serializer().nullable, value)

    @TypeConverter
    fun fromSoundnessData(value: SoundnessData?): String = json.encodeToString(SoundnessData.serializer().nullable, value)
    @TypeConverter
    fun toSoundnessData(value: String): SoundnessData? = json.decodeFromString(SoundnessData.serializer().nullable, value)

    @TypeConverter
    fun fromSandEquivalentData(value: SandEquivalentData?): String = json.encodeToString(SandEquivalentData.serializer().nullable, value)
    @TypeConverter
    fun toSandEquivalentData(value: String): SandEquivalentData? = json.decodeFromString(SandEquivalentData.serializer().nullable, value)

    @TypeConverter
    fun fromResilientModulusResult(value: ResilientModulusResult?): String = json.encodeToString(ResilientModulusResult.serializer().nullable, value)
    @TypeConverter
    fun toResilientModulusResult(value: String): ResilientModulusResult? = json.decodeFromString(ResilientModulusResult.serializer().nullable, value)

    @TypeConverter
    fun fromOversizeCorrectionData(value: OversizeCorrectionData?): String = json.encodeToString(OversizeCorrectionData.serializer().nullable, value)
    @TypeConverter
    fun toOversizeCorrectionData(value: String): OversizeCorrectionData? = json.decodeFromString(OversizeCorrectionData.serializer().nullable, value)

    @TypeConverter
    fun fromOversizeCorrectionResult(value: OversizeCorrectionResult?): String = json.encodeToString(OversizeCorrectionResult.serializer().nullable, value)
    @TypeConverter
    fun toOversizeCorrectionResult(value: String): OversizeCorrectionResult? = json.decodeFromString(OversizeCorrectionResult.serializer().nullable, value)

    @TypeConverter
    fun fromDirectShearResult(value: DirectShearResult?): String = json.encodeToString(DirectShearResult.serializer().nullable, value)
    @TypeConverter
    fun toDirectShearResult(value: String): DirectShearResult? = json.decodeFromString(DirectShearResult.serializer().nullable, value)

    @TypeConverter
    fun fromDirectShearData(value: DirectShearData?): String = json.encodeToString(DirectShearData.serializer().nullable, value)
    @TypeConverter
    fun toDirectShearData(value: String): DirectShearData? = json.decodeFromString(DirectShearData.serializer().nullable, value)

    @TypeConverter
    fun fromUnconfinedTestData(value: UnconfinedTestData?): String = json.encodeToString(
        UnconfinedTestData.serializer().nullable, value)
    @TypeConverter
    fun toUnconfinedTestData(value: String): UnconfinedTestData? = json.decodeFromString(UnconfinedTestData.serializer().nullable, value)

    @TypeConverter
    fun fromUnconfinedTestResult(value: UnconfinedTestResult?): String = json.encodeToString(UnconfinedTestResult.serializer().nullable, value)
    @TypeConverter
    fun toUnconfinedTestResult(value: String): UnconfinedTestResult? = json.decodeFromString(UnconfinedTestResult.serializer().nullable, value)

    @TypeConverter
    fun fromTriaxialTestData(value: TriaxialTestData?): String = json.encodeToString(TriaxialTestData.serializer().nullable, value)
    @TypeConverter
    fun toTriaxialTestData(value: String): TriaxialTestData? = json.decodeFromString(TriaxialTestData.serializer().nullable, value)

    @TypeConverter
    fun fromTriaxialTestResult(value: TriaxialTestResult?): String = json.encodeToString(TriaxialTestResult.serializer().nullable, value)
    @TypeConverter
    fun toTriaxialTestResult(value: String): TriaxialTestResult? = json.decodeFromString(TriaxialTestResult.serializer().nullable, value)

    @TypeConverter
    fun fromConsolidationData(value: ConsolidationData?): String = json.encodeToString(ConsolidationData.serializer().nullable, value)
    @TypeConverter
    fun toConsolidationData(value: String): ConsolidationData? = json.decodeFromString(ConsolidationData.serializer().nullable, value)

    @TypeConverter
    fun fromConsolidationResult(value: ConsolidationResult?): String = json.encodeToString(ConsolidationResult.serializer().nullable, value)
    @TypeConverter
    fun toConsolidationResult(value: String): ConsolidationResult? = json.decodeFromString(ConsolidationResult.serializer().nullable, value)


    @TypeConverter
    fun fromAdvancedClassificationResult(value: AdvancedClassificationResult?): String = json.encodeToString(AdvancedClassificationResult.serializer().nullable, value)
    @TypeConverter
    fun toAdvancedClassificationResult(value: String): AdvancedClassificationResult? = json.decodeFromString(AdvancedClassificationResult.serializer().nullable, value)

    @TypeConverter
    fun fromCBRInsights(value: CBRInsights?): String = json.encodeToString(CBRInsights.serializer().nullable, value)
    @TypeConverter
    fun toCBRInsights(value: String): CBRInsights? = json.decodeFromString(CBRInsights.serializer().nullable, value)

    @TypeConverter
    fun fromSoilClassificationResult(value: SoilClassificationResult?): String = json.encodeToString(SoilClassificationResult.serializer().nullable, value)
    @TypeConverter
    fun toSoilClassificationResult(value: String): SoilClassificationResult? = json.decodeFromString(SoilClassificationResult.serializer().nullable, value)

    @TypeConverter
    fun fromFrostSusceptibilityResult(value: FrostSusceptibilityResult?): String = json.encodeToString(FrostSusceptibilityResult.serializer().nullable, value)
    @TypeConverter
    fun toFrostSusceptibilityResult(value: String): FrostSusceptibilityResult? = json.decodeFromString(FrostSusceptibilityResult.serializer().nullable, value)

    @TypeConverter
    fun fromPredictedProperties(value: PredictedProperties?): String = json.encodeToString(PredictedProperties.serializer().nullable, value)
    @TypeConverter
    fun toPredictedProperties(value: String): PredictedProperties? = json.decodeFromString(PredictedProperties.serializer().nullable, value)

    @TypeConverter
    fun fromFloatPair(value: FloatPair?): String = json.encodeToString(FloatPair.serializer().nullable, value)
    @TypeConverter
    fun toFloatPair(value: String): FloatPair? = json.decodeFromString(FloatPair.serializer().nullable, value)

    @TypeConverter
    fun fromClosedFloatRange(value: ClosedRange<Float>?): String = json.encodeToString(ClosedFloatRangeSerializer.nullable, value)
    @TypeConverter
    fun toClosedFloatRange(value: String): ClosedRange<Float>? = json.decodeFromString(ClosedFloatRangeSerializer.nullable, value)

    @TypeConverter
    fun fromGsFineSoilData(value: GsFineSoilData?): String = json.encodeToString(GsFineSoilData.serializer().nullable, value)
    @TypeConverter
    fun toGsFineSoilData(value: String): GsFineSoilData? = json.decodeFromString(GsFineSoilData.serializer().nullable, value)

    @TypeConverter
    fun fromGsCoarseSoilData(value: GsCoarseSoilData?): String = json.encodeToString(GsCoarseSoilData.serializer().nullable, value)
    @TypeConverter
    fun toGsCoarseSoilData(value: String): GsCoarseSoilData? = json.decodeFromString(GsCoarseSoilData.serializer().nullable, value)

    @TypeConverter
    fun fromCalculatedMrPoint(value: CalculatedMrPoint?): String = json.encodeToString(CalculatedMrPoint.serializer().nullable, value)
    @TypeConverter
    fun toCalculatedMrPoint(value: String): CalculatedMrPoint? = json.decodeFromString(CalculatedMrPoint.serializer().nullable, value)

    @TypeConverter
    fun fromHydrometerData(value: HydrometerData?): String = json.encodeToString(HydrometerData.serializer().nullable, value)
    @TypeConverter
    fun toHydrometerData(value: String): HydrometerData? = json.decodeFromString(HydrometerData.serializer().nullable, value)

    @TypeConverter
    fun fromHydrometerResult(value: HydrometerResult?): String = json.encodeToString(HydrometerResult.serializer().nullable, value)
    @TypeConverter
    fun toHydrometerResult(value: String): HydrometerResult? = json.decodeFromString(HydrometerResult.serializer().nullable, value)

    @TypeConverter
    fun fromPermeabilityData(value: PermeabilityData?): String = json.encodeToString(PermeabilityData.serializer().nullable, value)
    @TypeConverter
    fun toPermeabilityData(value: String): PermeabilityData? = json.decodeFromString(PermeabilityData.serializer().nullable, value)

    @TypeConverter
    fun fromPermeabilityResult(value: PermeabilityResult?): String = json.encodeToString(PermeabilityResult.serializer().nullable, value)
    @TypeConverter
    fun toPermeabilityResult(value: String): PermeabilityResult? = json.decodeFromString(PermeabilityResult.serializer().nullable, value)

    @TypeConverter
    fun fromDcpResult(value: DcpResult?): String = json.encodeToString(DcpResult.serializer().nullable, value)
    @TypeConverter
    fun toDcpResult(value: String): DcpResult? = json.decodeFromString(DcpResult.serializer().nullable, value)

    @TypeConverter
    fun fromMaterialStrengthData(value: MaterialStrengthData?): String = json.encodeToString(MaterialStrengthData.serializer().nullable, value)
    @TypeConverter
    fun toMaterialStrengthData(value: String): MaterialStrengthData? = json.decodeFromString(MaterialStrengthData.serializer().nullable, value)

    @TypeConverter
    fun fromMaterialStrengthResult(value: MaterialStrengthResult?): String = json.encodeToString(MaterialStrengthResult.serializer().nullable, value)
    @TypeConverter
    fun toMaterialStrengthResult(value: String): MaterialStrengthResult? = json.decodeFromString(MaterialStrengthResult.serializer().nullable, value)

    @TypeConverter
    fun fromFwdData(value: FwdData?): String = json.encodeToString(FwdData.serializer().nullable, value)
    @TypeConverter
    fun toFwdData(value: String): FwdData? = json.decodeFromString(FwdData.serializer().nullable, value)

    @TypeConverter
    fun fromAggregateSgData(value: AggregateSgData?): String = json.encodeToString(AggregateSgData.serializer().nullable, value)
    @TypeConverter
    fun toAggregateSgData(value: String): AggregateSgData? = json.decodeFromString(AggregateSgData.serializer().nullable, value)

    @TypeConverter
    fun fromAggregateSgResult(value: AggregateSgResult?): String = json.encodeToString(AggregateSgResult.serializer().nullable, value)
    @TypeConverter
    fun toAggregateSgResult(value: String): AggregateSgResult? = json.decodeFromString(AggregateSgResult.serializer().nullable, value)

    @TypeConverter
    fun fromUnitWeightData(value: UnitWeightData?): String = json.encodeToString(UnitWeightData.serializer().nullable, value)
    @TypeConverter
    fun toUnitWeightData(value: String): UnitWeightData? = json.decodeFromString(UnitWeightData.serializer().nullable, value)

    @TypeConverter
    fun fromUnitWeightResult(value: UnitWeightResult?): String = json.encodeToString(UnitWeightResult.serializer().nullable, value)
    @TypeConverter
    fun toUnitWeightResult(value: String): UnitWeightResult? = json.decodeFromString(UnitWeightResult.serializer().nullable, value)

    // --- محولات القوائم (Lists) ---

    @TypeConverter
    fun fromStringList(value: List<String>): String = json.encodeToString(ListSerializer(String.serializer()), value)
    @TypeConverter
    fun toStringList(value: String): List<String> = json.decodeFromString(ListSerializer(String.serializer()), value)

    @TypeConverter
    fun fromDoubleList(value: List<Double>): String = json.encodeToString(ListSerializer(Double.serializer()), value)
    @TypeConverter
    fun toDoubleList(value: String): List<Double> = json.decodeFromString(ListSerializer(Double.serializer()), value)

    @TypeConverter
    fun fromIntList(value: List<Int>): String = json.encodeToString(ListSerializer(Int.serializer()), value)
    @TypeConverter
    fun toIntList(value: String): List<Int> = json.decodeFromString(ListSerializer(Int.serializer()), value)


    @TypeConverter
    fun fromDataPointList(value: List<DataPoint>): String = json.encodeToString(ListSerializer(DataPoint.serializer()), value)
    @TypeConverter
    fun toDataPointList(value: String): List<DataPoint> = json.decodeFromString(ListSerializer(DataPoint.serializer()), value)

    @TypeConverter
    fun fromCBRDataPointList(value: List<CBRDataPoint>): String = json.encodeToString(ListSerializer(CBRDataPoint.serializer()), value)
    @TypeConverter
    fun toCBRDataPointList(value: String): List<CBRDataPoint> = json.decodeFromString(ListSerializer(CBRDataPoint.serializer()), value)

    @TypeConverter
    fun fromSieveList(value: List<Sieve>): String = json.encodeToString(ListSerializer(Sieve.serializer()), value)
    @TypeConverter
    fun toSieveList(value: String): List<Sieve> = json.decodeFromString(ListSerializer(Sieve.serializer()), value)

    @TypeConverter
    fun fromSpecificationLimitList(value: List<SpecificationLimit>): String = json.encodeToString(ListSerializer(SpecificationLimit.serializer()), value)
    @TypeConverter
    fun toSpecificationLimitList(value: String): List<SpecificationLimit> = json.decodeFromString(ListSerializer(SpecificationLimit.serializer()), value)

    @TypeConverter
    fun fromProctorDataPointList(value: List<ProctorDataPoint>): String = json.encodeToString(ListSerializer(ProctorDataPoint.serializer()), value)
    @TypeConverter
    fun toProctorDataPointList(value: String): List<ProctorDataPoint> = json.decodeFromString(ListSerializer(ProctorDataPoint.serializer()), value)

    @TypeConverter
    fun fromFloatPairList(value: List<FloatPair>): String = json.encodeToString(ListSerializer(FloatPair.serializer()), value)
    @TypeConverter
    fun toFloatPairList(value: String): List<FloatPair> = json.decodeFromString(ListSerializer(FloatPair.serializer()), value)

    @TypeConverter
    fun fromSoundnessFractionList(value: List<SoundnessFraction>): String = json.encodeToString(ListSerializer(SoundnessFraction.serializer()), value)
    @TypeConverter
    fun toSoundnessFractionList(value: String): List<SoundnessFraction> = json.decodeFromString(ListSerializer(SoundnessFraction.serializer()), value)

    @TypeConverter
    fun fromSandEquivalentReadingList(value: List<SandEquivalentReading>): String = json.encodeToString(ListSerializer(SandEquivalentReading.serializer()), value)
    @TypeConverter
    fun toSandEquivalentReadingList(value: String): List<SandEquivalentReading> = json.decodeFromString(ListSerializer(SandEquivalentReading.serializer()), value)

    @TypeConverter
    fun fromLLSampleList(value: List<LiquidLimitSample>): String = json.encodeToString(ListSerializer(LiquidLimitSample.serializer()), value)
    @TypeConverter
    fun toLLSampleList(value: String): List<LiquidLimitSample> = json.decodeFromString(ListSerializer(LiquidLimitSample.serializer()), value)

    @TypeConverter
    fun fromPLSampleList(value: List<PlasticLimitSample>): String = json.encodeToString(ListSerializer(PlasticLimitSample.serializer()), value)
    @TypeConverter
    fun toPLSampleList(value: String): List<PlasticLimitSample> = json.decodeFromString(ListSerializer(PlasticLimitSample.serializer()), value)

    @TypeConverter
    fun fromConstructionRecommendationList(value: List<ConstructionRecommendation>): String = json.encodeToString(ListSerializer(ConstructionRecommendation.serializer()), value)
    @TypeConverter
    fun toConstructionRecommendationList(value: String): List<ConstructionRecommendation> = json.decodeFromString(ListSerializer(ConstructionRecommendation.serializer()), value)

    @TypeConverter
    fun fromModulusTestPointList(value: List<ModulusTestPoint>): String = json.encodeToString(ListSerializer(ModulusTestPoint.serializer()), value)
    @TypeConverter
    fun toModulusTestPointList(value: String): List<ModulusTestPoint> = json.decodeFromString(ListSerializer(ModulusTestPoint.serializer()), value)

    @TypeConverter
    fun fromCalculatedMrPointList(value: List<CalculatedMrPoint>): String = json.encodeToString(ListSerializer(CalculatedMrPoint.serializer()), value)
    @TypeConverter
    fun toCalculatedMrPointList(value: String): List<CalculatedMrPoint> = json.decodeFromString(ListSerializer(CalculatedMrPoint.serializer()), value)

    @TypeConverter
    fun fromDirectShearSpecimenPointList(value: List<DirectShearSpecimenPoint>): String = json.encodeToString(ListSerializer(DirectShearSpecimenPoint.serializer()), value)
    @TypeConverter
    fun toDirectShearSpecimenPointList(value: String): List<DirectShearSpecimenPoint> = json.decodeFromString(ListSerializer(DirectShearSpecimenPoint.serializer()), value)

    @TypeConverter
    fun fromTriaxialSpecimenPointList(value: List<TriaxialSpecimenPoint>): String = json.encodeToString(ListSerializer(TriaxialSpecimenPoint.serializer()), value)
    @TypeConverter
    fun toTriaxialSpecimenPointList(value: String): List<TriaxialSpecimenPoint> = json.decodeFromString(ListSerializer(TriaxialSpecimenPoint.serializer()), value)

    @TypeConverter
    fun fromConsolidationReadingList(value: List<ConsolidationReading>): String = json.encodeToString(ListSerializer(ConsolidationReading.serializer()), value)
    @TypeConverter
    fun toConsolidationReadingList(value: String): List<ConsolidationReading> = json.decodeFromString(ListSerializer(ConsolidationReading.serializer()), value)

    @TypeConverter
    fun fromHydrometerReadingPointList(value: List<HydrometerReadingPoint>): String = json.encodeToString(ListSerializer(HydrometerReadingPoint.serializer()), value)
    @TypeConverter
    fun toHydrometerReadingPointList(value: String): List<HydrometerReadingPoint> = json.decodeFromString(ListSerializer(HydrometerReadingPoint.serializer()), value)

    @TypeConverter
    fun fromHydrometerResultPointList(value: List<HydrometerResultPoint>): String = json.encodeToString(ListSerializer(HydrometerResultPoint.serializer()), value)
    @TypeConverter
    fun toHydrometerResultPointList(value: String): List<HydrometerResultPoint> = json.decodeFromString(ListSerializer(HydrometerResultPoint.serializer()), value)

    @TypeConverter
    fun fromDcpReadingPointList(value: List<DcpReadingPoint>): String = json.encodeToString(ListSerializer(DcpReadingPoint.serializer()), value)
    @TypeConverter
    fun toDcpReadingPointList(value: String): List<DcpReadingPoint> = json.decodeFromString(ListSerializer(DcpReadingPoint.serializer()), value)

    @TypeConverter
    fun fromDcpLayerResultList(value: List<DcpLayerResult>): String = json.encodeToString(ListSerializer(DcpLayerResult.serializer()), value)
    @TypeConverter
    fun toDcpLayerResultList(value: String): List<DcpLayerResult> = json.decodeFromString(ListSerializer(DcpLayerResult.serializer()), value)

    @TypeConverter
    fun fromFwdSensorReadingList(value: List<FwdSensorReading>): String = json.encodeToString(ListSerializer(FwdSensorReading.serializer()), value)
    @TypeConverter
    fun toFwdSensorReadingList(value: String): List<FwdSensorReading> = json.decodeFromString(ListSerializer(FwdSensorReading.serializer()), value)

    // --- محولات التعدادات (Enums) ---

    @TypeConverter
    fun fromTestPurpose(value: TestPurpose): String = value.name
    @TypeConverter
    fun toTestPurpose(value: String): TestPurpose = TestPurpose.valueOf(value)

    @TypeConverter
    fun fromSampleType(value: SampleType): String = value.name
    @TypeConverter
    fun toSampleType(value: String): SampleType = SampleType.valueOf(value)

    @TypeConverter
    fun fromProctorTestType(value: ProctorTestType): String = value.name
    @TypeConverter
    fun toProctorTestType(value: String): ProctorTestType = ProctorTestType.valueOf(value)

    @TypeConverter
    fun fromGsTestType(value: GsTestType): String = value.name
    @TypeConverter
    fun toGsTestType(value: String): GsTestType = GsTestType.valueOf(value)

    @TypeConverter
    fun fromParticleShapeType(value: ParticleShapeType): String = value.name
    @TypeConverter
    fun toParticleShapeType(value: String): ParticleShapeType = ParticleShapeType.valueOf(value)

    @TypeConverter
    fun fromSoundnessSolutionType(value: SoundnessSolutionType): String = value.name
    @TypeConverter
    fun toSoundnessSolutionType(value: String): SoundnessSolutionType = SoundnessSolutionType.valueOf(value)

    @TypeConverter
    fun fromSwellPotential(value: SwellPotential): String = value.name
    @TypeConverter
    fun toSwellPotential(value: String): SwellPotential = SwellPotential.valueOf(value)

    @TypeConverter
    fun fromCompressibility(value: Compressibility): String = value.name
    @TypeConverter
    fun toCompressibility(value: String): Compressibility = Compressibility.valueOf(value)

    @TypeConverter
    fun fromPermeability(value: Permeability): String = value.name
    @TypeConverter
    fun toPermeability(value: String): Permeability = Permeability.valueOf(value)

    @TypeConverter
    fun fromFrostSusceptibility(value: FrostSusceptibility): String = value.name
    @TypeConverter
    fun toFrostSusceptibility(value: String): FrostSusceptibility = FrostSusceptibility.valueOf(value)

    @TypeConverter
    fun fromShearStrength(value: ShearStrength): String = value.name
    @TypeConverter
    fun toShearStrength(value: String): ShearStrength = ShearStrength.valueOf(value)

    @TypeConverter
    fun fromPriority(value: Priority): String = value.name
    @TypeConverter
    fun toPriority(value: String): Priority = Priority.valueOf(value)

    @TypeConverter
    fun fromDataQuality(value: DataQuality): String = value.name
    @TypeConverter
    fun toDataQuality(value: String): DataQuality = DataQuality.valueOf(value)

    @TypeConverter
    fun fromReliabilityLevel(value: ReliabilityLevel): String = value.name
    @TypeConverter
    fun toReliabilityLevel(value: String): ReliabilityLevel = ReliabilityLevel.valueOf(value)

    @TypeConverter
    fun fromComplianceLevel(value: ComplianceLevel): String = value.name
    @TypeConverter
    fun toComplianceLevel(value: String): ComplianceLevel = ComplianceLevel.valueOf(value)

    @TypeConverter
    fun fromModulusTestType(value: ModulusTestType): String = value.name
    @TypeConverter
    fun toModulusTestType(value: String): ModulusTestType = ModulusTestType.valueOf(value)

    @TypeConverter
    fun fromPermeabilityTestType(value: PermeabilityTestType): String = value.name
    @TypeConverter
    fun toPermeabilityTestType(value: String): PermeabilityTestType = PermeabilityTestType.valueOf(value)

    @TypeConverter
    fun fromStrengthTestType(value: StrengthTestType): String = value.name
    @TypeConverter
    fun toStrengthTestType(value: String): StrengthTestType = StrengthTestType.valueOf(value)

    @TypeConverter
    fun fromAggregateSgTestType(value: AggregateSgTestType): String = value.name
    @TypeConverter
    fun toAggregateSgTestType(value: String): AggregateSgTestType = AggregateSgTestType.valueOf(value)
}