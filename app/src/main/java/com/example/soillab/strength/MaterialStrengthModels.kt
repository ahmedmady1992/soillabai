@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.strength

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- (إضافة جديدة) نماذج اختبار مقاومة المواد (UCS/ITS) ---
@Serializable
enum class StrengthTestType { UCS, ITS }

@Entity(
    tableName = "material_strength_reports",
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
data class MaterialStrengthReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: StrengthTestType = StrengthTestType.UCS,
    var data: MaterialStrengthData = MaterialStrengthData(),
    var result: MaterialStrengthResult? = null
)

@Serializable
data class MaterialStrengthData(
    var sampleDiameter: String = "",
    var sampleHeight: String = "",
    var peakLoad: String = "", // (kN)
    var deformationAtPeak: String = "" // (mm) - فقط لـ UCS
)

@Serializable
data class MaterialStrengthResult(
    val calculatedStress: Double,
    val resultUnit: String // "MPa" or "kPa"
)
// --- (نهاية الإضافة) ---
