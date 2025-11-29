@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.correction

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

// --- (إضافة جديدة) نماذج تصحيح الحجم الزائد (ASTM D4718) ---
@Serializable
data class OversizeCorrectionData(
    var percentFine: String = "",       // Pf (e.g., "70")
    var fineDryDensity: String = "",    // γd,f
    var fineWaterContent: String = "",  // wf %
    var coarseSpecGravity: String = "2.65", // Gs,c
    var coarseWaterContent: String = "1.0",   // wc %
    var unitWeightWater: String = "1.0" // γw (g/cm³)
    // percentCoarse (Pc) will be calculated as (100 - percentFine)
)

@Serializable
data class OversizeCorrectionResult(
    val percentFine: Double,
    val percentCoarse: Double,
    val correctedDryDensity: Double,    // γd,T
    val correctedWaterContent: Double // wT %
)

@Entity(
    tableName = "oversize_correction_reports",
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
data class OversizeCorrectionReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var data: OversizeCorrectionData = OversizeCorrectionData(), // لا نستخدم @Embedded هنا، سنستخدم TypeConverter
    var result: OversizeCorrectionResult? = null
)
