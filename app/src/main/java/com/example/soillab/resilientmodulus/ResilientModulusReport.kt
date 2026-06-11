package com.example.soillab.resilientmodulus

import com.example.soillab.data.TestInfo

data class ResilientModulusReport(
    val testInfo: TestInfo,
    val testType: ModulusTestType,
    val data: List<ModulusTestPoint>,
    val result: ResilientModulusResult?
)
