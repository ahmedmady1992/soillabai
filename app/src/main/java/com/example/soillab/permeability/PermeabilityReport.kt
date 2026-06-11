package com.example.soillab.permeability

import com.example.soillab.data.TestInfo

data class PermeabilityReport(
    val testInfo: TestInfo,
    val testType: PermeabilityTestType,
    val data: PermeabilityData,
    val result: PermeabilityResult
)
