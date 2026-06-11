@file:OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
@file:Suppress("unused")

package com.soilmaster.lab.data

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.room.TypeConverter
import com.soilmaster.lab.triaxial.TriaxialTestData
import com.soilmaster.lab.triaxial.TriaxialTestResult
import com.soilmaster.lab.unconfined.UnconfinedTestData
import com.soilmaster.lab.unconfined.UnconfinedTestResult
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.encoding.encodeStructure
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.serializer
import kotlinx.serialization.builtins.serializer
import com.google.android.gms.maps.model.LatLng
import com.soilmaster.lab.asphalt.batching.AsphaltBatchSieveFraction

// 1. Classification & Sieve
import com.soilmaster.lab.sieveanalysis.Sieve
import com.soilmaster.lab.sieveanalysis.SieveCalculationResult
import com.soilmaster.lab.sieveanalysis.ClassificationParameters
import com.soilmaster.lab.liquidlimittest.CalculationResult
import com.soilmaster.lab.liquidlimittest.LiquidLimitSample
import com.soilmaster.lab.liquidlimittest.PlasticLimitSample
import com.soilmaster.lab.liquidlimittest.AtterbergDataPoint
import com.soilmaster.lab.hydrometer.HydrometerData
import com.soilmaster.lab.hydrometer.HydrometerType
import com.soilmaster.lab.specificgravity.GsResult
import com.soilmaster.lab.specificgravity.GsFineSoilData
import com.soilmaster.lab.specificgravity.GsCoarseSoilData
import com.soilmaster.lab.specificgravity.GsTestType

// 2. Compaction & Density
import com.soilmaster.lab.proctor.ProctorDataPoint
import com.soilmaster.lab.proctor.ProctorTestType
import com.soilmaster.lab.fielddensity.SandConeResult
import com.soilmaster.lab.cbr.CBRCalculationResult
import com.soilmaster.lab.cbr.CBRDataPoint
import com.soilmaster.lab.cbr.TestPurpose
import com.soilmaster.lab.dcp.DcpResult
import com.soilmaster.lab.dcp.DcpReadingPoint
import com.soilmaster.lab.relativesandtest.RelativeDensityData
import com.soilmaster.lab.relativesandtest.RelativeDensityResult

// 3. Geotechnical & Strength
import com.soilmaster.lab.directshear.DirectShearResult
import com.soilmaster.lab.directshear.DirectShearData
import com.soilmaster.lab.directshear.DirectShearSpecimenPoint
import com.soilmaster.lab.consolidation.ConsolidationData
import com.soilmaster.lab.consolidation.ConsolidationResult
import com.soilmaster.lab.consolidation.ConsolidationReadingEntity
import com.soilmaster.lab.permeability.PermeabilityData
import com.soilmaster.lab.permeability.PermeabilityResult
import com.soilmaster.lab.permeability.PermeabilityTestType
import com.soilmaster.lab.strength.MaterialStrengthData
import com.soilmaster.lab.strength.MaterialStrengthResult
import com.soilmaster.lab.strength.StrengthTestType
import com.soilmaster.lab.fwd.FwdData
import com.soilmaster.lab.fwd.FwdResult
import com.soilmaster.lab.fwd.FwdSensorReading

import com.soilmaster.lab.aggregate.AggregateSgData
import com.soilmaster.lab.aggregate.AggregateSgResult
import com.soilmaster.lab.aggregate.AggregateSgTestType
import com.soilmaster.lab.aggregate.AggregateSgTrial
import com.soilmaster.lab.aggregate.UnitWeightResult
import com.soilmaster.lab.aggregate.UnitWeightMethod
import com.soilmaster.lab.aggregate.UnitWeightCalibrationTrial
import com.soilmaster.lab.aggregate.UnitWeightMassTrial
import com.soilmaster.lab.aggquality.LAAbrasionResult
import com.soilmaster.lab.aggquality.ParticleShapeResult
import com.soilmaster.lab.aggquality.ParticleShapeType
import com.soilmaster.lab.aggquality.ClayLumpsResult
import com.soilmaster.lab.aggquality.ClayLumpsFraction
import com.soilmaster.lab.aggquality.ClayLumpsFractionCalc
import com.soilmaster.lab.aggquality.SandEquivalentResult
import com.soilmaster.lab.aggquality.SandEquivalentData
import com.soilmaster.lab.aggquality.SandEquivalentReading
import com.soilmaster.lab.aggquality.SoundnessTestResult
import com.soilmaster.lab.aggquality.SoundnessData
import com.soilmaster.lab.aggquality.SoundnessFraction
import com.soilmaster.lab.aggquality.SoundnessSolutionType
import com.soilmaster.lab.aggquality.SoundnessAggregateType
import com.soilmaster.lab.aggquality.SoundnessFractionCalc
import com.soilmaster.lab.aggquality.SoundnessTestReport
import com.soilmaster.lab.resilientmodulus.CalculatedMrPoint
import com.soilmaster.lab.dcp.DcpLayerResult
import com.soilmaster.lab.triaxial.TriaxialSpecimenPoint

// 5. Asphalt Suite
import com.soilmaster.lab.asphalt.common.GyratoryPoint
import com.soilmaster.lab.asphalt.common.MarshallResult
import com.soilmaster.lab.asphalt.common.JmfGradationPoint

// NEW added results
import com.soilmaster.lab.data.AdvancedClassificationResult
import com.soilmaster.lab.data.MoistureRange
import com.soilmaster.lab.data.FloatPair
import com.soilmaster.lab.data.SwellPotential

class RoomConverters {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = false
    }

    @RequiresApi(Build.VERSION_CODES.O)
    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilli()

    @RequiresApi(Build.VERSION_CODES.O)
    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let { Instant.ofEpochMilli(it) }

    @TypeConverter
    fun fromUUID(uuid: UUID?): String? = uuid?.toString()

    @TypeConverter
    fun toUUID(value: String?): UUID? = value?.let { UUID.fromString(it) }

    @TypeConverter
    fun fromLatLngList(value: List<LatLng>?): String = json.encodeToString(ListSerializer(LatLngSerializer), value ?: emptyList())

    @TypeConverter
    fun toLatLngList(value: String?): List<LatLng> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(LatLngSerializer), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromTestInfo(value: TestInfo?): String = json.encodeToString(serializer<TestInfo?>(), value)

    @TypeConverter
    fun toTestInfo(value: String?): TestInfo? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<TestInfo?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromConsolidationData(value: ConsolidationData?): String = json.encodeToString(serializer<ConsolidationData?>(), value)

    @TypeConverter
    fun toConsolidationData(value: String?): ConsolidationData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<ConsolidationData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromConsolidationResult(value: ConsolidationResult?): String = json.encodeToString(serializer<ConsolidationResult?>(), value)

    @TypeConverter
    fun toConsolidationResult(value: String?): ConsolidationResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<ConsolidationResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromConsolidationReadingList(value: List<ConsolidationReadingEntity>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<ConsolidationReadingEntity>()), value)

    @TypeConverter
    fun toConsolidationReadingList(value: String?): List<ConsolidationReadingEntity> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<ConsolidationReadingEntity>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromStringList(value: List<String>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(String.serializer()), value)

    @TypeConverter
    fun toStringList(value: String?): List<String> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(String.serializer()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromDoubleList(value: List<Double>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(Double.serializer()), value)

    @TypeConverter
    fun toDoubleList(value: String?): List<Double> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(Double.serializer()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromIntList(value: List<Int>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(Int.serializer()), value)

    @TypeConverter
    fun toIntList(value: String?): List<Int> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(Int.serializer()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromClassificationParameters(value: ClassificationParameters?): String = json.encodeToString(serializer<ClassificationParameters?>(), value)

    @TypeConverter
    fun toClassificationParameters(value: String?): ClassificationParameters = if (value.isNullOrBlank()) ClassificationParameters() else try { json.decodeFromString(serializer<ClassificationParameters>(), value) } catch (_: Exception) { ClassificationParameters() }

    @TypeConverter
    fun fromSieveCalculationResult(value: SieveCalculationResult?): String = json.encodeToString(serializer<SieveCalculationResult?>(), value)

    @TypeConverter
    fun toSieveCalculationResult(value: String?): SieveCalculationResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<SieveCalculationResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromSieveList(value: List<Sieve>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<Sieve>()), value)

    @TypeConverter
    fun toSieveList(value: String?): List<Sieve> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<Sieve>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromSampleType(value: SampleType): String = value.name
    @TypeConverter
    fun toSampleType(value: String): SampleType = try { SampleType.valueOf(value) } catch(_:Exception) { SampleType.entries.first() }

    @TypeConverter
    fun fromCalculationResult(value: CalculationResult?): String = json.encodeToString(serializer<CalculationResult?>(), value)
    @TypeConverter
    fun toCalculationResult(value: String?): CalculationResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<CalculationResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromLLSampleList(value: List<LiquidLimitSample>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<LiquidLimitSample>()), value)
    @TypeConverter
    fun toLLSampleList(value: String?): List<LiquidLimitSample> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<LiquidLimitSample>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromPLSampleList(value: List<PlasticLimitSample>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<PlasticLimitSample>()), value)
    @TypeConverter
    fun toPLSampleList(value: String?): List<PlasticLimitSample> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<PlasticLimitSample>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromCBRCalculationResult(value: CBRCalculationResult?): String = json.encodeToString(serializer<CBRCalculationResult?>(), value)
    @TypeConverter
    fun toCBRCalculationResult(value: String?): CBRCalculationResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<CBRCalculationResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromCBRDataPointList(value: List<CBRDataPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<CBRDataPoint>()), value)
    @TypeConverter
    fun toCBRDataPointList(value: String?): List<CBRDataPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<CBRDataPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromTestPurpose(value: TestPurpose): String = value.name
    @TypeConverter
    fun toTestPurpose(value: String): TestPurpose = try { TestPurpose.valueOf(value) } catch(_:Exception) { TestPurpose.entries.first() }

    @TypeConverter
    fun fromProctorDataPointList(value: List<ProctorDataPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<ProctorDataPoint>()), value)
    @TypeConverter
    fun toProctorDataPointList(value: String?): List<ProctorDataPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<ProctorDataPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromProctorTestType(value: ProctorTestType): String = value.name
    @TypeConverter
    fun toProctorTestType(value: String): ProctorTestType = try { ProctorTestType.valueOf(value) } catch(_:Exception) { ProctorTestType.entries.first() }

    @TypeConverter
    fun fromGsResult(value: GsResult?): String = json.encodeToString(serializer<GsResult?>(), value)
    @TypeConverter
    fun toGsResult(value: String?): GsResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<GsResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromGsFineSoilData(value: GsFineSoilData?): String = json.encodeToString(serializer<GsFineSoilData?>(), value)
    @TypeConverter
    fun toGsFineSoilData(value: String?): GsFineSoilData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<GsFineSoilData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromGsCoarseSoilData(value: GsCoarseSoilData?): String = json.encodeToString(serializer<GsCoarseSoilData?>(), value)
    @TypeConverter
    fun toGsCoarseSoilData(value: String?): GsCoarseSoilData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<GsCoarseSoilData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromGsTestType(value: GsTestType): String = value.name
    @TypeConverter
    fun toGsTestType(value: String): GsTestType = try { GsTestType.valueOf(value) } catch(_:Exception) { GsTestType.entries.first() }

    @TypeConverter
    fun fromSandConeResult(value: SandConeResult?): String = json.encodeToString(serializer<SandConeResult?>(), value)
    @TypeConverter
    fun toSandConeResult(value: String?): SandConeResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<SandConeResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromRelativeDensityData(value: RelativeDensityData?): String = json.encodeToString(serializer<RelativeDensityData?>(), value)
    @TypeConverter
    fun toRelativeDensityData(value: String?): RelativeDensityData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<RelativeDensityData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromRelativeDensityResult(value: RelativeDensityResult?): String = json.encodeToString(serializer<RelativeDensityResult?>(), value)
    @TypeConverter
    fun toRelativeDensityResult(value: String?): RelativeDensityResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<RelativeDensityResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromLAAbrasionResult(value: LAAbrasionResult?): String = json.encodeToString(serializer<LAAbrasionResult?>(), value)
    @TypeConverter
    fun toLAAbrasionResult(value: String?): LAAbrasionResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<LAAbrasionResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromParticleShapeResult(value: ParticleShapeResult?): String = json.encodeToString(serializer<ParticleShapeResult?>(), value)
    @TypeConverter
    fun toParticleShapeResult(value: String?): ParticleShapeResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<ParticleShapeResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromParticleShapeType(value: ParticleShapeType): String = value.name
    @TypeConverter
    fun toParticleShapeType(value: String): ParticleShapeType = try { ParticleShapeType.valueOf(value) } catch (_:Exception) { ParticleShapeType.entries.firstOrNull() ?: ParticleShapeType.FLAKY }

    @TypeConverter
    fun fromClayLumpsResult(value: ClayLumpsResult?): String = json.encodeToString(serializer<ClayLumpsResult?>(), value)
    @TypeConverter
    fun toClayLumpsResult(value: String?): ClayLumpsResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<ClayLumpsResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromClayLumpsFractionList(value: List<ClayLumpsFraction>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<ClayLumpsFraction>()), value)
    @TypeConverter
    fun toClayLumpsFractionList(value: String?): List<ClayLumpsFraction> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<ClayLumpsFraction>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromClayLumpsFractionCalcList(value: List<ClayLumpsFractionCalc>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<ClayLumpsFractionCalc>()), value)
    @TypeConverter
    fun toClayLumpsFractionCalcList(value: String?): List<ClayLumpsFractionCalc> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<ClayLumpsFractionCalc>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromSandEquivalentResult(value: SandEquivalentResult?): String = json.encodeToString(serializer<SandEquivalentResult?>(), value)
    @TypeConverter
    fun toSandEquivalentResult(value: String?): SandEquivalentResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<SandEquivalentResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromSandEquivalentData(value: SandEquivalentData?): String = json.encodeToString(serializer<SandEquivalentData?>(), value)
    @TypeConverter
    fun toSandEquivalentData(value: String?): SandEquivalentData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<SandEquivalentData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromSandEquivalentReadingList(value: List<SandEquivalentReading>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<SandEquivalentReading>()), value)
    @TypeConverter
    fun toSandEquivalentReadingList(value: String?): List<SandEquivalentReading> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<SandEquivalentReading>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromSoundnessTestResult(value: SoundnessTestResult?): String = json.encodeToString(serializer<SoundnessTestResult?>(), value)
    @TypeConverter
    fun toSoundnessTestResult(value: String?): SoundnessTestResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<SoundnessTestResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromSoundnessData(value: SoundnessData?): String = json.encodeToString(serializer<SoundnessData?>(), value)
    @TypeConverter
    fun toSoundnessData(value: String?): SoundnessData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<SoundnessData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromSoundnessFractionList(value: List<SoundnessFraction>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<SoundnessFraction>()), value)
    @TypeConverter
    fun toSoundnessFractionList(value: String?): List<SoundnessFraction> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<SoundnessFraction>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromSoundnessFractionCalcList(value: List<SoundnessFractionCalc>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<SoundnessFractionCalc>()), value)
    @TypeConverter
    fun toSoundnessFractionCalcList(value: String?): List<SoundnessFractionCalc> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<SoundnessFractionCalc>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromSoundnessSolutionType(value: SoundnessSolutionType): String = value.name
    @TypeConverter
    fun toSoundnessSolutionType(value: String): SoundnessSolutionType = try { SoundnessSolutionType.valueOf(value) } catch(_:Exception) { SoundnessSolutionType.entries.first() }

    @TypeConverter
    fun fromSoundnessAggregateType(value: SoundnessAggregateType): String = value.name
    @TypeConverter
    fun toSoundnessAggregateType(value: String): SoundnessAggregateType = try { SoundnessAggregateType.valueOf(value) } catch(_:Exception) { SoundnessAggregateType.entries.first() }

    @TypeConverter
    fun fromSoundnessTestReport(value: SoundnessTestReport?): String = json.encodeToString(serializer<SoundnessTestReport?>(), value)
    @TypeConverter
    fun toSoundnessTestReport(value: String?): SoundnessTestReport? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<SoundnessTestReport?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromDirectShearResult(value: DirectShearResult?): String = json.encodeToString(serializer<DirectShearResult?>(), value)
    @TypeConverter
    fun toDirectShearResult(value: String?): DirectShearResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<DirectShearResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromDirectShearData(value: DirectShearData?): String = json.encodeToString(serializer<DirectShearData?>(), value)
    @TypeConverter
    fun toDirectShearData(value: String?): DirectShearData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<DirectShearData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromDirectShearSpecimenPointList(value: List<DirectShearSpecimenPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<DirectShearSpecimenPoint>()), value)
    @TypeConverter
    fun toDirectShearSpecimenPointList(value: String?): List<DirectShearSpecimenPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<DirectShearSpecimenPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromUnconfinedTestData(value: UnconfinedTestData?): String = json.encodeToString(serializer<UnconfinedTestData?>(), value)
    @TypeConverter
    fun toUnconfinedTestData(value: String?): UnconfinedTestData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<UnconfinedTestData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromUnconfinedTestResult(value: UnconfinedTestResult?): String = json.encodeToString(serializer<UnconfinedTestResult?>(), value)
    @TypeConverter
    fun toUnconfinedTestResult(value: String?): UnconfinedTestResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<UnconfinedTestResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromTriaxialTestData(value: TriaxialTestData?): String = json.encodeToString(serializer<TriaxialTestData?>(), value)
    @TypeConverter
    fun toTriaxialTestData(value: String?): TriaxialTestData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<TriaxialTestData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromTriaxialTestResult(value: TriaxialTestResult?): String = json.encodeToString(serializer<TriaxialTestResult?>(), value)
    @TypeConverter
    fun toTriaxialTestResult(value: String?): TriaxialTestResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<TriaxialTestResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromTriaxialSpecimenPointList(value: List<TriaxialSpecimenPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<TriaxialSpecimenPoint>()), value)
    @TypeConverter
    fun toTriaxialSpecimenPointList(value: String?): List<TriaxialSpecimenPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<TriaxialSpecimenPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromHydrometerData(value: HydrometerData?): String = json.encodeToString(serializer<HydrometerData?>(), value)
    @TypeConverter
    fun toHydrometerData(value: String?): HydrometerData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<HydrometerData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromHydrometerResult(value: HydrometerResult?): String = json.encodeToString(serializer<HydrometerResult?>(), value)
    @TypeConverter
    fun toHydrometerResult(value: String?): HydrometerResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<HydrometerResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromHydrometerReadingPointList(value: List<HydrometerReadingPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<HydrometerReadingPoint>()), value)
    @TypeConverter
    fun toHydrometerReadingPointList(value: String?): List<HydrometerReadingPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<HydrometerReadingPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromHydrometerResultPointList(value: List<HydrometerResultPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<HydrometerResultPoint>()), value)
    @TypeConverter
    fun toHydrometerResultPointList(value: String?): List<HydrometerResultPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<HydrometerResultPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromHydrometerType(value: HydrometerType): String = value.name
    @TypeConverter
    fun toHydrometerType(value: String): HydrometerType = try { HydrometerType.valueOf(value) } catch(_:Exception) { HydrometerType.entries.first() }

    @TypeConverter
    fun fromPermeabilityData(value: PermeabilityData?): String = json.encodeToString(serializer<PermeabilityData?>(), value)
    @TypeConverter
    fun toPermeabilityData(value: String?): PermeabilityData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<PermeabilityData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromPermeabilityResult(value: PermeabilityResult?): String = json.encodeToString(serializer<PermeabilityResult?>(), value)
    @TypeConverter
    fun toPermeabilityResult(value: String?): PermeabilityResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<PermeabilityResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromPermeabilityTestType(value: PermeabilityTestType): String = value.name
    @TypeConverter
    fun toPermeabilityTestType(value: String): PermeabilityTestType = try { PermeabilityTestType.valueOf(value) } catch(_:Exception) { PermeabilityTestType.entries.first() }

    @TypeConverter
    fun fromDcpResult(value: DcpResult?): String = json.encodeToString(serializer<DcpResult?>(), value)
    @TypeConverter
    fun toDcpResult(value: String?): DcpResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<DcpResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromDcpReadingPointList(value: List<DcpReadingPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<DcpReadingPoint>()), value)
    @TypeConverter
    fun toDcpReadingPointList(value: String?): List<DcpReadingPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<DcpReadingPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromMaterialStrengthData(value: MaterialStrengthData?): String = json.encodeToString(serializer<MaterialStrengthData?>(), value)
    @TypeConverter
    fun toMaterialStrengthData(value: String?): MaterialStrengthData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<MaterialStrengthData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromMaterialStrengthResult(value: MaterialStrengthResult?): String = json.encodeToString(serializer<MaterialStrengthResult?>(), value)
    @TypeConverter
    fun toMaterialStrengthResult(value: String?): MaterialStrengthResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<MaterialStrengthResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromStrengthTestType(value: StrengthTestType): String = value.name
    @TypeConverter
    fun toStrengthTestType(value: String): StrengthTestType = try { StrengthTestType.valueOf(value) } catch(_:Exception) { StrengthTestType.entries.first() }

    @TypeConverter
    fun fromFwdData(value: FwdData?): String = json.encodeToString(serializer<FwdData?>(), value)
    @TypeConverter
    fun toFwdData(value: String?): FwdData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<FwdData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromFwdSensorReadingList(value: List<FwdSensorReading>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<FwdSensorReading>()), value)
    @TypeConverter
    fun toFwdSensorReadingList(value: String?): List<FwdSensorReading> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<FwdSensorReading>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromFwdResult(value: FwdResult?): String = json.encodeToString(serializer<FwdResult?>(), value)
    @TypeConverter
    fun toFwdResult(value: String?): FwdResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<FwdResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromAggregateSgData(value: AggregateSgData?): String = json.encodeToString(serializer<AggregateSgData?>(), value)
    @TypeConverter
    fun toAggregateSgData(value: String?): AggregateSgData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<AggregateSgData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromAggregateSgTrialList(value: List<AggregateSgTrial>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<AggregateSgTrial>()), value)
    @TypeConverter
    fun toAggregateSgTrialList(value: String?): List<AggregateSgTrial> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<AggregateSgTrial>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromAggregateSgResult(value: AggregateSgResult?): String = json.encodeToString(serializer<AggregateSgResult?>(), value)
    @TypeConverter
    fun toAggregateSgResult(value: String?): AggregateSgResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<AggregateSgResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromAggregateSgTestType(value: AggregateSgTestType): String = value.name
    @TypeConverter
    fun toAggregateSgTestType(value: String): AggregateSgTestType = try { AggregateSgTestType.valueOf(value) } catch(_:Exception) { AggregateSgTestType.entries.first() }

    @TypeConverter
    fun fromUnitWeightCalibrationTrialList(value: List<UnitWeightCalibrationTrial>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<UnitWeightCalibrationTrial>()), value)
    @TypeConverter
    fun toUnitWeightCalibrationTrialList(value: String?): List<UnitWeightCalibrationTrial> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<UnitWeightCalibrationTrial>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromUnitWeightMassTrialList(value: List<UnitWeightMassTrial>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<UnitWeightMassTrial>()), value)
    @TypeConverter
    fun toUnitWeightMassTrialList(value: String?): List<UnitWeightMassTrial> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<UnitWeightMassTrial>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromUnitWeightResult(value: UnitWeightResult?): String = json.encodeToString(serializer<UnitWeightResult?>(), value)
    @TypeConverter
    fun toUnitWeightResult(value: String?): UnitWeightResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<UnitWeightResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromUnitWeightMethod(value: UnitWeightMethod): String = value.name
    @TypeConverter
    fun toUnitWeightMethod(value: String): UnitWeightMethod = try { UnitWeightMethod.valueOf(value) } catch(_:Exception) { UnitWeightMethod.entries.first() }

    @TypeConverter
    fun fromMoistureRange(value: MoistureRange?): String = json.encodeToString(serializer<MoistureRange?>(), value)
    @TypeConverter
    fun toMoistureRange(value: String?): MoistureRange? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<MoistureRange?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromFloatPairList(value: List<FloatPair>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<FloatPair>()), value)
    @TypeConverter
    fun toFloatPairList(value: String?): List<FloatPair> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<FloatPair>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromSwellPotential(value: SwellPotential?): String? = value?.name
    @TypeConverter
    fun toSwellPotential(value: String?): SwellPotential? = value?.let { try { SwellPotential.valueOf(it) } catch (_: Exception) { null } }

    @TypeConverter
    fun fromSpecificationLimitList(value: List<SpecificationLimit>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<SpecificationLimit>()), value)
    @TypeConverter
    fun toSpecificationLimitList(value: String?): List<SpecificationLimit> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<SpecificationLimit>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromCalculatedMrPointList(value: List<CalculatedMrPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<CalculatedMrPoint>()), value)
    @TypeConverter
    fun toCalculatedMrPointList(value: String?): List<CalculatedMrPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<CalculatedMrPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromDcpLayerResultList(value: List<DcpLayerResult>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<DcpLayerResult>()), value)
    @TypeConverter
    fun toDcpLayerResultList(value: String?): List<DcpLayerResult> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<DcpLayerResult>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromAdvancedClassificationResult(value: AdvancedClassificationResult?): String = json.encodeToString(serializer<AdvancedClassificationResult?>(), value)
    @TypeConverter
    fun toAdvancedClassificationResult(value: String?): AdvancedClassificationResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<AdvancedClassificationResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromAtterbergDataPointList(value: List<AtterbergDataPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<AtterbergDataPoint>()), value)
    @TypeConverter
    fun toAtterbergDataPointList(value: String?): List<AtterbergDataPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<AtterbergDataPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromGyratoryPointList(value: List<GyratoryPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<GyratoryPoint>()), value)
    @TypeConverter
    fun toGyratoryPointList(value: String?): List<GyratoryPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<GyratoryPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromMarshallResult(value: MarshallResult?): String = json.encodeToString(serializer<MarshallResult?>(), value)
    @TypeConverter
    fun toMarshallResult(value: String?): MarshallResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<MarshallResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromJmfGradationPointList(value: List<JmfGradationPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<JmfGradationPoint>()), value)
    @TypeConverter
    fun toJmfGradationPointList(value: String?): List<JmfGradationPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<JmfGradationPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromAsphaltBatchSieveFractionList(value: List<AsphaltBatchSieveFraction>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<AsphaltBatchSieveFraction>()), value)
    @TypeConverter
    fun toAsphaltBatchSieveFractionList(value: String?): List<AsphaltBatchSieveFraction> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<AsphaltBatchSieveFraction>()), value) } catch (_: Exception) { emptyList() }

    // --- KML & Maps Serializers ---
    object LatLngSerializer : KSerializer<LatLng> {
        override val descriptor: SerialDescriptor = buildClassSerialDescriptor("LatLng") {
            element("lat", Double.serializer().descriptor)
            element("lng", Double.serializer().descriptor)
        }
        override fun serialize(encoder: Encoder, value: LatLng) = encoder.encodeStructure(descriptor) {
            encodeDoubleElement(descriptor, 0, value.latitude)
            encodeDoubleElement(descriptor, 1, value.longitude)
        }
        override fun deserialize(decoder: Decoder): LatLng = decoder.decodeStructure(descriptor) {
            var lat = 0.0; var lng = 0.0
            while (true) {
                when (val index = decodeElementIndex(descriptor)) {
                    0 -> lat = decodeDoubleElement(descriptor, 0)
                    1 -> lng = decodeDoubleElement(descriptor, 1)
                    -1 -> break
                    else -> error("Unexpected index: $index")
                }
            }
            LatLng(lat, lng)
        }
    }
}
