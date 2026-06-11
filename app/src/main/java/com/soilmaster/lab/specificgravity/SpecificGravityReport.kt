package com.soilmaster.lab.specificgravity

import com.soilmaster.lab.data.*

data class SpecificGravityReport(
    val testInfo: TestInfo,
    val testType: GsTestType,
    val trials: List<GsFineSoilData>,
    val coarseSoilData: GsCoarseSoilData,
    val result: GsResult
)
