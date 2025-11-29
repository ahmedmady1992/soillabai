@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.sieveanalysis

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.R
import com.example.soillab.data.*
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.util.UUID

// ------------------------------------------------------------------------
// 💾 كيانات قاعدة البيانات (Database Entities)
// ------------------------------------------------------------------------

@Entity(tableName = "sieve_reports", indices = [Index(value = ["boreholeId"])])
@Serializable
data class SieveAnalysisReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var parameters: ClassificationParameters = ClassificationParameters(),
    @Embedded var testInfo: TestInfo = TestInfo(),
    var sieves: List<Sieve> = emptyList(),
    var result: SieveAnalysisResult? = null
)

// ------------------------------------------------------------------------
// 📝 نماذج الإدخال (Input Models)
// ------------------------------------------------------------------------

@Serializable
data class ClassificationParameters(
    var liquidLimit: String = "",
    var plasticLimit: String = "",
    var initialWeight: String = ""
)

enum class SampleType(val displayNameResId: Int) {
    SOIL(R.string.sample_type_soil),
    AGGREGATE(R.string.sample_type_aggregate)
}

@Serializable
data class Sieve(
    var name: String = "",
    var opening: Double = 0.0,
    var retainedWeight: String = "",
    var cumulativeRetained: Double = 0.0, // للحسابات الداخلية
    var percentPassing: Double = 0.0,
    var specMin: Double = 0.0,
    var specMax: Double = 0.0
) {
    companion object {
        // المجموعة القياسية للتربة
        fun standardSet() = listOf(
            Sieve("3\"", 75.0), Sieve("2\"", 50.0), Sieve("1.5\"", 37.5),
            Sieve("1\"", 25.0), Sieve("3/4\"", 19.0), Sieve("1/2\"", 12.5),
            Sieve("3/8\"", 9.5), Sieve("No. 4", 4.75), Sieve("No. 10", 2.00),
            Sieve("No. 20", 0.850), Sieve("No. 40", 0.425), Sieve("No. 60", 0.250),
            Sieve("No. 100", 0.150), Sieve("No. 200", 0.075), Sieve("Pan", 0.0)
        )

        // مجموعة الركام (للمستقبل)
        fun aggregateSet() = listOf(
            Sieve("1\"", 25.0), Sieve("3/4\"", 19.0), Sieve("1/2\"", 12.5),
            Sieve("3/8\"", 9.5), Sieve("No. 4", 4.75), Sieve("No. 8", 2.36),
            Sieve("Pan", 0.0)
        )
    }
}

// ------------------------------------------------------------------------
// 🧪 نماذج النتائج (Result Models) - قلب النظام
// ------------------------------------------------------------------------

@Serializable
data class SieveAnalysisResult(
    @Ignore @Transient var sieves: List<Sieve> = emptyList(),

    // النسب الأساسية
    var percentGravel: Float = 0f,
    var percentSand: Float = 0f,
    var percentFines: Float = 0f,

    // المعاملات الهندسية (D-Values) - للدقة العالية
    var d10: Double? = null,
    var d30: Double? = null,
    var d60: Double? = null,

    // معاملات الانتظام والانحناء
    var cu: Double? = null, // Uniformity Coefficient
    var cc: Double? = null, // Coefficient of Curvature

    var finenessModulus: Float = 0f,
    var materialLossPercentage: Float? = null,

    // النتائج المتقدمة
    var classification: SoilClassificationResult? = null,
    var frostSusceptibility: FrostSusceptibilityResult? = null, // 🟢 الحقل الذي كان مفقوداً
    var estimatedPermeability: Double? = null,

    // 🧠 التنبؤات الذكية (Mad Engineer Features)
    var predictedProperties: PredictedProperties? = null
)

@Serializable
data class SoilClassificationResult(
    var aashto: AASHTOResult = AASHTOResult(),
    var uscs: USCSResult = USCSResult(),
    var aiCommentaryResId: Int = 0
)

@Serializable
data class AASHTOResult(
    var group: String = "N/A",
    var description: String = ""
)

@Serializable
data class USCSResult(
    var groupSymbol: String = "N/A",
    var groupName: String = ""
)

@Serializable
data class FrostSusceptibilityResult(
    var group: String = "", // e.g., "F1", "F2"
    var description: String = "" // e.g., "High Risk"
)

@Serializable
data class PredictedProperties(
    var predictedMdd: Float? = null, // Maximum Dry Density
    var predictedOmc: Float? = null, // Optimum Moisture Content
    var predictedCbr: Float? = null  // California Bearing Ratio
)