package com.example.soillab.directshear

import kotlinx.serialization.Serializable

@Serializable
data class DirectShearData(
    var sampleType: String = "Undisturbed",
    var sampleDiameter: String = "63.5",
    var sampleHeight: String = "25.4",
    var specimens: List<DirectShearSpecimenPoint> = emptyList()
)

@Serializable
data class DirectShearSpecimenPoint(
    var specimenNumber: Int = 0,
    var normalStress: String = "",
    var peakShearStress: String = "",
    var residualShearStress: String = ""
) {
    val id: Int get() = specimenNumber
}
