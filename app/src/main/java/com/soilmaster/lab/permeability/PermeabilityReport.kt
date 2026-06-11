package com.soilmaster.lab.permeability

import com.soilmaster.lab.data.TestInfo

data class PermeabilityReport(
    val testInfo: TestInfo,
    val testType: PermeabilityTestType,
    val data: PermeabilityData,
    val result: PermeabilityResult
)
