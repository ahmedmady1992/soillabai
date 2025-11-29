@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.permeability


import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- (إضافة جديدة) نماذج اختبار النفاذية (ASTM D2434 / D5084) ---
@Serializable
enum class PermeabilityTestType { CONSTANT_HEAD, FALLING_HEAD }

@Entity(
    tableName = "permeability_reports",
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
data class PermeabilityReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports and avoid FK errors
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: PermeabilityTestType = PermeabilityTestType.CONSTANT_HEAD,
    var data: PermeabilityData = PermeabilityData(),
    var result: PermeabilityResult? = null
)

@Serializable
data class PermeabilityData(
    // Constant Head
    var constHeadSampleLength: String = "",
    var constHeadSampleArea: String = "",
    var constHeadHeadDiff: String = "",
    var constHeadTime: String = "",
    var constHeadQuantity: String = "",
    // Falling Head
    var fallHeadSampleLength: String = "",
    var fallHeadSampleArea: String = "",
    var fallHeadStandpipeArea: String = "",
    var fallHeadInitialHead: String = "",
    var fallHeadFinalHead: String = "",
    var fallHeadTime: String = ""
)

@Serializable
data class PermeabilityResult(
    val permeability: Double = 0.0 // K (cm/s)
)
// --- (نهاية الإضافة) ---
