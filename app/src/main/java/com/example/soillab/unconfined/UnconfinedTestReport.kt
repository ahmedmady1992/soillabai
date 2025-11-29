package com.example.soillab.unconfined

import com.example.soillab.data.TestInfo

data class UnconfinedTestReport(
    val testInfo: TestInfo,
    val data: UnconfinedTestData,
    val result: UnconfinedTestResult?
)
