package com.example.soillab.cbr

import androidx.annotation.StringRes
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import kotlinx.serialization.Serializable
import java.util.UUID

// Enhanced TestStandard enum to support multiple international standards
@Serializable
enum class TestStandard(
    val standardStress254: Double, // Load in kN for 2.54mm (0.1")
    val standardStress508: Double, // Load in kN for 5.08mm (0.2")
    val standardPenetrations: List<Double>,
    val defaultSurchargeKg: Double,
    val defaultSoakingDays: Int
) {
    ASTM(13.2, 19.8, listOf(0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 7.5, 10.0, 12.5), 4.54, 4),
    AASHTO(13.2, 19.8, listOf(0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 7.5, 10.0, 12.5), 4.54, 4),
    BS(13.2, 19.8, listOf(0.25, 0.5, 1.0, 1.5, 2.0, 2.5, 4.0, 5.0, 7.5, 10.0), 4.5, 4),
    EN(13.2, 19.8, listOf(0.25, 0.5, 1.0, 1.5, 2.0, 2.5, 4.0, 5.0, 7.5, 10.0), 4.5, 4),
    IS(13.2, 19.8, listOf(0.5, 1.0, 1.5, 2.0, 2.5, 4.0, 5.0, 7.5, 10.0, 12.5), 2.5, 4);

    companion object {
        fun safeValueOf(name: String?): TestStandard {
            return try {
                valueOf(name ?: ASTM.name)
            } catch (_: IllegalArgumentException) {
                ASTM
            }
        }
    }
}

// --- Data Models for Single CBR Test ---

@Entity(
    tableName = "cbr_tests",
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = com.example.soillab.project.Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["cbr_borehole_id"],
            onDelete = androidx.room.ForeignKey.SET_NULL
        )
    ],
    indices = [androidx.room.Index(value = ["cbr_borehole_id"])]
)
@Serializable
data class CbrTest(
    @PrimaryKey val testId: String,
    val userId: String = "",
    @ColumnInfo(name = "cbr_borehole_id")
    val boreholeId: String?,
    @Embedded val testInfo: TestInfo,

    var moistureContent: String = "",
    var dryDensity: String = "",
    var surchargeWeight: String = "4.54",
    var soakingTime: String = "4",
    var provingRingFactor: String = "1.0",
    var testPurpose: TestPurpose = TestPurpose.SUBGRADE,
    var loadUnit: String = LoadUnit.DIAL.name,
    var isSoaked: Boolean = true,
    var initialSwellReading: String = "",
    var finalSwellReading: String = "",
    var swellPercent: Double? = null,
    var finalCbrValue: Double? = null,

    var isApproved: Boolean = false,
    var approvedBy: String? = null,
    var approvalDate: Long? = null,
    var isDraft: Boolean = false,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)


@Entity(tableName = "cbr_data_points", primaryKeys = ["testId", "id"])
@Serializable
data class CbrDataPointEntity(
    val testId: String,
    val id: Int,
    val penetration: Double,
    val dialReading: Double
)

@Entity(tableName = "cbr_results")
@Serializable
data class CbrResult(
    @PrimaryKey val testId: String,
    val loadAt2_5: Double,
    val loadAt5_0: Double,
    val cbrAt2_5: Double,
    val cbrAt5_0: Double,
    val finalCbrValue: Double,
    val isCorrectionApplied: Boolean,
    val correctionOffset: Double = 0.0,
    val needsRetest: Boolean = false,
    val insights: List<String>
)

@Serializable
data class CbrTestWithDetails(
    @Embedded val test: CbrTest,
    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val points: List<CbrDataPointEntity>,
    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: CbrResult?
)

// --- UI-Specific and Logic Data Models ---
data class CbrUiDataPoint(
    val id: Int,
    val penetration: String,
    val load: String
)

data class CBRDataPoint(val penetration: Double, val load: Double)

data class CBRTestParameters(
    val refLoad25: String,
    val refLoad50: String
)


// --- Enums ---

@Serializable
enum class TestPurpose(@StringRes val displayNameResId: Int) {
    SUBGRADE(R.string.purpose_subgrade),
    SUBBASE(R.string.purpose_subbase),
    BASE_COURSE(R.string.purpose_base_course)
}

@Serializable
enum class LoadUnit(@StringRes val displayNameResId: Int) {
    DIAL(R.string.load_unit_dial),
    KN(R.string.load_unit_kn),
    KG(R.string.load_unit_kg),
    N(R.string.load_unit_n),
    LB(R.string.load_unit_lb)
}


// --- Models for Design CBR Test ---

@Entity(
    tableName = "design_cbr_tests",
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = com.example.soillab.project.Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["design_borehole_id"],
            onDelete = androidx.room.ForeignKey.SET_NULL
        )
    ],
    indices = [androidx.room.Index(value = ["design_borehole_id"])]
)
@Serializable
data class DesignCbrTest(
    @PrimaryKey val designTestId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    @ColumnInfo(name = "design_borehole_id")
    val boreholeId: String?,
    @Embedded val testInfo: TestInfo,

    val proctorMDD: Double,
    val targetCompactionPercent: Double,

    val designCbrValue: Double? = null,
    val targetDryDensity: Double? = null,

    val loadUnit: String = LoadUnit.DIAL.name,

    var isApproved: Boolean = false,
    var approvedBy: String? = null,
    var approvalDate: Long? = null,
    var isDraft: Boolean = false,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(tableName = "cbr_specimens")
@Serializable
data class CbrSpecimen(
    @PrimaryKey val specimenId: String = UUID.randomUUID().toString(),
    val designTestId: String,

    val blowCount: Int,
    val moistureContent: Double,
    val achievedDryDensity: Double,

    @Embedded(prefix = "res_") val result: CbrResult
)

@Serializable
data class CbrSpecimenWithPoints(
    @Embedded val specimen: CbrSpecimen,
    @Relation(
        parentColumn = "specimenId",
        entityColumn = "testId"
    )
    val points: List<CbrDataPointEntity>
)

@Serializable
data class DesignCbrTestWithDetails(
    @Embedded val designTest: DesignCbrTest,
    @Relation(
        parentColumn = "designTestId",
        entityColumn = "designTestId",
        entity = CbrSpecimen::class
    )
    val specimens: List<CbrSpecimenWithPoints>
)
