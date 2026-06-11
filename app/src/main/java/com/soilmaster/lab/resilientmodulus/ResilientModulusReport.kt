package com.soilmaster.lab.resilientmodulus

import com.soilmaster.lab.data.TestInfo

data class ResilientModulusReport(
    val testInfo: TestInfo,
    val testType: ModulusTestType,
    val data: List<ModulusTestPoint>,
    val result: ResilientModulusResult?
)
