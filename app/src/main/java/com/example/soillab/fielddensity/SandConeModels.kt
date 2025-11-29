@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.fielddensity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.util.UUID

// --- نماذج اختبار الكثافة الحقلية (Sand Cone) ---
@Serializable
data class SandConeCalibrationData(
    var sandDensity: String = "",
    var coneWeight: String = ""
)

@Serializable
data class SandConeFieldData(
    var initialWeight: String = "",
    var finalWeight: String = "",
    var wetSoilWeight: String = "",
    var moistureContent: String = "",
    var requiredCompaction: String = "95"
)

@Serializable
data class SandConeResult(
    var sandInHoleWeight: Double = 0.0,
    var holeVolume: Double = 0.0,
    var wetDensity: Double = 0.0,
    var dryDensity: Double = 0.0,
    var proctorMDD: Double? = null,
    var compactionPercentage: Double? = null,
    @Ignore @Transient var requiredCompaction: Double = 95.0
)

@Entity(
    tableName = "sand_cone_reports",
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
data class SandConeReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports and avoid FK errors
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var calibrationData: SandConeCalibrationData = SandConeCalibrationData(),
    @Embedded var fieldTestData: SandConeFieldData = SandConeFieldData(),
    var selectedProctorId: String? = null,
    var result: SandConeResult? = null
)

data class ExampleSandConeData(
    val calibrationData: SandConeCalibrationData,
    val fieldTestData: SandConeFieldData,
    val descriptionResId: Int
)
