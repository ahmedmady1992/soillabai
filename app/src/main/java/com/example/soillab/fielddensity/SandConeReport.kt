package com.example.soillab.fielddensity

import com.example.soillab.data.TestInfo

data class SandConeReport(
    val testInfo: TestInfo,
    val calibrationData: SandConeCalibrationData,
    val fieldTestData: SandConeFieldData,
    val result: SandConeResult?
)
