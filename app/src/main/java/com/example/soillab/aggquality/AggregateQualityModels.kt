@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.aggquality

import androidx.room.*
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// =====================================================================================
// --- LA Abrasion ---
// =====================================================================================
@Entity(
    tableName = "la_abrasion_tests",
    foreignKeys = [ForeignKey(entity = Borehole::class, parentColumns = ["boreholeId"], childColumns = ["boreholeId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class LaAbrasionTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: LAAbrasionData = LAAbrasionData(),
    @Embedded var result: LAAbrasionResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Serializable
data class LAAbrasionData(
    var grading: String = "A",
    var initialWeight: String = "",
    var finalWeight: String = "",
    var specLimit: String = "40"
)

@Serializable
data class LAAbrasionResult(
    var lossWeight: Double = 0.0,
    var percentLoss: Double = 0.0,
    var isPassing: Boolean = false
)

// =====================================================================================
// --- Particle Shape ---
// =====================================================================================
@Serializable
enum class ParticleShapeType(val displayResId: Int) {
    FLAT(R.string.particle_type_flat),
    ELONGATED(R.string.particle_type_elongated),
    FLAT_AND_ELONGATED(R.string.particle_type_flaky),
    FLAKY(R.string.particle_type_flaky)
}

@Entity(
    tableName = "particle_shape_tests",
    foreignKeys = [ForeignKey(entity = Borehole::class, parentColumns = ["boreholeId"], childColumns = ["boreholeId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class ParticleShapeTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: ParticleShapeData = ParticleShapeData(),
    @Embedded var result: ParticleShapeResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Serializable
data class ParticleShapeData(
    var initialWeight: String = "",
    var ratio: String = "3:1",
    var particleType: ParticleShapeType = ParticleShapeType.FLAT_AND_ELONGATED,
    var weightExceedingRatio: String = "",
    var specLimit: String = "15"
)

@Serializable
data class ParticleShapeResult(
    var percentExceedingRatio: Double = 0.0
)

data class ParticleShapeReport(
    val id: String,
    val boreholeId: String?,
    val testInfo: TestInfo,
    val data: ParticleShapeData,
    val result: ParticleShapeResult?
)


// =====================================================================================
// --- Clay Lumps ---
// =====================================================================================
@Entity(
    tableName = "clay_lumps_tests",
    foreignKeys = [ForeignKey(entity = Borehole::class, parentColumns = ["boreholeId"], childColumns = ["boreholeId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class ClayLumpsTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: ClayLumpsData = ClayLumpsData(),
    @Embedded var result: ClayLumpsResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Serializable
data class ClayLumpsData(
    var initialWeight: String = "",
    var finalWeight: String = "",
    var specLimit: String = "3.0"
)

@Serializable
data class ClayLumpsResult(
    var weightLoss: Double = 0.0,
    var percentLoss: Double = 0.0
)

// =====================================================================================
// --- Sand Equivalent ---
// =====================================================================================
@Entity(
    tableName = "sand_equivalent_tests",
    foreignKeys = [ForeignKey(entity = Borehole::class, parentColumns = ["boreholeId"], childColumns = ["boreholeId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class SandEquivalentTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var specLimit: String = "75",
    @Embedded var result: SandEquivalentResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(tableName = "sand_equivalent_readings", primaryKeys = ["testId", "readingNumber"], foreignKeys = [ForeignKey(entity = SandEquivalentTest::class, parentColumns = ["testId"], childColumns = ["testId"], onDelete = ForeignKey.CASCADE)])
@Serializable
data class SandEquivalentReadingEntity(
    val testId: String,
    val readingNumber: Int,
    var clayReading: String = "",
    var sandReading: String = ""
)

@Serializable
data class SandEquivalentResult(
    var averageResult: Double = 0.0
)

data class SandEquivalentTestWithDetails(
    @Embedded val test: SandEquivalentTest,
    @Relation(parentColumn = "testId", entityColumn = "testId") val readings: List<SandEquivalentReadingEntity>
)

// =====================================================================================
// --- Soundness ---
// =====================================================================================
@Serializable
enum class SoundnessSolutionType(val displayResId: Int) {
    SODIUM_SULFATE(R.string.soundness_sodium_sulfate),
    MAGNESIUM_SULFATE(R.string.soundness_magnesium_sulfate)
}

@Entity(
    tableName = "soundness_tests",
    foreignKeys = [ForeignKey(entity = Borehole::class, parentColumns = ["boreholeId"], childColumns = ["boreholeId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class SoundnessTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: SoundnessData = SoundnessData(),
    @Embedded var result: SoundnessTestResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(tableName = "soundness_fractions", primaryKeys = ["testId", "sieveSize"], foreignKeys = [ForeignKey(entity = SoundnessTest::class, parentColumns = ["testId"], childColumns = ["testId"], onDelete = ForeignKey.CASCADE)])
@Serializable
data class SoundnessFractionEntity(
    val testId: String,
    var sieveSize: String,
    var initialWeight: String = "",
    var finalWeight: String = ""
)

@Serializable
data class SoundnessTestResult(
    var weightedAverageLoss: Double = 0.0,
    var individualLosses: List<Double> = emptyList()
)

data class SoundnessTestWithDetails(
    @Embedded val test: SoundnessTest,
    @Relation(parentColumn = "testId", entityColumn = "testId") val fractions: List<SoundnessFractionEntity>
)
