package com.soilmaster.lab.aggquality

import com.soilmaster.lab.data.TestInfo

data class SoundnessReport(
    val testInfo: TestInfo,
    val data: SoundnessData,
    val result: SoundnessTestResult?
)
