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
    val boreholeId: String,
    @Embedded val testInfo: TestInfo,

    var moistureContent: String = "",
    var dryDensity: String = "",
    var surchargeWeight: String = "2.27",
    var soakingTime: String = "4",
    var refLoad25: String = "13.34",
    var refLoad50: String = "20.01",
    var provingRingFactor: String = "",
    var testPurpose: TestPurpose = TestPurpose.SUBGRADE,

    var isApproved: Boolean = false,
    var approvedBy: String? = null,
    var approvalDate: Long? = null,
    var selectedStandard: CbrTestStandard? = CbrTestStandard.ASTM,
    var testMode: String? = CbrTestMode.SOAKED.name,
    var swellInitialDial: Double? = null,
    var swellFinalDial: Double? = null,
    var swellPercent: Double? = null,
    var calibrationFactor: Double? = null,
    var provingRingSerial: String? = null
)


@Entity(tableName = "cbr_data_points", primaryKeys = ["testId", "id"])
data class CbrDataPointEntity(
    val testId: String,
    val id: Int,
    val penetration: Double,
    val dialReading: Double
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

// --- UI-Specific Data Models (Not stored in DB) ---
data class CbrUiDataPoint(
    val id: Int,
    val penetration: String,
    val load: String
)

data class CBRDataPoint(val penetration: Double, val load: Double)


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

// --- NEW: Models for Design CBR Test ---

@Entity(tableName = "design_cbr_tests")
data class DesignCbrTest(
    @PrimaryKey val designTestId: String = UUID.randomUUID().toString(),
    // Fix: Rename column to avoid conflict with TestInfo.boreholeId
    @ColumnInfo(name = "design_borehole_id")
    val boreholeId: String,
    @Embedded val testInfo: TestInfo,

    // Proctor and Target values
    val proctorMDD: Double,
    val targetCompactionPercent: Double,

    // Final calculated result
    val designCbrValue: Double? = null,
    val targetDryDensity: Double? = null,

    // Approval info
    var isApproved: Boolean = false,
    var approvedBy: String? = null,
    var approvalDate: Long? = null
)

@Entity(tableName = "cbr_specimens")
data class CbrSpecimen(
    @PrimaryKey val specimenId: String = UUID.randomUUID().toString(),
    val designTestId: String, // Foreign key to DesignCbrTest

    val blowCount: Int,
    val moistureContent: Double,
    val achievedDryDensity: Double,

    // Fix: Use prefix to avoid column name conflicts if CbrResult has common fields (though it's unlikely here, it's safer)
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
