package com.example.soillab.aggregate

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo

// 🟢 تعريف الـ Enum بالاسم الصحيح المستخدم في ViewModel
enum class AggregateSgTestType {
    COARSE, // ASTM C127
    FINE    // ASTM C128
}

// --- Data Classes للحسابات والتقارير ---

data class AggregateSgData(
    // Coarse Inputs
    val coarseDryMass: String = "",
    val coarseSsdMass: String = "",
    val coarseSubmergedMass: String = "",

    // Fine Inputs
    val fineDryMass: String = "",
    val pycnometerWaterMass: String = "",
    val pycnometerSampleWaterMass: String = "",
    val fineSsdMass: String = ""
)

data class AggregateSgResult(
    val bulkDryGs: Double,
    val bulkSsdGs: Double,
    val apparentGs: Double,
    val absorption: Double
)

// --- كيان قاعدة البيانات (Aggregate SG) ---
@Entity(tableName = "aggregate_sg_reports")
data class AggregateSgReport(
    @PrimaryKey val id: String = "",
    val boreholeId: String = "",
    val boreholeNo: String = "", // حقل إضافي للتوافق السريع
    val sampleNo: String = "",
    val sampleDescription: String = "",
    val testDate: String = "",
    val testedBy: String = "",
    val checkedBy: String = "",

    val testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    val data: AggregateSgData = AggregateSgData(),
    val result: AggregateSgResult? = null
) {
    // خاصية مساعدة لتحويل البيانات المسطحة إلى كائن TestInfo
    val testInfo: TestInfo
        get() = TestInfo(
            boreholeNo = boreholeNo,
            sampleNo = sampleNo,
            sampleDescription = sampleDescription,
            testDate = testDate,
            testedBy = testedBy,
            checkedBy = checkedBy
        )
}

// --- Unit Weight Models ---

data class UnitWeightData(
    val measureMass: String = "",
    val measurePlusAggMass: String = "",
    val measureVolume: String = "",
    val bulkDrySpecificGravity: String = ""
)

data class UnitWeightResult(
    val unitWeight: Double, // kg/m3
    val voidsPercent: Double?
)

@Entity(tableName = "unit_weight_reports")
data class UnitWeightReport(
    @PrimaryKey val id: String = "",
    val boreholeId: String = "",
    val boreholeNo: String = "",
    val sampleNo: String = "",
    val sampleDescription: String = "",
    val testDate: String = "",
    val testedBy: String = "",
    val checkedBy: String = "",

    val data: UnitWeightData = UnitWeightData(),
    val result: UnitWeightResult? = null
) {
    val testInfo: TestInfo
        get() = TestInfo(
            boreholeNo = boreholeNo,
            sampleNo = sampleNo,
            sampleDescription = sampleDescription,
            testDate = testDate,
            testedBy = testedBy,
            checkedBy = checkedBy
        )
}