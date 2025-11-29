package com.example.soillab.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object Boot

@Serializable
data object Dashboard

@Serializable
data object ProjectList

@Serializable
data class ProjectDetails(val projectId: String)

@Serializable
data class BoreholeDetails(val boreholeId: String)

@Serializable
data class TestScreen(val boreholeId: String, val reportId: String, val testName: String)

@Serializable
data object AddSpecification

@Serializable
data object ReportsHub

@Serializable
data object Search

@Serializable
data object Settings

@Serializable
data object DeveloperInfo

@Serializable
data object TechnicalLibrary

@Serializable
data object SavedReports
