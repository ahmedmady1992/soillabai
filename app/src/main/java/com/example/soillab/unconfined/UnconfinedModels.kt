@file:OptIn(InternalSerializationApi::class)

package com.example.soillab.unconfined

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

// --- نماذج اختبار الضغط غير المحصور (ASTM D2166) ---

@Entity(
    tableName = "unconfined_test_reports", // Changed from "unconfined_reports"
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
data class UnconfinedTestReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports and avoid FK errors
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: UnconfinedTestData = UnconfinedTestData(),
    @Embedded var result: UnconfinedTestResult? = null
)

@Serializable
data class UnconfinedTestData(
    var sampleDiameter: String = "71", // mm
    var sampleHeight: String = "140", // mm
    var sampleMass: String = "",       // g (الكتلة - لحساب الكثافة إذا لزم الأمر)
    var maxLoad: String = "",          // N (الحمل الأقصى عند الانهيار)
    var axialDeformation: String = ""  // mm (التشوه المحوري عند الانهيار)
)

@Serializable
data class UnconfinedTestResult(
    var sampleArea: Double = 0.0,      // m² (المساحة الأولية)
    var axialStrain: Double = 0.0,     // % (الانفعال المحوري)
    var correctedArea: Double = 0.0,   // m² (المساحة المصححة)
    var unconfinedCompressiveStrength: Double = 0.0, // Qu (kPa)
    var shearStrength: Double = 0.0    // Su (kPa) = Qu / 2
)
