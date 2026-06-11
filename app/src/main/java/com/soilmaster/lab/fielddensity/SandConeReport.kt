package com.soilmaster.lab.fielddensity

import com.soilmaster.lab.data.TestInfo

data class SandConeReport(
    val testInfo: TestInfo,
    val calibrationData: SandConeCalibrationData,
    val fieldTestData: SandConeFieldData,
    val result: SandConeResult?
)
