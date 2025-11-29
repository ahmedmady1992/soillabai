package com.example.soillab.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object Boot

@Serializable
object Dashboard

@Serializable
object ProjectList

@Serializable
data class ProjectDetails(val projectId: String)

@Serializable
data class BoreholeDetails(val boreholeId: String)

@Serializable
data class TestScreen(val boreholeId: String, val reportId: String, val testName: String)

@Serializable
object AddSpecification

@Serializable
object ReportsHub

@Serializable
object Search

@Serializable
object Settings

@Serializable
object DeveloperInfo

@Serializable
object TechnicalLibrary

@Serializable
object SavedReports
