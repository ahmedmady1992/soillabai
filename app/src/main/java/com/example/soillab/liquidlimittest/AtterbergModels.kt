@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.liquidlimittest

import androidx.room.*
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.util.UUID

// --- الكيانات الجديدة المهيكلة ---

@Entity(
    tableName = "atterberg_tests",
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class AtterbergTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(
    tableName = "liquid_limit_samples",
    primaryKeys = ["testId", "sampleNumber"],
    foreignKeys = [
        ForeignKey(
            entity = AtterbergTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class LiquidLimitSampleEntity(
    val id: String = UUID.randomUUID().toString(),
    val testId: String,
    val sampleNumber: Int,
    var blows: String = "",
    var waterContent: String = "",
    var containerId: String = "",
    var massContainer: String = "",
    var massWetSoil: String = "",
    var massDrySoil: String = ""
)

@Entity(
    tableName = "plastic_limit_samples",
    primaryKeys = ["testId", "sampleNumber"],
    foreignKeys = [
        ForeignKey(
            entity = AtterbergTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class PlasticLimitSampleEntity(
    val id: String = UUID.randomUUID().toString(),
    val testId: String,
    val sampleNumber: Int,
    var waterContent: String = "",
    var containerId: String = "",
    var massContainer: String = "",
    var massWetSoil: String = "",
    var massDrySoil: String = ""
)


@Entity(
    tableName = "atterberg_results",
    foreignKeys = [
        ForeignKey(
            entity = AtterbergTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class AtterbergResult(
    @PrimaryKey val testId: String,
    var liquidLimit: Float? = null,
    var plasticLimit: Float? = null,
    var plasticityIndex: Float? = null,
    var points: List<AtterbergDataPoint> = emptyList(),
    var bestFitLine: List<AtterbergDataPoint> = emptyList(),
    var isNonPlastic: Boolean = false,
    var advancedAnalysis: AdvancedClassificationResult? = null,
    var calculationMethod: String = "Standard Flow Curve",
    var correlationCoefficient: Float? = null
)

// --- POJO لتجميع بيانات الاختبار ---

@Serializable
data class AtterbergTestWithDetails(
    @Embedded
    val test: AtterbergTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val llSamples: List<LiquidLimitSampleEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val plSamples: List<PlasticLimitSampleEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: AtterbergResult?
)


// --- كائنات الملخص والبيانات الأخرى ---

@Serializable
data class AtterbergReportSummary(
    var id: String = "",
    var boreholeNo: String = "",
    var sampleNo: String = "",
    var testDate: String = "",
    var liquidLimit: Float? = null,
    var plasticityIndex: Float? = null
)

data class ExampleAtterbergData(
    val descriptionResId: Int,
    val llSamples: List<LiquidLimitSampleEntity>,
    val plSamples: List<PlasticLimitSampleEntity>
)
