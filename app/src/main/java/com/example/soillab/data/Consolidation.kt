package com.example.soillab.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.soillab.consolidation.ConsolidationData
import com.example.soillab.consolidation.ConsolidationResult
import com.example.soillab.project.Borehole


@Entity(tableName = "consolidation_reports")
data class ConsolidationTestReport(
    @PrimaryKey
    val id: String,
    val boreholeId: String = "",
    @Embedded(prefix = "test_info_")
    val testInfo: TestInfo = TestInfo(),
    @Embedded(prefix = "data_")
    val data: ConsolidationData = ConsolidationData(),
    @Embedded(prefix = "result_")
    val result: ConsolidationResult? = null,

    // This field is not stored in the database
    @Transient
    val selectedBorehole: Borehole? = null
)