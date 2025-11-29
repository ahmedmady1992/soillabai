@file:OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)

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
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
// import kotlinx.serialization.descriptors.element // Removed unused import
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.encoding.encodeStructure
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
// import kotlinx.serialization.modules.contextual // Removed unused import
import kotlin.reflect.KClass
import java.time.Instant
import java.util.UUID

// ==========================================
// 📥 Imports (استيراد النماذج)
// ==========================================

// 1. Classification & Sieve
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveCalculationResult
import com.example.soillab.sieveanalysis.ClassificationParameters
import com.example.soillab.sieveanalysis.SampleType
import com.example.soillab.liquidlimittest.CalculationResult
import com.example.soillab.liquidlimittest.LiquidLimitSample
import com.example.soillab.liquidlimittest.PlasticLimitSample
import com.example.soillab.hydrometer.HydrometerData
import com.example.soillab.hydrometer.HydrometerResult
import com.example.soillab.hydrometer.HydrometerReadingPoint
import com.example.soillab.hydrometer.HydrometerResultPoint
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
import com.example.soillab.correction.OversizeCorrectionData
import com.example.soillab.correction.OversizeCorrectionResult
import com.example.soillab.relativesandtest.RelativeDensityData
import com.example.soillab.relativesandtest.RelativeDensityResult

// 3. Geotechnical & Strength
import com.example.soillab.directshear.DirectShearResult
import com.example.soillab.directshear.DirectShearData
import com.example.soillab.directshear.DirectShearSpecimenPoint
// import com.example.soillab.directshear.TriaxialSpecimenPoint // Removed unused import
import com.example.soillab.consolidation.ConsolidationData
import com.example.soillab.consolidation.ConsolidationResult
import com.example.soillab.consolidation.ConsolidationReading
import com.example.soillab.permeability.PermeabilityData
import com.example.soillab.permeability.PermeabilityResult
import com.example.soillab.permeability.PermeabilityTestType
import com.example.soillab.strength.MaterialStrengthData
import com.example.soillab.strength.MaterialStrengthResult
import com.example.soillab.strength.StrengthTestType
import com.example.soillab.resilientmodulus.ResilientModulusResult
import com.example.soillab.resilientmodulus.ModulusTestPoint
import com.example.soillab.resilientmodulus.ModulusTestType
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

// Core & AI Helper Types (ADDED IMPORTS)
// import com.example.soillab.data.ClosedFloatRangeSerializer // Removed unused import
// import com.example.soillab.data.FloatPair // Removed unused import
// import com.example.soillab.data.DataPoint // Removed unused import
// import com.example.soillab.data.SpecificationLimit // Removed unused import
// import com.example.soillab.data.ConstructionRecommendation // Removed unused import
// import com.example.soillab.data.TestInfo // Removed unused import

// Core Enums (ADDED IMPORTS)
// import com.example.soillab.data.SwellPotential // Removed unused import
// import com.example.soillab.data.Compressibility // Removed unused import
// import com.example.soillab.data.Permeability // Removed unused import
// import com.example.soillab.data.FrostSusceptibility // Removed unused import
// import com.example.soillab.data.ShearStrength // Removed unused import
// import com.example.soillab.data.Priority // Removed unused import
// import com.example.soillab.data.DataQuality // Removed unused import
// import com.example.soillab.data.ReliabilityLevel // Removed unused import
// import com.example.soillab.data.ComplianceLevel // Removed unused import
// import com.example.soillab.data.SeverityLevel // Removed unused import
import kotlinx.serialization.builtins.serializer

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

    // ==========================================
    // NEW Type Converters for Consolidation & TestInfo
    // ==========================================

    @TypeConverter
    fun fromTestInfo(value: TestInfo?): String =
        json.encodeToString(TestInfo.serializer().nullable, value)

    @TypeConverter
    fun toTestInfo(value: String?): TestInfo? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(TestInfo.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromConsolidationData(value: ConsolidationData?): String =
        json.encodeToString(ConsolidationData.serializer().nullable, value)

    @TypeConverter
    fun toConsolidationData(value: String?): ConsolidationData? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(ConsolidationData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromConsolidationResult(value: ConsolidationResult?): String =
        json.encodeToString(ConsolidationResult.serializer().nullable, value)

    @TypeConverter
    fun toConsolidationResult(value: String?): ConsolidationResult? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(ConsolidationResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromConsolidationReadingList(value: List<ConsolidationReading>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(ConsolidationReading.serializer()), value)

    @TypeConverter
    fun toConsolidationReadingList(value: String?): List<ConsolidationReading> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(ConsolidationReading.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromDoublePairList(value: List<Pair<Double, Double>>?): String = 
        if (value == null) "[]" else json.encodeToString(ListSerializer(PairSerializer(Double.serializer(), Double.serializer())), value)

    @TypeConverter
    fun toDoublePairList(value: String?): List<Pair<Double, Double>> = 
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(PairSerializer(Double.serializer(), Double.serializer())), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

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


    // ==========================================
    // 📋 1. General Primitives Lists
    // ==========================================
    @TypeConverter
    fun fromStringList(value: List<String>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(String.serializer()), value)

    @TypeConverter
    fun toStringList(value: String?): List<String> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(String.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromDoubleList(value: List<Double>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(Double.serializer()), value)

    @TypeConverter
    fun toDoubleList(value: String?): List<Double> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(Double.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromIntList(value: List<Int>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(Int.serializer()), value)

    @TypeConverter
    fun toIntList(value: String?): List<Int> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(Int.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    // ==========================================
    // 🧪 2. Sieve Analysis
    // ==========================================
    @TypeConverter
    fun fromClassificationParameters(value: ClassificationParameters?): String =
        json.encodeToString(ClassificationParameters.serializer().nullable, value)

    @TypeConverter
    fun toClassificationParameters(value: String?): ClassificationParameters {
        return if (value.isNullOrBlank()) ClassificationParameters() else try {
            json.decodeFromString(ClassificationParameters.serializer(), value)
        } catch (_: Exception) { ClassificationParameters() } // Replaced e with _
    }

    @TypeConverter
    fun fromSieveCalculationResult(value: SieveCalculationResult?): String =
        json.encodeToString(SieveCalculationResult.serializer().nullable, value)

    @TypeConverter
    fun toSieveCalculationResult(value: String?): SieveCalculationResult? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(SieveCalculationResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromSieveList(value: List<Sieve>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(Sieve.serializer()), value)

    @TypeConverter
    fun toSieveList(value: String?): List<Sieve> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(Sieve.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromSampleType(value: SampleType): String = value.name
    @TypeConverter
    fun toSampleType(value: String): SampleType = try { SampleType.valueOf(value) } catch(_:Exception) { SampleType.entries.first() } // Replaced e with _, values() with entries

    // ==========================================
    // 💧 3. Atterberg Limits
    // ==========================================
    @TypeConverter
    fun fromCalculationResult(value: CalculationResult?): String = json.encodeToString(CalculationResult.serializer().nullable, value)
    @TypeConverter
    fun toCalculationResult(value: String?): CalculationResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(CalculationResult.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromLLSampleList(value: List<LiquidLimitSample>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(LiquidLimitSample.serializer()), value)
    @TypeConverter
    fun toLLSampleList(value: String?): List<LiquidLimitSample> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(LiquidLimitSample.serializer()), value) } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromPLSampleList(value: List<PlasticLimitSample>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(PlasticLimitSample.serializer()), value)
    @TypeConverter
    fun toPLSampleList(value: String?): List<PlasticLimitSample> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(PlasticLimitSample.serializer()), value) } catch (_: Exception) { emptyList() } // Replaced e with _

    // ==========================================
    // 🛣️ 4. CBR
    // ==========================================
    @TypeConverter
    fun fromCBRCalculationResult(value: CBRCalculationResult?): String = json.encodeToString(CBRCalculationResult.serializer().nullable, value)
    @TypeConverter
    fun toCBRCalculationResult(value: String?): CBRCalculationResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(CBRCalculationResult.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromCBRDataPointList(value: List<CBRDataPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(CBRDataPoint.serializer()), value)
    @TypeConverter
    fun toCBRDataPointList(value: String?): List<CBRDataPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(CBRDataPoint.serializer()), value) } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromTestPurpose(value: TestPurpose): String = value.name
    @TypeConverter
    fun toTestPurpose(value: String): TestPurpose = try { TestPurpose.valueOf(value) } catch (_:Exception) { TestPurpose.entries.first() } // Replaced e with _, values() with entries

    // ==========================================
    // 🔨 5. Proctor Compaction
    // ==========================================

    @TypeConverter
    fun fromProctorDataPointList(value: List<ProctorDataPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(ProctorDataPoint.serializer()), value)
    @TypeConverter
    fun toProctorDataPointList(value: String?): List<ProctorDataPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(ProctorDataPoint.serializer()), value) } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromProctorTestType(value: ProctorTestType): String = value.name
    @TypeConverter
    fun toProctorTestType(value: String): ProctorTestType = try { ProctorTestType.valueOf(value) } catch (_:Exception) { ProctorTestType.entries.first() } // Replaced e with _, values() with entries

    // ==========================================
    // ⚖️ 6. Specific Gravity
    // ==========================================
    @TypeConverter
    fun fromGsResult(value: GsResult?): String = json.encodeToString(GsResult.serializer().nullable, value)
    @TypeConverter
    fun toGsResult(value: String?): GsResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(GsResult.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromGsFineSoilData(value: GsFineSoilData?): String = json.encodeToString(GsFineSoilData.serializer().nullable, value)
    @TypeConverter
    fun toGsFineSoilData(value: String?): GsFineSoilData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(GsFineSoilData.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromGsCoarseSoilData(value: GsCoarseSoilData?): String = json.encodeToString(GsCoarseSoilData.serializer().nullable, value)
    @TypeConverter
    fun toGsCoarseSoilData(value: String?): GsCoarseSoilData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(GsCoarseSoilData.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromGsTestType(value: GsTestType): String = value.name
    @TypeConverter
    fun toGsTestType(value: String): GsTestType = try { GsTestType.valueOf(value) } catch (_:Exception) { GsTestType.entries.first() } // Replaced e with _, values() with entries

    // ==========================================
    // 🚜 7. Sand Cone
    // ==========================================
    @TypeConverter
    fun fromSandConeResult(value: SandConeResult?): String = json.encodeToString(SandConeResult.serializer().nullable, value)
    @TypeConverter
    fun toSandConeResult(value: String?): SandConeResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(SandConeResult.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    // ==========================================
    // 7.1 Relative Density
    // ==========================================
    @TypeConverter
    fun fromRelativeDensityData(value: RelativeDensityData?): String = json.encodeToString(RelativeDensityData.serializer().nullable, value)
    @TypeConverter
    fun toRelativeDensityData(value: String?): RelativeDensityData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(RelativeDensityData.serializer().nullable, value) } catch (_: Exception) { null }

    @TypeConverter
    fun fromRelativeDensityResult(value: RelativeDensityResult?): String = json.encodeToString(RelativeDensityResult.serializer().nullable, value)
    @TypeConverter
    fun toRelativeDensityResult(value: String?): RelativeDensityResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(RelativeDensityResult.serializer().nullable, value) } catch (_: Exception) { null }

    // ==========================================
    // 🪨 8. Aggregate Quality
    // ==========================================
    @TypeConverter
    fun fromLAAbrasionResult(value: LAAbrasionResult?): String = json.encodeToString(LAAbrasionResult.serializer().nullable, value)
    @TypeConverter
    fun toLAAbrasionResult(value: String?): LAAbrasionResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(LAAbrasionResult.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromParticleShapeResult(value: ParticleShapeResult?): String = json.encodeToString(ParticleShapeResult.serializer().nullable, value)
    @TypeConverter
    fun toParticleShapeResult(value: String?): ParticleShapeResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(ParticleShapeResult.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromParticleShapeType(value: ParticleShapeType): String = value.name
    @TypeConverter
    fun toParticleShapeType(value: String): ParticleShapeType = try {
        ParticleShapeType.valueOf(value)
    } catch (_:Exception) {
        ParticleShapeType.entries.firstOrNull() ?: ParticleShapeType.FLAKY // Replaced e with _, values() with entries
    }

    @TypeConverter
    fun fromClayLumpsResult(value: ClayLumpsResult?): String = json.encodeToString(ClayLumpsResult.serializer().nullable, value)
    @TypeConverter
    fun toClayLumpsResult(value: String?): ClayLumpsResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(ClayLumpsResult.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromSandEquivalentResult(value: SandEquivalentResult?): String = json.encodeToString(SandEquivalentResult.serializer().nullable, value)
    @TypeConverter
    fun toSandEquivalentResult(value: String?): SandEquivalentResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(SandEquivalentResult.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromSandEquivalentData(value: SandEquivalentData?): String = json.encodeToString(SandEquivalentData.serializer().nullable, value)
    @TypeConverter
    fun toSandEquivalentData(value: String?): SandEquivalentData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(SandEquivalentData.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromSandEquivalentReadingList(value: List<SandEquivalentReading>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(SandEquivalentReading.serializer()), value)
    @TypeConverter
    fun toSandEquivalentReadingList(value: String?): List<SandEquivalentReading> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(SandEquivalentReading.serializer()), value) } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromSoundnessTestResult(value: SoundnessTestResult?): String = json.encodeToString(SoundnessTestResult.serializer().nullable, value)
    @TypeConverter
    fun toSoundnessTestResult(value: String?): SoundnessTestResult? = if (value.isNullOrBlank()) null else try { json.decodeFromString(SoundnessTestResult.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromSoundnessData(value: SoundnessData?): String = json.encodeToString(SoundnessData.serializer().nullable, value)
    @TypeConverter
    fun toSoundnessData(value: String?): SoundnessData? = if (value.isNullOrBlank()) null else try { json.decodeFromString(SoundnessData.serializer().nullable, value) } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromSoundnessFractionList(value: List<SoundnessFraction>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(SoundnessFraction.serializer()), value)
    @TypeConverter
    fun toSoundnessFractionList(value: String?): List<SoundnessFraction> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(SoundnessFraction.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromSoundnessSolutionType(value: SoundnessSolutionType): String = value.name
    @TypeConverter
    fun toSoundnessSolutionType(value: String): SoundnessSolutionType = try { SoundnessSolutionType.valueOf(value) } catch(_:Exception) { SoundnessSolutionType.entries.first() } // Replaced e with _, values() with entries

    // ==========================================
    // 🔄 9. Resilient Modulus
    // ==========================================
    @TypeConverter
    fun fromResilientModulusResult(value: ResilientModulusResult?): String = json.encodeToString(ResilientModulusResult.serializer().nullable, value)
    @TypeConverter
    fun toResilientModulusResult(value: String?): ResilientModulusResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(ResilientModulusResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromModulusTestPointList(value: List<ModulusTestPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(ModulusTestPoint.serializer()), value)
    @TypeConverter
    fun toModulusTestPointList(value: String?): List<ModulusTestPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(ModulusTestPoint.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromModulusTestType(value: ModulusTestType): String = value.name
    @TypeConverter
    fun toModulusTestType(value: String): ModulusTestType = try { ModulusTestType.valueOf(value) } catch(_:Exception) { ModulusTestType.entries.first() } // Replaced e with _, values() with entries

    // ==========================================
    // 🛠️ 10. Oversize Correction
    // ==========================================
    @TypeConverter
    fun fromOversizeCorrectionData(value: OversizeCorrectionData?): String = json.encodeToString(OversizeCorrectionData.serializer().nullable, value)
    @TypeConverter
    fun toOversizeCorrectionData(value: String?): OversizeCorrectionData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(OversizeCorrectionData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromOversizeCorrectionResult(value: OversizeCorrectionResult?): String = json.encodeToString(OversizeCorrectionResult.serializer().nullable, value)
    @TypeConverter
    fun toOversizeCorrectionResult(value: String?): OversizeCorrectionResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(OversizeCorrectionResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    // ==========================================
    // ✂️ 11. Direct Shear & Strength
    // ==========================================
    @TypeConverter
    fun fromDirectShearResult(value: DirectShearResult?): String = json.encodeToString(DirectShearResult.serializer().nullable, value)
    @TypeConverter
    fun toDirectShearResult(value: String?): DirectShearResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(DirectShearResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromDirectShearData(value: DirectShearData?): String = json.encodeToString(DirectShearData.serializer().nullable, value)
    @TypeConverter
    fun toDirectShearData(value: String?): DirectShearData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(DirectShearData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromDirectShearSpecimenPointList(value: List<DirectShearSpecimenPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(DirectShearSpecimenPoint.serializer()), value)
    @TypeConverter
    fun toDirectShearSpecimenPointList(value: String?): List<DirectShearSpecimenPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(DirectShearSpecimenPoint.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _
        
    @TypeConverter
    fun fromUnconfinedTestData(value: UnconfinedTestData?): String = json.encodeToString(value)
    @TypeConverter
    fun toUnconfinedTestData(value: String?): UnconfinedTestData? = if (value.isNullOrBlank()) null else json.decodeFromString(value)

    @TypeConverter
    fun fromUnconfinedTestResult(value: UnconfinedTestResult?): String = json.encodeToString(value)
    @TypeConverter
    fun toUnconfinedTestResult(value: String?): UnconfinedTestResult? = if (value.isNullOrBlank()) null else json.decodeFromString(value)

    @TypeConverter
    fun fromTriaxialTestData(value: TriaxialTestData?): String =
        json.encodeToString(TriaxialTestData.serializer().nullable, value)

    @TypeConverter
    fun toTriaxialTestData(value: String?): TriaxialTestData? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(TriaxialTestData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _
    
    @TypeConverter
    fun fromTriaxialTestResult(value: TriaxialTestResult?): String =
        json.encodeToString(TriaxialTestResult.serializer().nullable, value)

    @TypeConverter
    fun toTriaxialTestResult(value: String?): TriaxialTestResult? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(TriaxialTestResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromTriaxialSpecimenPointList(value: List<TriaxialSpecimenPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(TriaxialSpecimenPoint.serializer()), value)
    @TypeConverter
    fun toTriaxialSpecimenPointList(value: String?): List<TriaxialSpecimenPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(TriaxialSpecimenPoint.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    // ==========================================
    // ⏳ 13. Hydrometer
    // ==========================================
    @TypeConverter
    fun fromHydrometerData(value: HydrometerData?): String = json.encodeToString(HydrometerData.serializer().nullable, value)
    @TypeConverter
    fun toHydrometerData(value: String?): HydrometerData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(HydrometerData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromHydrometerResult(value: HydrometerResult?): String = json.encodeToString(HydrometerResult.serializer().nullable, value)
    @TypeConverter
    fun toHydrometerResult(value: String?): HydrometerResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(HydrometerResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromHydrometerReadingPointList(value: List<HydrometerReadingPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(HydrometerReadingPoint.serializer()), value)
    @TypeConverter
    fun toHydrometerReadingPointList(value: String?): List<HydrometerReadingPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(HydrometerReadingPoint.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromHydrometerResultPointList(value: List<HydrometerResultPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(HydrometerResultPoint.serializer()), value)
    @TypeConverter
    fun toHydrometerResultPointList(value: String?): List<HydrometerResultPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(HydrometerResultPoint.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    // ==========================================
    // 💧 14. Permeability
    // ==========================================
    @TypeConverter
    fun fromPermeabilityData(value: PermeabilityData?): String = json.encodeToString(PermeabilityData.serializer().nullable, value)
    @TypeConverter
    fun toPermeabilityData(value: String?): PermeabilityData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(PermeabilityData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromPermeabilityResult(value: PermeabilityResult?): String = json.encodeToString(PermeabilityResult.serializer().nullable, value)
    @TypeConverter
    fun toPermeabilityResult(value: String?): PermeabilityResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(PermeabilityResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromPermeabilityTestType(value: PermeabilityTestType): String = value.name
    @TypeConverter
    fun toPermeabilityTestType(value: String): PermeabilityTestType = try { PermeabilityTestType.valueOf(value) } catch(_:Exception) { PermeabilityTestType.entries.first() } // Replaced e with _, values() with entries

    // ==========================================
    // 🔨 15. DCP
    // ==========================================
    @TypeConverter
    fun fromDcpResult(value: DcpResult?): String = json.encodeToString(DcpResult.serializer().nullable, value)
    @TypeConverter
    fun toDcpResult(value: String?): DcpResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(DcpResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromDcpReadingPointList(value: List<DcpReadingPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(DcpReadingPoint.serializer()), value)
    @TypeConverter
    fun toDcpReadingPointList(value: String?): List<DcpReadingPoint> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(DcpReadingPoint.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    // ==========================================
    // 🏗️ 16. Material Strength
    // ==========================================
    @TypeConverter
    fun fromMaterialStrengthData(value: MaterialStrengthData?): String = json.encodeToString(MaterialStrengthData.serializer().nullable, value)
    @TypeConverter
    fun toMaterialStrengthData(value: String?): MaterialStrengthData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(MaterialStrengthData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromMaterialStrengthResult(value: MaterialStrengthResult?): String = json.encodeToString(MaterialStrengthResult.serializer().nullable, value)
    @TypeConverter
    fun toMaterialStrengthResult(value: String?): MaterialStrengthResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(MaterialStrengthResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromStrengthTestType(value: StrengthTestType): String = value.name
    @TypeConverter
    fun toStrengthTestType(value: String): StrengthTestType = try { StrengthTestType.valueOf(value) } catch(_:Exception) { StrengthTestType.entries.first() } // Replaced e with _, values() with entries

    // ==========================================
    // 📡 17. FWD
    // ==========================================
    @TypeConverter
    fun fromFwdData(value: FwdData?): String =
        json.encodeToString(FwdData.serializer().nullable, value)

    @TypeConverter
    fun toFwdData(value: String?): FwdData? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(FwdData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromFwdSensorReadingList(value: List<FwdSensorReading>?): String =
        if (value == null) "[]" else json.encodeToString(ListSerializer(FwdSensorReading.serializer()), value)

    @TypeConverter
    fun toFwdSensorReadingList(value: String?): List<FwdSensorReading> =
        if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(FwdSensorReading.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromFwdResult(value: FwdResult?): String =
        json.encodeToString(FwdResult.serializer().nullable, value)

    @TypeConverter
    fun toFwdResult(value: String?): FwdResult? =
        if (value.isNullOrBlank()) null else try {
            json.decodeFromString(FwdResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    // ==========================================
    // 🏗️ 18. Aggregate Properties (SG & Unit Weight)
    // ==========================================
    @TypeConverter
    fun fromAggregateSgData(value: AggregateSgData?): String = json.encodeToString(AggregateSgData.serializer().nullable, value)
    @TypeConverter
    fun toAggregateSgData(value: String?): AggregateSgData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(AggregateSgData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromAggregateSgResult(value: AggregateSgResult?): String = json.encodeToString(AggregateSgResult.serializer().nullable, value)
    @TypeConverter
    fun toAggregateSgResult(value: String?): AggregateSgResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(AggregateSgResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromAggregateSgTestType(value: AggregateSgTestType): String = value.name
    @TypeConverter
    fun toAggregateSgTestType(value: String): AggregateSgTestType = try { AggregateSgTestType.valueOf(value) } catch(_:Exception) { AggregateSgTestType.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromUnitWeightData(value: UnitWeightData?): String = json.encodeToString(UnitWeightData.serializer().nullable, value)
    @TypeConverter
    fun toUnitWeightData(value: String?): UnitWeightData? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(UnitWeightData.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    @TypeConverter
    fun fromUnitWeightResult(value: UnitWeightResult?): String = json.encodeToString(UnitWeightResult.serializer().nullable, value)
    @TypeConverter
    fun toUnitWeightResult(value: String?): UnitWeightResult? = if (value.isNullOrBlank()) null else try {
            json.decodeFromString(UnitWeightResult.serializer().nullable, value)
        } catch (_: Exception) { null } // Replaced e with _

    // ==========================================
    // 🧠 19. Core & AI Helper Types
    // ==========================================
    @TypeConverter
    fun fromFloatPairList(value: List<FloatPair>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(FloatPair.serializer()), value)
    @TypeConverter
    fun toFloatPairList(value: String?): List<FloatPair> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(FloatPair.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromDataPointList(value: List<DataPoint>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(DataPoint.serializer()), value)
    @TypeConverter
    fun toDataPointList(value: String?): List<DataPoint> = if (value.isNullOrBlank()) emptyList() else try { json.decodeFromString(ListSerializer(DataPoint.serializer()), value) } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromSpecificationLimitList(value: List<SpecificationLimit>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(SpecificationLimit.serializer()), value)
    @TypeConverter
    fun toSpecificationLimitList(value: String?): List<SpecificationLimit> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(SpecificationLimit.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    @TypeConverter
    fun fromConstructionRecommendationList(value: List<ConstructionRecommendation>?): String = if (value == null) "[]" else json.encodeToString(ListSerializer(ConstructionRecommendation.serializer()), value)
    @TypeConverter
    fun toConstructionRecommendationList(value: String?): List<ConstructionRecommendation> = if (value.isNullOrBlank()) emptyList() else try {
            json.decodeFromString(ListSerializer(ConstructionRecommendation.serializer()), value)
        } catch (_: Exception) { emptyList() } // Replaced e with _

    // ==========================================
    // 🏷️ 20. Core Enums
    // ==========================================
    @TypeConverter
    fun fromSwellPotential(value: SwellPotential): String = value.name
    @TypeConverter
    fun toSwellPotential(value: String): SwellPotential = try { SwellPotential.valueOf(value) } catch(_:Exception) { SwellPotential.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromCompressibility(value: Compressibility): String = value.name
    @TypeConverter
    fun toCompressibility(value: String): Compressibility = try { Compressibility.valueOf(value) } catch(_:Exception) { Compressibility.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromPermeability(value: Permeability): String = value.name
    @TypeConverter
    fun toPermeability(value: String): Permeability = try { Permeability.valueOf(value) } catch(_:Exception) { Permeability.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromFrostSusceptibility(value: FrostSusceptibility): String = value.name
    @TypeConverter
    fun toFrostSusceptibility(value: String): FrostSusceptibility = try { FrostSusceptibility.valueOf(value) } catch(_:Exception) { FrostSusceptibility.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromShearStrength(value: ShearStrength): String = value.name
    @TypeConverter
    fun toShearStrength(value: String): ShearStrength = try { ShearStrength.valueOf(value) } catch(_:Exception) { ShearStrength.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromPriority(value: Priority): String = value.name
    @TypeConverter
    fun toPriority(value: String): Priority = try { Priority.valueOf(value) } catch(_:Exception) { Priority.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromDataQuality(value: DataQuality): String = value.name
    @TypeConverter
    fun toDataQuality(value: String): DataQuality = try { DataQuality.valueOf(value) } catch(_:Exception) { DataQuality.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromReliabilityLevel(value: ReliabilityLevel): String = value.name
    @TypeConverter
    fun toReliabilityLevel(value: String): ReliabilityLevel = try { ReliabilityLevel.valueOf(value) } catch(_:Exception) { ReliabilityLevel.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromComplianceLevel(value: ComplianceLevel): String = value.name
    @TypeConverter
    fun toComplianceLevel(value: String): ComplianceLevel = try { ComplianceLevel.valueOf(value) } catch(_:Exception) { ComplianceLevel.entries.first() } // Replaced e with _, values() with entries

    @TypeConverter
    fun fromSeverityLevel(value: SeverityLevel): String = value.name
    @TypeConverter
    fun toSeverityLevel(value: String): SeverityLevel = try { SeverityLevel.valueOf(value) } catch(_:Exception) { SeverityLevel.entries.first() } // Replaced e with _, values() with entries
}