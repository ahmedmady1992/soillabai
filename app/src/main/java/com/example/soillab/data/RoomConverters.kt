@file:OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
@file:Suppress("unused")

package com.example.soillab.data

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.room.TypeConverter
import com.example.soillab.triaxial.TriaxialTestData
import com.example.soillab.triaxial.TriaxialTestResult
import com.example.soillab.unconfined.UnconfinedTestData
import com.example.soillab.unconfined.UnconfinedTestResult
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
import kotlinx.serialization.modules.SerializersModule
import kotlin.reflect.KClass
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.serializer
import kotlinx.serialization.builtins.serializer

// ============================================
// 📥 Imports (استيراد النماذج)
// ============================================

// 1. Classification & Sieve
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveCalculationResult
import com.example.soillab.sieveanalysis.ClassificationParameters
import com.example.soillab.sieveanalysis.SampleType
import com.example.soillab.liquidlimittest.CalculationResult
import com.example.soillab.liquidlimittest.LiquidLimitSample
import com.example.soillab.liquidlimittest.PlasticLimitSample
import com.example.soillab.liquidlimittest.AtterbergDataPoint
import com.example.soillab.hydrometer.HydrometerData
import com.example.soillab.hydrometer.HydrometerType
import com.example.soillab.specificgravity.GsResult
import com.example.soillab.specificgravity.GsFineSoilData
import com.example.soillab.specificgravity.GsCoarseSoilData
import com.example.soillab.specificgravity.GsTestType

// 2. Compaction & Density
import com.example.soillab.proctor.ProctorDataPoint
import com.example.soillab.proctor.ProctorTestType
import com.example.soillab.fielddensity.SandConeResult
import com.example.soillab.cbr.CBRCalculationResult
import com.example.soillab.cbr.CBRDataPoint
import com.example.soillab.cbr.TestPurpose
import com.example.soillab.dcp.DcpResult
import com.example.soillab.dcp.DcpReadingPoint
import com.example.soillab.relativesandtest.RelativeDensityData
import com.example.soillab.relativesandtest.RelativeDensityResult

// 3. Geotechnical & Strength
import com.example.soillab.directshear.DirectShearResult
import com.example.soillab.directshear.DirectShearData
import com.example.soillab.directshear.DirectShearSpecimenPoint
import com.example.soillab.consolidation.ConsolidationData
import com.example.soillab.consolidation.ConsolidationResult
import com.example.soillab.consolidation.ConsolidationReadingEntity
import com.example.soillab.permeability.PermeabilityData
import com.example.soillab.permeability.PermeabilityResult
import com.example.soillab.permeability.PermeabilityTestType
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.MaterialStrengthResult
import com.example.soillab.strength.StrengthTestType
import com.example.soillab.fwd.FwdData
import com.example.soillab.fwd.FwdResult
import com.example.soillab.fwd.FwdSensorReading

// 4. Aggregate & Quality
import com.example.soillab.aggregate.AggregateSgData
import com.example.soillab.aggregate.AggregateSgResult
import com.example.soillab.aggregate.AggregateSgTestType
import com.example.soillab.aggregate.UnitWeightData
import com.example.soillab.aggregate.UnitWeightResult
import com.example.soillab.aggquality.LAAbrasionResult
import com.example.soillab.aggquality.ParticleShapeResult
import com.example.soillab.aggquality.ParticleShapeType
import com.example.soillab.aggquality.ClayLumpsResult
import com.example.soillab.aggquality.SandEquivalentResult
import com.example.soillab.aggquality.SandEquivalentData
import com.example.soillab.aggquality.SandEquivalentReading
import com.example.soillab.aggquality.SoundnessTestResult
import com.example.soillab.aggquality.SoundnessData
import com.example.soillab.aggquality.SoundnessFraction
import com.example.soillab.aggquality.SoundnessSolutionType
import com.example.soillab.aggquality.SoundnessTestReport

// NEW Imports for missing converters
import com.example.soillab.resilientmodulus.CalculatedMrPoint
import com.example.soillab.dcp.DcpLayerResult

// Corrected TriaxialSpecimenPoint import to match its package
import com.example.soillab.triaxial.TriaxialSpecimenPoint

class RoomConverters {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = false
        serializersModule = SerializersModule {
            @Suppress("UNCHECKED_CAST")
            contextual(ClosedRange::class as KClass<ClosedRange<Float>>, ClosedFloatRangeSerializer)
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    @TypeConverter
    fun fromInstant(value: Instant?): Long? {
        return value?.toEpochMilli()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    @TypeConverter
    fun toInstant(value: Long?): Instant? {
        return value?.let { Instant.ofEpochMilli(it) }
    }

    @TypeConverter
    fun fromUUID(uuid: UUID?): String? {
        return uuid?.toString()
    }

    @TypeConverter
    fun toUUID(uuidString: String?): UUID? {
        return uuidString?.let { UUID.fromString(it) }
    }

    // ============================================
    // NEW Type Converters for Consolidation & TestInfo
    // ============================================

    @TypeConverter
    fun fromTestInfo(value: TestInfo?): String =
        json.encodeToString(serializer<TestInfo?>(), value)

    @TypeConverter
    fun toTestInfo(value: String?): TestInfo? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<TestInfo?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromConsolidationData(value: ConsolidationData?): String =
        json.encodeToString(serializer<ConsolidationData?>(), value)

    @TypeConverter
    fun toConsolidationData(value: String?): ConsolidationData? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<ConsolidationData?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromConsolidationResult(value: ConsolidationResult?): String =
        json.encodeToString(serializer<ConsolidationResult?>(), value)

    @TypeConverter
    fun toConsolidationResult(value: String?): ConsolidationResult? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<ConsolidationResult?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromConsolidationReadingList(value: List<ConsolidationReadingEntity>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<ConsolidationReadingEntity>()), value)

    @TypeConverter
    fun toConsolidationReadingList(value: String?): List<ConsolidationReadingEntity> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<ConsolidationReadingEntity>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromDoublePairList(value: List<Pair<Double, Double>>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(PairSerializer(Double.serializer(), Double.serializer())), value)

    @TypeConverter
    fun toDoublePairList(value: String?): List<Pair<Double, Double>> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(PairSerializer(Double.serializer(), Double.serializer())), value)
        } catch (_: Exception) { emptyList() }

    // Custom Serializer for Pair<A, B>
    @OptIn(InternalSerializationApi::class)
    class PairSerializer<A, B>(private val aSerializer: KSerializer<A>, private val bSerializer: KSerializer<B>) : KSerializer<Pair<A, B>> {
        override val descriptor: SerialDescriptor = buildClassSerialDescriptor("Pair") {
            element("first", aSerializer.descriptor)
            element("second", bSerializer.descriptor)
        }

        override fun serialize(encoder: Encoder, value: Pair<A, B>) {
            encoder.encodeStructure(descriptor) {
                encodeSerializableElement(descriptor, 0, aSerializer, value.first)
                encodeSerializableElement(descriptor, 1, bSerializer, value.second)
            }
        }

        override fun deserialize(decoder: Decoder): Pair<A, B> {
            return decoder.decodeStructure(descriptor) {
                var first: Any? = null
                var second: Any? = null
                while (true) {
                    when (val index = decodeElementIndex(descriptor)) {
                        0 -> first = decodeSerializableElement(descriptor, 0, aSerializer)
                        1 -> second = decodeSerializableElement(descriptor, 1, bSerializer)
                        -1 -> break
                        else -> throw Exception("Unknown index $index")
                    }
                }
                @Suppress("UNCHECKED_CAST")
                Pair(first as A, second as B)
            }
        }
    }


    // ============================================
    // 📋 1. General Primitives Lists
    // ============================================
    @TypeConverter
    fun fromStringList(value: List<String>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(String.serializer()), value)

    @TypeConverter
    fun toStringList(value: String?): List<String> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(String.serializer()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromDoubleList(value: List<Double>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(Double.serializer()), value)

    @TypeConverter
    fun toDoubleList(value: String?): List<Double> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(Double.serializer()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromIntList(value: List<Int>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(Int.serializer()), value)

    @TypeConverter
    fun toIntList(value: String?): List<Int> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(Int.serializer()), value)
        } catch (_: Exception) { emptyList() }

    // ============================================
    // 🧪 2. Sieve Analysis
    // ============================================
    @TypeConverter
    fun fromClassificationParameters(value: ClassificationParameters?): String =
        json.encodeToString(serializer<ClassificationParameters?>(), value)

    @TypeConverter
    fun toClassificationParameters(value: String?): ClassificationParameters {
        return if (value.isNullOrBlank()) ClassificationParameters() else try {
            json.decodeFromString(serializer<ClassificationParameters>(), value)
        } catch (_: Exception) { ClassificationParameters() }
    }

    @TypeConverter
    fun fromSieveCalculationResult(value: SieveCalculationResult?): String =
        json.encodeToString(serializer<SieveCalculationResult?>(), value)

    @TypeConverter
    fun toSieveCalculationResult(value: String?): SieveCalculationResult? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<SieveCalculationResult?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromSieveList(value: List<Sieve>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<Sieve>()), value)

    @TypeConverter
    fun toSieveList(value: String?): List<Sieve> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<Sieve>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromSampleType(value: SampleType): String = value.name
    @TypeConverter
    fun toSampleType(value: String): SampleType = try { SampleType.valueOf(value) } catch(_:Exception) { SampleType.entries.first() }

    // ============================================
    // 💧 3. Atterberg Limits
    // ============================================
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

    // ============================================
    // 🛣️ 4. CBR
    // ============================================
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

    // ============================================
    // 🔨 5. Proctor Compaction
    // ============================================

    @TypeConverter
    fun fromProctorDataPointList(value: List<ProctorDataPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<ProctorDataPoint>()), value)
    @TypeConverter
    fun toProctorDataPointList(value: String?): List<ProctorDataPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<ProctorDataPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromProctorTestType(value: ProctorTestType): String = value.name
    @TypeConverter
    fun toProctorTestType(value: String): ProctorTestType = try { ProctorTestType.valueOf(value) } catch(_:Exception) { ProctorTestType.entries.first() }

    // ============================================
    // ⚖️ 6. Specific Gravity
    // ============================================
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

    // ============================================
    // 🚜 7. Sand Cone
    // ============================================
    @TypeConverter
    fun fromSandConeResult(value: SandConeResult?): String = json.encodeToString(serializer<SandConeResult?>(), value)
    @TypeConverter
    fun toSandConeResult(value: String?): SandConeResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<SandConeResult?>(), value) } catch (_: Exception) { null }

    // ============================================
    // 7.1 Relative Density
    // ============================================
    @TypeConverter
    fun fromRelativeDensityData(value: RelativeDensityData?): String = json.encodeToString(serializer<RelativeDensityData?>(), value)
    @TypeConverter
    fun toRelativeDensityData(value: String?): RelativeDensityData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<RelativeDensityData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromRelativeDensityResult(value: RelativeDensityResult?): String = json.encodeToString(serializer<RelativeDensityResult?>(), value)
    @TypeConverter
    fun toRelativeDensityResult(value: String?): RelativeDensityResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<RelativeDensityResult?>(), value) } catch (_: Exception) { null }

    // ============================================
    // 🪨 8. Aggregate Quality
    // ============================================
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
    fun toParticleShapeType(value: String): ParticleShapeType = try {
        ParticleShapeType.valueOf(value)
    } catch (_:Exception) {
        ParticleShapeType.entries.firstOrNull() ?: ParticleShapeType.FLAKY
    }

    @TypeConverter
    fun fromClayLumpsResult(value: ClayLumpsResult?): String = json.encodeToString(serializer<ClayLumpsResult?>(), value)
    @TypeConverter
    fun toClayLumpsResult(value: String?): ClayLumpsResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<ClayLumpsResult?>(), value) } catch (_: Exception) { null }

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
    fun toSoundnessFractionList(value: String?): List<SoundnessFraction> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<SoundnessFraction>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromSoundnessSolutionType(value: SoundnessSolutionType): String = value.name
    @TypeConverter
    fun toSoundnessSolutionType(value: String): SoundnessSolutionType = try { SoundnessSolutionType.valueOf(value) } catch(_:Exception) { SoundnessSolutionType.entries.first() }

    @TypeConverter
    fun fromSoundnessTestReport(value: SoundnessTestReport?): String =
        json.encodeToString(serializer<SoundnessTestReport?>(), value)

    @TypeConverter
    fun toSoundnessTestReport(value: String?): SoundnessTestReport? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<SoundnessTestReport?>(), value)
        } catch (_: Exception) { null }

    // ============================================
    // ✂️ 11. Direct Shear & Strength
    // ============================================
    @TypeConverter
    fun fromDirectShearResult(value: DirectShearResult?): String = json.encodeToString(serializer<DirectShearResult?>(), value)
    @TypeConverter
    fun toDirectShearResult(value: String?): DirectShearResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<DirectShearResult?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromDirectShearData(value: DirectShearData?): String = json.encodeToString(serializer<DirectShearData?>(), value)
    @TypeConverter
    fun toDirectShearData(value: String?): DirectShearData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<DirectShearData?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromDirectShearSpecimenPointList(value: List<DirectShearSpecimenPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<DirectShearSpecimenPoint>()), value)
    @TypeConverter
    fun toDirectShearSpecimenPointList(value: String?): List<DirectShearSpecimenPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<DirectShearSpecimenPoint>()), value)
        } catch (_: Exception) { emptyList() }
        
    @TypeConverter
    fun fromUnconfinedTestData(value: UnconfinedTestData?): String = json.encodeToString(serializer<UnconfinedTestData?>(), value)
    @TypeConverter
    fun toUnconfinedTestData(value: String?): UnconfinedTestData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<UnconfinedTestData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromUnconfinedTestResult(value: UnconfinedTestResult?): String = json.encodeToString(serializer<UnconfinedTestResult?>(), value)
    @TypeConverter
    fun toUnconfinedTestResult(value: String?): UnconfinedTestResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<UnconfinedTestResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromTriaxialTestData(value: TriaxialTestData?): String =
        json.encodeToString(serializer<TriaxialTestData?>(), value)

    @TypeConverter
    fun toTriaxialTestData(value: String?): TriaxialTestData? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<TriaxialTestData?>(), value)
        } catch (_: Exception) { null }
    
    @TypeConverter
    fun fromTriaxialTestResult(value: TriaxialTestResult?): String =
        json.encodeToString(serializer<TriaxialTestResult?>(), value)

    @TypeConverter
    fun toTriaxialTestResult(value: String?): TriaxialTestResult? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<TriaxialTestResult?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromTriaxialSpecimenPointList(value: List<TriaxialSpecimenPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<TriaxialSpecimenPoint>()), value)
    @TypeConverter
    fun toTriaxialSpecimenPointList(value: String?): List<TriaxialSpecimenPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<TriaxialSpecimenPoint>()), value)
        } catch (_: Exception) { emptyList() }

    // ============================================
    // ⏳ 13. Hydrometer
    // ============================================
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
    fun toHydrometerReadingPointList(value: String?): List<HydrometerReadingPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<HydrometerReadingPoint>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromHydrometerResultPointList(value: List<HydrometerResultPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<HydrometerResultPoint>()), value)
    @TypeConverter
    fun toHydrometerResultPointList(value: String?): List<HydrometerResultPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<HydrometerResultPoint>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromHydrometerType(value: HydrometerType): String = value.name
    @TypeConverter
    fun toHydrometerType(value: String): HydrometerType = try { HydrometerType.valueOf(value) } catch(_:Exception) { HydrometerType.entries.first() }


    // ============================================
    // 💧 14. Permeability
    // ============================================
    @TypeConverter
    fun fromPermeabilityData(value: PermeabilityData?): String = json.encodeToString(serializer<PermeabilityData?>(), value)
    @TypeConverter
    fun toPermeabilityData(value: String?): PermeabilityData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<PermeabilityData?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromPermeabilityResult(value: PermeabilityResult?): String = json.encodeToString(serializer<PermeabilityResult?>(), value)
    @TypeConverter
    fun toPermeabilityResult(value: String?): PermeabilityResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<PermeabilityResult?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromPermeabilityTestType(value: PermeabilityTestType): String = value.name
    @TypeConverter
    fun toPermeabilityTestType(value: String): PermeabilityTestType = try { PermeabilityTestType.valueOf(value) } catch(_:Exception) { PermeabilityTestType.entries.first() }

    // ============================================
    // 🔨 15. DCP
    // ============================================
    @TypeConverter
    fun fromDcpResult(value: DcpResult?): String = json.encodeToString(serializer<DcpResult?>(), value)
    @TypeConverter
    fun toDcpResult(value: String?): DcpResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<DcpResult?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromDcpReadingPointList(value: List<DcpReadingPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<DcpReadingPoint>()), value)
    @TypeConverter
    fun toDcpReadingPointList(value: String?): List<DcpReadingPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<DcpReadingPoint>()), value)
        } catch (_: Exception) { emptyList() }

    // ============================================
    // 🏗️ 16. Material Strength
    // ============================================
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

    // ============================================
    // 📡 17. FWD
    // ============================================
    @TypeConverter
    fun fromFwdData(value: FwdData?): String =
        json.encodeToString(serializer<FwdData?>(), value)

    @TypeConverter
    fun toFwdData(value: String?): FwdData? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<FwdData?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromFwdSensorReadingList(value: List<FwdSensorReading>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<FwdSensorReading>()), value)

    @TypeConverter
    fun toFwdSensorReadingList(value: String?): List<FwdSensorReading> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<FwdSensorReading>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromFwdResult(value: FwdResult?): String =
        json.encodeToString(serializer<FwdResult?>(), value)

    @TypeConverter
    fun toFwdResult(value: String?): FwdResult? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<FwdResult?>(), value)
        } catch (_: Exception) { null }

    // ============================================
    // 🏗️ 18. Aggregate Properties (SG & Unit Weight)
    // ============================================
    @TypeConverter
    fun fromAggregateSgData(value: AggregateSgData?): String = json.encodeToString(serializer<AggregateSgData?>(), value)
    @TypeConverter
    fun toAggregateSgData(value: String?): AggregateSgData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<AggregateSgData?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromAggregateSgResult(value: AggregateSgResult?): String = json.encodeToString(serializer<AggregateSgResult?>(), value)
    @TypeConverter
    fun toAggregateSgResult(value: String?): AggregateSgResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<AggregateSgResult?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromAggregateSgTestType(value: AggregateSgTestType): String = value.name
    @TypeConverter
    fun toAggregateSgTestType(value: String): AggregateSgTestType = try { AggregateSgTestType.valueOf(value) } catch(_:Exception) { AggregateSgTestType.entries.first() }

    @TypeConverter
    fun fromUnitWeightData(value: UnitWeightData?): String = json.encodeToString(serializer<UnitWeightData?>(), value)
    @TypeConverter
    fun toUnitWeightData(value: String?): UnitWeightData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(serializer<UnitWeightData?>(), value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromUnitWeightResult(value: UnitWeightResult?): String = json.encodeToString(serializer<UnitWeightResult?>(), value)
    @TypeConverter
    fun toUnitWeightResult(value: String?): UnitWeightResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<UnitWeightResult?>(), value)
        } catch (_: Exception) { null }

    // ============================================
    // 🧠 19. Core & AI Helper Types
    // ============================================
    @TypeConverter
    fun fromFloatPairList(value: List<FloatPair>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<FloatPair>()), value)
    @TypeConverter
    fun toFloatPairList(value: String?): List<FloatPair> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<FloatPair>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromDataPointList(value: List<DataPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<DataPoint>()), value)
    @TypeConverter
    fun toDataPointList(value: String?): List<DataPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(serializer<DataPoint>()), value) } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromSpecificationLimitList(value: List<SpecificationLimit>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<SpecificationLimit>()), value)
    @TypeConverter
    fun toSpecificationLimitList(value: String?): List<SpecificationLimit> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<SpecificationLimit>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromConstructionRecommendationList(value: List<ConstructionRecommendation>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<ConstructionRecommendation>()), value)
    @TypeConverter
    fun toConstructionRecommendationList(value: String?): List<ConstructionRecommendation> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<ConstructionRecommendation>()), value)
        } catch (_: Exception) { emptyList() }

    // ============================================
    // 🏷️ 20. Core Enums
    // ============================================
    @TypeConverter
    fun fromSwellPotential(value: SwellPotential): String = value.name
    @TypeConverter
    fun toSwellPotential(value: String): SwellPotential = try { SwellPotential.valueOf(value) } catch(_:Exception) { SwellPotential.entries.first() }

    @TypeConverter
    fun fromCompressibility(value: Compressibility): String = value.name
    @TypeConverter
    fun toCompressibility(value: String): Compressibility = try { Compressibility.valueOf(value) } catch(_:Exception) { Compressibility.entries.first() }

    @TypeConverter
    fun fromPermeability(value: Permeability): String = value.name
    @TypeConverter
    fun toPermeability(value: String): Permeability = try { Permeability.valueOf(value) } catch(_:Exception) { Permeability.entries.first() }

    @TypeConverter
    fun fromFrostSusceptibility(value: FrostSusceptibility): String = value.name
    @TypeConverter
    fun toFrostSusceptibility(value: String): FrostSusceptibility = try { FrostSusceptibility.valueOf(value) } catch(_:Exception) { FrostSusceptibility.entries.first() }

    @TypeConverter
    fun fromShearStrength(value: ShearStrength): String = value.name
    @TypeConverter
    fun toShearStrength(value: String): ShearStrength = try { ShearStrength.valueOf(value) } catch(_:Exception) { ShearStrength.entries.first() }

    @TypeConverter
    fun fromPriority(value: Priority): String = value.name
    @TypeConverter
    fun toPriority(value: String): Priority = try { Priority.valueOf(value) } catch(_:Exception) { Priority.entries.first() }

    @TypeConverter
    fun fromDataQuality(value: DataQuality): String = value.name
    @TypeConverter
    fun toDataQuality(value: String): DataQuality = try { DataQuality.valueOf(value) } catch(_:Exception) { DataQuality.entries.first() }

    @TypeConverter
    fun fromReliabilityLevel(value: ReliabilityLevel): String = value.name
    @TypeConverter
    fun toReliabilityLevel(value: String): ReliabilityLevel = try { ReliabilityLevel.valueOf(value) } catch(_:Exception) { ReliabilityLevel.entries.first() }

    @TypeConverter
    fun fromComplianceLevel(value: ComplianceLevel): String = value.name
    @TypeConverter
    fun toComplianceLevel(value: String): ComplianceLevel = try { ComplianceLevel.valueOf(value) } catch(_:Exception) { ComplianceLevel.entries.first() }

    @TypeConverter
    fun fromSeverityLevel(value: SeverityLevel): String = value.name
    @TypeConverter
    fun toSeverityLevel(value: String): SeverityLevel = try { SeverityLevel.valueOf(value) } catch(_:Exception) { SeverityLevel.entries.first() }

    // ============================================
    // 🆕 Additional Converters (Fixing MissingTypes)
    // ============================================
    @TypeConverter
    fun fromMoistureRange(value: MoistureRange?): String =
        json.encodeToString(serializer<MoistureRange?>(), value)

    @TypeConverter
    fun toMoistureRange(value: String?): MoistureRange? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<MoistureRange?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromCalculatedMrPointList(value: List<CalculatedMrPoint>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<CalculatedMrPoint>()), value)

    @TypeConverter
    fun toCalculatedMrPointList(value: String?): List<CalculatedMrPoint> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<CalculatedMrPoint>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromDcpLayerResultList(value: List<DcpLayerResult>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<DcpLayerResult>()), value)

    @TypeConverter
    fun toDcpLayerResultList(value: String?): List<DcpLayerResult> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<DcpLayerResult>()), value)
        } catch (_: Exception) { emptyList() }

    @TypeConverter
    fun fromAdvancedClassificationResult(value: AdvancedClassificationResult?): String =
        json.encodeToString(serializer<AdvancedClassificationResult?>(), value)

    @TypeConverter
    fun toAdvancedClassificationResult(value: String?): AdvancedClassificationResult? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(serializer<AdvancedClassificationResult?>(), value)
        } catch (_: Exception) { null }

    @TypeConverter
    fun fromAtterbergDataPointList(value: List<AtterbergDataPoint>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(serializer<AtterbergDataPoint>()), value)

    @TypeConverter
    fun toAtterbergDataPointList(value: String?): List<AtterbergDataPoint> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(serializer<AtterbergDataPoint>()), value)
        } catch (_: Exception) { emptyList() }
}