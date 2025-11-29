package com.example.soillab.triaxial

import kotlinx.serialization.Serializable

@Serializable
data class TriaxialTestData(
    val specimens: List<TriaxialSpecimenPoint> = emptyList()
)