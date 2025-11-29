package com.example.soillab.cbr

import androidx.annotation.StringRes
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import java.util.UUID

// --- Data Models for Single CBR Test ---

@Entity(tableName = "cbr_tests")
data class CbrTest(
    @PrimaryKey val testId: String,
    @ColumnInfo(name = "cbr_borehole_id")
    val boreholeId: String?,
    @Embedded val testInfo: TestInfo,

    var moistureContent: String = "",
    var dryDensity: String = "",
    var surchargeWeight: String = "2.27",
    var soakingTime: String = "4",
    var provingRingFactor: String = "",
    var testPurpose: TestPurpose = TestPurpose.SUBGRADE,
    var loadUnit: String = LoadUnit.DIAL.name, // Added Load Unit
    var isSoaked: Boolean = true,
    var initialSwellReading: String = "",
    var finalSwellReading: String = "",
    var swellPercent: Double? = null,
    var finalCbrValue: Double? = null,


    var isApproved: Boolean = false,
    var approvedBy: String? = null,
    var approvalDate: Long? = null,
    var isDraft: Boolean = false
)


@Entity(tableName = "cbr_data_points", primaryKeys = ["testId", "id"])
data class CbrDataPointEntity(
    val testId: String,
    val id: Int,
    val penetration: Double,
    val dialReading: Double // This field stores the raw entered load/dial value
)

@Entity(tableName = "cbr_results")
data class CbrResult(
    @PrimaryKey val testId: String,
    val loadAt2_5: Double,
    val loadAt5_0: Double,
    val cbrAt2_5: Double,
    val cbrAt5_0: Double,
    val finalCbrValue: Double,
    val isCorrectionApplied: Boolean,
    val insights: List<String>
)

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

// --- UI-Specific and Logic Data Models (Not stored in DB) ---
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

enum class TestPurpose(@StringRes val displayNameResId: Int) {
    SUBGRADE(R.string.purpose_subgrade),
    SUBBASE(R.string.purpose_subbase),
    BASE_COURSE(R.string.purpose_base_course)
}

enum class CbrTestStandard(@StringRes val displayNameResId: Int) {
    ASTM(R.string.cbr_standard_astm),
    AASHTO(R.string.cbr_standard_aashto)
}

enum class CbrTestMode {
    SOAKED, UNSOAKED
}

// Added LoadUnit Enum
enum class LoadUnit(@StringRes val displayNameResId: Int) {
    DIAL(R.string.load_unit_dial),
    KN(R.string.load_unit_kn),
    KG(R.string.load_unit_kg),
    N(R.string.load_unit_n),
    LB(R.string.load_unit_lb)
}


// --- NEW: Models for Design CBR Test ---

@Entity(tableName = "design_cbr_tests")
data class DesignCbrTest(
    @PrimaryKey val designTestId: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "design_borehole_id")
    val boreholeId: String?,
    @Embedded val testInfo: TestInfo,

    // Proctor and Target values
    val proctorMDD: Double,
    val targetCompactionPercent: Double,

    // Final calculated result
    val designCbrValue: Double? = null,
    val targetDryDensity: Double? = null,

    // Added Load Unit
    val loadUnit: String = LoadUnit.DIAL.name,

    // Approval info
    var isApproved: Boolean = false,
    var approvedBy: String? = null,
    var approvalDate: Long? = null,
    var isDraft: Boolean = false
)

@Entity(tableName = "cbr_specimens")
data class CbrSpecimen(
    @PrimaryKey val specimenId: String = UUID.randomUUID().toString(),
    val designTestId: String, // Foreign key to DesignCbrTest

    val blowCount: Int,
    val moistureContent: Double,
    val achievedDryDensity: Double,

    @Embedded(prefix = "res_") val result: CbrResult
)

// Relation to pull all data for a single specimen
data class CbrSpecimenWithPoints(
    @Embedded val specimen: CbrSpecimen,
    @Relation(
        parentColumn = "specimenId",
        entityColumn = "testId" // Re-using testId field in CbrDataPointEntity as specimenId
    )
    val points: List<CbrDataPointEntity>
)

// Top-level relation to pull the entire Design CBR test
data class DesignCbrTestWithDetails(
    @Embedded val designTest: DesignCbrTest,
    @Relation(
        parentColumn = "designTestId",
        entityColumn = "designTestId",
        entity = CbrSpecimen::class
    )
    val specimens: List<CbrSpecimenWithPoints>
)
