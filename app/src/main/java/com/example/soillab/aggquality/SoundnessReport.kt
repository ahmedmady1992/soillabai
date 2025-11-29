package com.example.soillab.aggquality

import com.example.soillab.data.TestInfo

data class SoundnessReport(
    val testInfo: TestInfo,
    val data: SoundnessData,
    val result: SoundnessTestResult?
)
