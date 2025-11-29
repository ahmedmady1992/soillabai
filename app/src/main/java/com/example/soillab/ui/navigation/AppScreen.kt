package com.example.soillab.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Science
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppScreen(
    val route: String,
    val title: String,
    val icon: ImageVector? = null,
    val isTest: Boolean = false
) {
    // Core Navigation
    DASHBOARD("dashboard", "Dashboard", Icons.Outlined.Dashboard),
    PROJECTS("projects", "Projects", Icons.Outlined.Folder),
    PROJECT_DETAIL("project_detail", "Project Detail"),
    TEST_HUB("test_hub", "Test Hub", Icons.Outlined.Science),
    REPORTS_HUB("reports_hub", "Reports Hub", Icons.Outlined.Analytics),


    // Lab Tests
    SIEVE_ANALYSIS("sieve_analysis", "Sieve Analysis", isTest = true),
    ATTERBERG_LIMITS("atterberg_limits", "Atterberg Limits", isTest = true),
    PROCTOR_TEST("proctor_test", "Proctor Test", isTest = true),
    CBR_TEST("cbr_test", "CBR Test", isTest = true),
    SPECIFIC_GRAVITY("specific_gravity", "Specific Gravity", isTest = true),
    CONSOLIDATION_TEST("consolidation_test", "Consolidation Test", isTest = true),

    // Add other test screens here...
}
