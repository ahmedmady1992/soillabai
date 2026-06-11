package com.example.soillab.fwd

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class FwdSensorReading(
    val id: String = UUID.randomUUID().toString(),
    var offsetMm: String = "0",
    var deflectionMicrons: String = ""
)
