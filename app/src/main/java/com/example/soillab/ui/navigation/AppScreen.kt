package com.example.soillab.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppScreen(
    val route: String,
    val title: String,
    val icon: ImageVector? = null,
    val isTest: Boolean = false,
    val standard: String = ""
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
    DEVELOPER_INFO("developer_info", "Developer Info", Icons.Outlined.Info),
    TECHNICAL_LIBRARY("technical_library", "Technical Library", Icons.Outlined.MenuBook),
    SAVED_REPORTS("saved_reports", "Saved Reports", Icons.Outlined.Description),
    ADD_SPECIFICATION("add_specification", "Add Specification"),

    // Lab Tests with Standards
    PROCTOR_TEST("proctor_test", "Proctor Test", isTest = true, standard = "ASTM D1557/D698"),
    CBR_TEST("cbr_test", "CBR Test", isTest = true, standard = "ASTM D1883"),
    SIEVE_ANALYSIS("sieve_analysis", "Sieve Analysis", isTest = true, standard = "ASTM D6913/C136"),
    ATTERBERG_LIMITS_TEST("atterberg_limits_test", "Atterberg Limits Test", isTest = true, standard = "ASTM D4318"),
    FIELD_DENSITY("field_density", "Field Density Test", isTest = true, standard = "ASTM D1556"),
    SPECIFIC_GRAVITY("specific_gravity", "Specific Gravity Test", isTest = true, standard = "ASTM D854"),
    LA_ABRASION_TEST("la_abrasion_test", "Los Angeles Abrasion Test", isTest = true, standard = "ASTM C131"),
    SAND_EQUIVALENT_TEST("sand_equivalent_test", "Sand Equivalent Test", isTest = true, standard = "ASTM D2419"),
    SOUNDNESS_TEST("soundness_test", "Soundness Test", isTest = true, standard = "ASTM C88"),
    PARTICLE_SHAPE_TEST("particle_shape_test", "Particle Shape Test", isTest = true, standard = "ASTM D4791"),
    AGGREGATE_SG("aggregate_sg", "Aggregate Specific Gravity Test", isTest = true, standard = "ASTM C127/C128"),
    AGGREGATE_UNIT_WEIGHT("aggregate_unit_weight", "Aggregate Unit Weight Test", isTest = true, standard = "ASTM C29"),
    DCP("dcp", "Dynamic Cone Penetrometer Test", isTest = true, standard = "ASTM D6951"),
    UNCONFINED_TEST("unconfined_test", "Unconfined Compressive Strength Test", isTest = true, standard = "ASTM D2166"),
    DIRECT_SHEAR("direct_shear", "Direct Shear Test", isTest = true, standard = "ASTM D3080"),
    TRIAXIAL_TEST("triaxial_test", "Triaxial Test", isTest = true, standard = "ASTM D2850/D4767"),
    CONSOLIDATION_TEST("consolidation_test", "Consolidation Test", isTest = true, standard = "ASTM D2435"),
    HYDROMETER("hydrometer", "Hydrometer Test", isTest = true, standard = "ASTM D7928"),
    PERMEABILITY("permeability", "Permeability Test", isTest = true, standard = "ASTM D2434/D5084"),
    CLAY_LUMPS_TEST("clay_lumps_test", "Clay Lumps and Friable Particles Test", isTest = true, standard = "ASTM C142"),
    FWD("fwd", "Falling Weight Deflectometer Test", isTest = false, standard = "ASTM D4694"),
    MATERIAL_STRENGTH("material_strength", "Material Strength Test", isTest = false, standard = "Standard Specs"),
    OVERSIZE_CORRECTION("oversize_correction", "Oversize Correction", isTest = true, standard = "ASTM D4718"),
    RESILIENT_MODULUS("resilient_modulus", "Resilient Modulus Test", isTest = true, standard = "AASHTO T307"),
    RELATIVE_DENSITY("relative_density", "Relative Density of Sands Test", isTest = true, standard = "ASTM D4253/D4254")
}
