package com.example.soillab.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppScreen(
    val route: String,
    val title: String,
    val icon: ImageVector? = null,
    val isTest: Boolean = false
) {
    // Core Navigation
    BOOT("boot", "Boot Screen"),
    DASHBOARD("dashboard", "Dashboard", Icons.Outlined.Dashboard),
    PROJECT_LIST("project_list", "Projects", Icons.Outlined.Folder),
    PROJECT_DETAILS("project_details", "Project Details"),
    BOREHOLE_DETAILS("borehole_details", "Borehole Details"),
    TEST_HUB("test_hub", "Test Hub", Icons.Outlined.Science),
    REPORTS_HUB("reports_hub", "Reports Hub", Icons.Outlined.Analytics),
    SEARCH("search", "Search", Icons.Outlined.Search),
    SETTINGS("settings", "Settings", Icons.Outlined.Settings),
    TECHNICAL_LIBRARY("technical_library", "Technical Library", Icons.Outlined.MenuBook),
    ADD_SPECIFICATION("add_specification", "Add Specification"),

    // Lab Tests
    SIEVE_ANALYSIS("sieve_analysis", "Sieve Analysis", isTest = true),
    ATTERBERG_LIMITS_TEST("atterberg_limits_test", "Atterberg Limits Test", isTest = true),
    PROCTOR_TEST("proctor_test", "Proctor Test", isTest = true),
    CBR_TEST("cbr_test", "CBR Test", isTest = true),
    FIELD_DENSITY("field_density", "Field Density Test", isTest = true),
    SPECIFIC_GRAVITY("specific_gravity", "Specific Gravity Test", isTest = true),
    AGGREGATE_SG("aggregate_sg", "Aggregate Specific Gravity Test", isTest = true),
    AGGREGATE_UNIT_WEIGHT("aggregate_unit_weight", "Aggregate Unit Weight Test", isTest = true),
    HYDROMETER("hydrometer", "Hydrometer Test", isTest = true),
    UNCONFINED_TEST("unconfined_test", "Unconfined Compressive Strength Test", isTest = true),
    DIRECT_SHEAR("direct_shear", "Direct Shear Test", isTest = true),
    TRIAXIAL_TEST("triaxial_test", "Triaxial Test", isTest = true),
    CONSOLIDATION_TEST("consolidation_test", "Consolidation Test", isTest = true),
    MATERIAL_STRENGTH("material_strength", "Material Strength Test", isTest = true),
    PERMEABILITY("permeability", "Permeability Test", isTest = true),
    CLAY_LUMPS_TEST("clay_lumps_test", "Clay Lumps and Friable Particles Test", isTest = true),
    LA_ABRASION_TEST("la_abrasion_test", "Los Angeles Abrasion Test", isTest = true),
    PARTICLE_SHAPE_TEST("particle_shape_test", "Particle Shape Test", isTest = true),
    SAND_EQUIVALENT_TEST("sand_equivalent_test", "Sand Equivalent Test", isTest = true),
    SOUNDNESS_TEST("soundness_test", "Soundness Test", isTest = true),
    DCP("dcp", "Dynamic Cone Penetrometer Test", isTest = true),
    FWD("fwd", "Falling Weight Deflectometer Test", isTest = true),
    OVERSIZE_CORRECTION("oversize_correction", "Oversize Correction", isTest = true),
    RESILIENT_MODULUS("resilient_modulus", "Resilient Modulus Test", isTest = true),
    RELATIVE_DENSITY("relative_density", "Relative Density of Sands Test", isTest = true)
}
