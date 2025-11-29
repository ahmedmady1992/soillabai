package com.example.soillab.triaxial

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo

@Entity(tableName = "triaxial_reports")
data class TriaxialTestReport(
    @PrimaryKey
    val id: String,
    val boreholeId: String,
    @Embedded
    val testInfo: TestInfo,
    val data: TriaxialTestData,
    val result: TriaxialTestResult?
)