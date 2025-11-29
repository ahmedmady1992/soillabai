package com.example.soillab.triaxial

import kotlinx.serialization.Serializable

@Serializable
data class TriaxialTestData(
    var sampleDiameter: String = "71",
    var sampleHeight: String = "140",
    var specimens: List<TriaxialSpecimenPoint> = listOf(
        TriaxialSpecimenPoint(id = 1),
        TriaxialSpecimenPoint(id = 2),
        TriaxialSpecimenPoint(id = 3)
    )
)