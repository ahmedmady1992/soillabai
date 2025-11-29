@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.aggquality

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- نماذج جودة الركام (Aggregate Quality) ---

// --- LA Abrasion ---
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
    var percentLoss: Double = 0.0
)

@Entity(
    tableName = "la_abrasion_reports",
    indices = [Index(value = ["boreholeId"])],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class LAAbrasionReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: LAAbrasionData = LAAbrasionData(),
    var result: LAAbrasionResult? = null
)

data class ExampleLAAbrasionData(val data: LAAbrasionData, val descriptionResId: Int)

// --- Particle Shape ---
@Serializable
enum class ParticleShapeType(val displayResId: Int) {
    FLAT(R.string.particle_type_flat),
    ELONGATED(R.string.particle_type_elongated),
    FLAT_AND_ELONGATED(R.string.particle_type_flaky),
    FLAKY(R.string.particle_type_flaky)

}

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

@Entity(
    tableName = "particle_shape_reports",
    indices = [Index(value = ["boreholeId"])],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class ParticleShapeReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: ParticleShapeData = ParticleShapeData(),
    var result: ParticleShapeResult? = null
)

data class ExampleParticleShapeData(val data: ParticleShapeData, val descriptionResId: Int)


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

@Entity(
    tableName = "clay_lumps_reports",
    indices = [Index(value = ["boreholeId"])],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class ClayLumpsReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: ClayLumpsData = ClayLumpsData(),
    var result: ClayLumpsResult? = null
)

data class ClayLumpsExampleData(val data: ClayLumpsData, val descriptionResId: Int)

// --- نماذج المكافئ الرملي (Sand Equivalent) ---
@Serializable
data class SandEquivalentReading(
    var id: Int = 0,
    var clayReading: String = "",
    var sandReading: String = ""
)

@Serializable
data class SandEquivalentData(
    var readings: List<SandEquivalentReading> = listOf(SandEquivalentReading(id = 1)),
    var specLimit: String = "75"
)

@Serializable
data class SandEquivalentResult(
    var individualResults: List<Double> = emptyList(),
    var averageResult: Double = 0.0
)

@Entity(
    tableName = "sand_equivalent_reports",
    indices = [Index(value = ["boreholeId"])],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class SandEquivalentReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: SandEquivalentData = SandEquivalentData(),
    var result: SandEquivalentResult? = null
)

data class SandEquivalentExampleData(val data: SandEquivalentData, val descriptionResId: Int)

// --- نماذج الأصالة (Soundness) ---
@Serializable
enum class SoundnessSolutionType(val displayResId: Int) {
    SODIUM_SULFATE(R.string.soundness_sodium_sulfate),
    MAGNESIUM_SULFATE(R.string.soundness_magnesium_sulfate)
}

@Serializable
data class SoundnessFraction(
    var sieveSize: String = "",
    var initialWeight: String = "",
    var finalWeight: String = ""
)

@Serializable
data class SoundnessData(
    var solutionType: SoundnessSolutionType = SoundnessSolutionType.SODIUM_SULFATE,
    var fractions: List<SoundnessFraction> = standardFractions(),
    var specLimit: String = "12"
) {
    companion object {
        fun standardFractions(): List<SoundnessFraction> = listOf(
            SoundnessFraction("1 1/2\" - 1\""),
            SoundnessFraction("1\" - 3/4\""),
            SoundnessFraction("3/4\" - 1/2\""),
            SoundnessFraction("1/2\" - 3/8\""),
            SoundnessFraction("3/8\" - No. 4"),
            SoundnessFraction("No. 4 - No. 8")
        )
    }
}

@Serializable
data class SoundnessTestResult(
    var individualLosses: List<Double> = emptyList(),
    var weightedAverageLoss: Double = 0.0
)

@Entity(
    tableName = "soundness_reports",
    indices = [Index(value = ["boreholeId"])],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class SoundnessReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: SoundnessData = SoundnessData(),
    var result: SoundnessTestResult? = null
)

data class SoundnessExampleData(val data: SoundnessData, val descriptionResId: Int)
