@file:OptIn(kotlinx.serialization.InternalSerializationApi::class)

package com.example.soillab.asphalt.common

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.Serializable
import java.util.UUID

// =========================================================================
// 🛣️ 1. Job Mix Formula (JMF) Management
// =========================================================================

@Entity(tableName = "asphalt_mix_designs")
@Serializable
data class AsphaltMixDesign(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val name: String,
    val mixType: String = "AC-19", // e.g. Wearing Course, Base Course
    val targetAsphaltContent: Double,
    val gsb: Double, // Aggregate Bulk Specific Gravity
    val gsa: Double, // Apparent Specific Gravity
    val bitumenGs: Double = 1.03,
    val targetGmm: Double = 0.0,
    val gradation: List<JmfGradationPoint> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class JmfGradationPoint(
    val sieveSizeMm: Double,
    val sieveName: String,
    val targetPassing: Double,
    val minLimit: Double,
    val maxLimit: Double
)

@Serializable
data class GyratoryPoint(
    val gyration: Int,
    val heightMm: Double,
    val percentGmm: Double = 0.0
)

// =========================================================================
// 🏗️ 2. Marshall Test Entities
// =========================================================================

@Entity(tableName = "asphalt_marshall_designs")
@Serializable
data class AsphaltMarshallDesign(
    @PrimaryKey val designId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String? = null,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val mixingTemp: Double = 160.0,
    val compactionTemp: Double = 145.0,
    val trafficCategory: String = "Heavy",
    val stabilityUnit: String = "kN",
    val flowUnit: String = "mm",
    val useRap: Boolean = false,
    val rapPercent: Double = 0.0,
    val rapBinderContent: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "asphalt_marshall_tests",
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
data class AsphaltMarshallTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String? = null,
    val mixDesignId: String? = null, // Link to JMF
    val marshallDesignId: String? = null, // Link to multi-point design
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val asphaltContent: Double = 4.0,
    
    // Constants for volumetric analysis (from Excel template)
    val gsb: Double = 2.650,
    val gb: Double = 1.025,
    val gmmOverride: Double = 0.0,
    val dialFactor: Double = 1.0, // Used to convert KN to Kg if needed
    
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "marshall_specimens",
    primaryKeys = ["testId", "specimenIndex"],
    foreignKeys = [
        ForeignKey(
            entity = AsphaltMarshallTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class MarshallSpecimenEntity(
    val testId: String,
    val specimenIndex: Int,
    val weightInAir: Double = 0.0,
    val weightInWater: Double = 0.0,
    val weightSSD: Double = 0.0,
    val thicknessMm: Double = 63.5,
    val stabilityRaw: Double = 0.0,
    val flowRaw: Double = 0.0
)

@Serializable
data class MarshallResult(
    val gmb: Double = 0.0,
    val gmm: Double = 0.0,
    val vtm: Double = 0.0,
    val vma: Double = 0.0,
    val vfa: Double = 0.0,
    val bitumenByVolume: Double = 0.0, // Vb
    val gse: Double = 0.0, // Effective Sp. Gr. of Aggregate
    val pba: Double = 0.0, // Absorbed Bitumen %
    val pbe: Double = 0.0, // Effective Bitumen Content %
    val correctedStability: Double = 0.0,
    val stabilityKg: Double = 0.0,
    val flow: Double = 0.0,
    val marshallQuotient: Double = 0.0,
    val isPassingJmf: Boolean = true
)

// =========================================================================
// 🧠 3. Superpave Entities
// =========================================================================

@Entity(tableName = "asphalt_superpave_tests")
@Serializable
data class AsphaltSuperpaveTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    val mixDesignId: String? = null,
    val marshallDesignId: String? = null, // Link to multi-point design
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val gmm: Double = 0.0,
    val nInitial: Int = 8,
    val nDesign: Int = 100,
    val nMax: Int = 160,
    val specimenMassG: Double = 4700.0,
    val measuredGmb: Double = 0.0, // Measured after N-max
    val heights: List<GyratoryPoint> = emptyList(), // Heights per gyration
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "asphalt_gmm_specimens",
    primaryKeys = ["testId", "sampleIndex"],
    foreignKeys = [
        ForeignKey(
            entity = AsphaltSuperpaveTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class AsphaltGmmSpecimen(
    val testId: String,
    val sampleIndex: Int,
    val weightInAir: Double = 0.0,
    val pycWater: Double = 0.0,
    val pycWaterSample: Double = 0.0,
    val gmmCalculated: Double = 0.0
)


// =========================================================================
// 🧪 4. Extraction & Recovery
// =========================================================================

@Entity(tableName = "asphalt_extraction_tests")
@Serializable
data class AsphaltExtractionTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    val mixDesignId: String? = null,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    
    // Method & Weights
    val extractionMethod: String = "Method A (Centrifuge)", // or "Ignition Oven"
    val initialSampleWeight: Double = 0.0, // W1
    val waterWeight: Double = 0.0, // W2
    val dryAggregateWeight: Double = 0.0, // W3 (Recov. Agg)
    val recoveredFinesWeight: Double = 0.0, // W4 (Filler)
    val filterWeight: Double = 0.0, // W3 for Centrifuge
    val calibrationFactor: Double = 0.0, // Cf for Ignition
    
    val useAggregateBasis: Boolean = false,
    val targetPb: Double = 0.0,
    val tolerance: Double = 0.3,
    val bitumenContentCalculated: Double = 0.0,
    
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

// =========================================================================
// 🏟️ 5. Field Control (Core Density)
// =========================================================================

@Entity(tableName = "asphalt_core_density_tests")
@Serializable
data class AsphaltCoreDensityTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val standardDensity: Double = 2.350, // Reference Lab Density (Marshall)
    val layerName: String = "Wearing Course",
    val thicknessDesign: Double = 50.0, // mm
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "asphalt_core_specimens",
    primaryKeys = ["testId", "coreId"],
    foreignKeys = [
        ForeignKey(
            entity = AsphaltCoreDensityTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class CoreSpecimenEntity(
    val testId: String,
    val coreId: Int, // e.g. 1, 2, 3
    val location: String = "",
    val weightInAir: Double = 0.0,
    val weightInWater: Double = 0.0,
    val weightSSD: Double = 0.0,
    val thicknessMm: Double = 0.0
)

// =========================================================================
// 🧴 6. Spray Rate (Tack/Prime Coat)
// =========================================================================

@Entity(tableName = "asphalt_spray_rate_tests")
@Serializable
data class AsphaltSprayRateTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val binderType: String = "Tack Coat (Emulsion)",
    val binderContentPercent: Double = 65.0, // Typical for emulsion
    val targetRate: Double = 0.25, // kg/m2
    val trayLengthCm: Double = 25.0,
    val trayWidthCm: Double = 25.0,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "asphalt_spray_trays",
    primaryKeys = ["testId", "trayId"],
    foreignKeys = [
        ForeignKey(
            entity = AsphaltSprayRateTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class TraySpecimenEntity(
    val testId: String,
    val trayId: Int,
    val position: String = "Center", // Left, Center, Right
    val weightEmpty: Double = 0.0,
    val weightFull: Double = 0.0
)

// =========================================================================
// 📉 7. Extraction Gradation
// =========================================================================

@Entity(tableName = "asphalt_extraction_sieving_tests")
@Serializable
data class AsphaltExtractionSievingTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val extractionTestId: String? = null, // Link to the extraction test
    val mixDesignId: String? = null, // Link to JMF
    val initialDryWeight: Double = 0.0, // Weight from extraction module
    val washingLoss: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "asphalt_extraction_sieve_entries",
    primaryKeys = ["testId", "sieveId"],
    foreignKeys = [
        ForeignKey(
            entity = AsphaltExtractionSievingTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class AsphaltExtractionSieveEntry(
    val testId: String,
    val sieveId: String = UUID.randomUUID().toString(),
    val sieveName: String,
    val sieveSizeMm: Double,
    val retainedWeight: Double = 0.0
)

// =========================================================================
// 🧴 8. TSR (Tensile Strength Ratio) - ASTM D4867
// =========================================================================

@Entity(tableName = "asphalt_tsr_tests")
@Serializable
data class AsphaltTsrTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val mixDesignId: String? = null,
    val initialSaturationPct: Double = 0.0,
    val finalTsrPct: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "asphalt_tsr_specimens",
    primaryKeys = ["testId", "specimenId"],
    foreignKeys = [
        ForeignKey(
            entity = AsphaltTsrTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class AsphaltTsrSpecimen(
    val testId: String,
    val specimenId: Int,
    val subset: String = "Dry", // Dry or Wet
    val weightInAir: Double = 0.0,
    val weightSSD: Double = 0.0,
    val weightInWater: Double = 0.0,
    val thicknessMm: Double = 63.5,
    val diameterMm: Double = 101.6,
    val peakLoadKn: Double = 0.0,
    val itsCalculated: Double = 0.0,
    val saturationPct: Double = 0.0,
    val visualStrippingRating: Double = 0.0 // 0 to 100%
)

@Serializable
data class MarshallTestWithDetails(
    @Embedded val test: AsphaltMarshallTest,
    @Relation(parentColumn = "testId", entityColumn = "testId")
    val specimens: List<MarshallSpecimenEntity>
)

@Serializable
data class MarshallDesignWithDetails(
    @Embedded val design: AsphaltMarshallDesign
)

@Serializable
data class SuperpaveTestWithDetails(
    @Embedded val test: AsphaltSuperpaveTest,
    @Relation(parentColumn = "testId", entityColumn = "testId")
    val gmmSpecimens: List<AsphaltGmmSpecimen>
)

@Serializable
data class ExtractionTestWithDetails(
    @Embedded val test: AsphaltExtractionTest
)

@Serializable
data class CoreDensityTestWithDetails(
    @Embedded val test: AsphaltCoreDensityTest,
    @Relation(parentColumn = "testId", entityColumn = "testId")
    val specimens: List<CoreSpecimenEntity>
)

@Serializable
data class SprayRateTestWithDetails(
    @Embedded val test: AsphaltSprayRateTest,
    @Relation(parentColumn = "testId", entityColumn = "testId")
    val trays: List<TraySpecimenEntity>
)

@Serializable
data class ExtractedSieveTestWithDetails(
    @Embedded val test: AsphaltExtractionSievingTest,
    @Relation(parentColumn = "testId", entityColumn = "testId")
    val sieves: List<AsphaltExtractionSieveEntry>
)

@Serializable
data class TsrTestWithDetails(
    @Embedded val test: AsphaltTsrTest,
    @Relation(parentColumn = "testId", entityColumn = "testId")
    val specimens: List<AsphaltTsrSpecimen>
)

// =========================================================================
// ⚖️ 9. Combined Aggregate Specific Gravity (ASTM C127/C128 Blend)
// =========================================================================

@Entity(tableName = "asphalt_aggregate_blend_tests")
@Serializable
data class AsphaltAggregateBlendTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val combinedGsbOd: Double = 0.0,
    val combinedGsbSsd: Double = 0.0,
    val combinedGsa: Double = 0.0,
    val combinedAbs: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "asphalt_blend_bins",
    primaryKeys = ["testId", "binId"],
    foreignKeys = [
        ForeignKey(
            entity = AsphaltAggregateBlendTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class AggregateBlendBin(
    val testId: String,
    val binId: String = UUID.randomUUID().toString(),
    val binName: String, // e.g. "3/4 inch", "Sand", "Filler"
    val blendPercentage: Double = 0.0,
    val avgGsbOd: Double = 0.0,
    val avgGsbSsd: Double = 0.0,
    val avgGsa: Double = 0.0,
    val avgAbs: Double = 0.0
)

@Entity(
    tableName = "asphalt_blend_trials",
    primaryKeys = ["testId", "binId", "trialIndex"],
    foreignKeys = [
        ForeignKey(
            entity = AsphaltAggregateBlendTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class AggregateBlendTrial(
    val testId: String,
    val binId: String,
    val trialIndex: Int,
    val gsbOd: Double = 0.0,
    val gsbSsd: Double = 0.0,
    val gsa: Double = 0.0,
    val absorption: Double = 0.0
)

@Serializable
data class AggregateBlendWithDetails(
    @Embedded val test: AsphaltAggregateBlendTest,
    @Relation(parentColumn = "testId", entityColumn = "testId")
    val bins: List<AggregateBlendBin>,
    @Relation(parentColumn = "testId", entityColumn = "testId")
    val trials: List<AggregateBlendTrial>
)

@Serializable
data class BatchingAdjustmentResult(
    val binId: String,
    val binName: String,
    val dryWeight: Double,
    val moisturePercent: Double,
    val wetWeight: Double
)

