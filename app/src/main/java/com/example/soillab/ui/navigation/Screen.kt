package com.example.soillab.ui.navigation

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument

/**
 * ENUM for Database & Logic (Report Types)
 * يستخدم في قاعدة البيانات والـ ViewModels لتحديد نوع الاختبار بشكل موحد.
 */
enum class AppScreen {
    BOOT,
    DASHBOARD,
    PROJECT_LIST,
    PROJECT_DETAILS,
    BOREHOLE_DETAILS,
    REPORTS_HUB,
    SETTINGS,
    TECHNICAL_LIBRARY,
    SEARCH,

    // Tests Types
    ATTERBERG_LIMITS_TEST,
    SIEVE_ANALYSIS,
    PROCTOR_TEST,
    CBR_TEST,
    FIELD_DENSITY,
    SPECIFIC_GRAVITY,
    AGGREGATE_SG,
    AGGREGATE_UNIT_WEIGHT,
    HYDROMETER,
    UNCONFINED_TEST,
    DIRECT_SHEAR,
    TRIAXIAL_TEST,
    CONSOLIDATION_TEST,
    MATERIAL_STRENGTH,
    PERMEABILITY,
    CLAY_LUMPS_TEST,
    LA_ABRASION_TEST,
    PARTICLE_SHAPE_TEST,
    SAND_EQUIVALENT_TEST,
    SOUNDNESS_TEST,
    DCP,
    FWD,
    OVERSIZE_CORRECTION,
    RESILIENT_MODULUS,
    RELATIVE_DENSITY
}

/**
 * Sealed Class for Navigation Routes
 * يستخدم في NavHost لتعريف مسارات التنقل والمعاملات (Arguments).
 */
sealed class Screen(val route: String) {
    object Boot : Screen("boot")
    object Dashboard : Screen("dashboard")
    object ProjectList : Screen("project_list")
    object ReportsHub : Screen("reports_hub")
    object Settings : Screen("settings")
    object TechLibrary : Screen("tech_library")
    object Search : Screen("search")

    // الشاشة الجديدة لإعدادات التقارير
    object ReportSettings : Screen("report_settings")

    object ProjectDetails : Screen("project_details/{projectId}") {
        val arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        fun createRoute(projectId: String) = "project_details/$projectId"
    }

    object BoreholeDetails : Screen("borehole_details/{boreholeId}") {
        val arguments = listOf(navArgument("boreholeId") { type = NavType.StringType })
        fun createRoute(boreholeId: String) = "borehole_details/$boreholeId"
    }

    // اختبار التدرج الحبيبي (يحتوي على معامل إضافي لنوع العينة)
    object SieveAnalysis : Screen("sieve_analysis/{boreholeId}/{reportId}/{sampleType}") {
        val arguments = listOf(
            navArgument("boreholeId") { type = NavType.StringType },
            navArgument("reportId") { type = NavType.StringType },
            navArgument("sampleType") { type = NavType.StringType; defaultValue = "SOIL" }
        )
        fun createRoute(boreholeId: String, reportId: String, sampleType: String = "SOIL") =
            "sieve_analysis/$boreholeId/$reportId/$sampleType"
    }

    // اختبار الوزن النوعي (يحتوي على معامل إضافي لنوع الاختبار)
    object SpecificGravity : Screen("specific_gravity/{boreholeId}/{reportId}/{gsType}") {
        val arguments = listOf(
            navArgument("boreholeId") { type = NavType.StringType },
            navArgument("reportId") { type = NavType.StringType },
            navArgument("gsType") { type = NavType.StringType; defaultValue = "FINE_SOIL" }
        )
        fun createRoute(boreholeId: String, reportId: String, gsType: String = "FINE_SOIL") =
            "specific_gravity/$boreholeId/$reportId/$gsType"
    }

    // تجميع شاشات الاختبارات القياسية التي تأخذ فقط ID الجسّة والتقرير
    sealed class TestScreen(route: String) : Screen(route) {
        // قائمة المعاملات المشتركة لجميع هذه الاختبارات
        val arguments = listOf(
            navArgument("boreholeId") { type = NavType.StringType },
            navArgument("reportId") { type = NavType.StringType }
        )

        fun createRoute(boreholeId: String, reportId: String) =
            route.replace("{boreholeId}", boreholeId).replace("{reportId}", reportId)

        object Atterberg : TestScreen("atterberg/{boreholeId}/{reportId}")
        object CBR : TestScreen("cbr/{boreholeId}/{reportId}")
        object Proctor : TestScreen("proctor/{boreholeId}/{reportId}")
        object SandCone : TestScreen("sand_cone/{boreholeId}/{reportId}")
        object Hydrometer : TestScreen("hydrometer/{boreholeId}/{reportId}")
        object Permeability : TestScreen("permeability/{boreholeId}/{reportId}")
        object DCP : TestScreen("dcp/{boreholeId}/{reportId}")
        object MaterialStrength : TestScreen("material_strength/{boreholeId}/{reportId}")
        object FWD : TestScreen("fwd/{boreholeId}/{reportId}")
        object AggregateSG : TestScreen("aggregate_sg/{boreholeId}/{reportId}")
        object UnitWeight : TestScreen("unit_weight/{boreholeId}/{reportId}")
        object DirectShear : TestScreen("direct_shear/{boreholeId}/{reportId}")
        object Consolidation : TestScreen("consolidation/{boreholeId}/{reportId}")
        object Unconfined : TestScreen("unconfined/{boreholeId}/{reportId}")
        object Triaxial : TestScreen("triaxial/{boreholeId}/{reportId}")
        object ResilientModulus : TestScreen("resilient_modulus/{boreholeId}/{reportId}")
        object OversizeCorrection : TestScreen("oversize_correction/{boreholeId}/{reportId}")
        object LAAbrasion : TestScreen("la_abrasion/{boreholeId}/{reportId}")
        object ParticleShape : TestScreen("particle_shape/{boreholeId}/{reportId}")
        object Soundness : TestScreen("soundness/{boreholeId}/{reportId}")
        object ClayLumps : TestScreen("clay_lumps/{boreholeId}/{reportId}")
        object SandEquivalent : TestScreen("sand_equivalent/{boreholeId}/{reportId}")
    }
}