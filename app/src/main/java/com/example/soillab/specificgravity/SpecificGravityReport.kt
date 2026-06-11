package com.example.soillab.specificgravity

import com.example.soillab.data.*

data class SpecificGravityReport(
    val testInfo: TestInfo,
    val testType: GsTestType,
    val trials: List<GsFineSoilData>,
    val coarseSoilData: GsCoarseSoilData,
    val result: GsResult
)
