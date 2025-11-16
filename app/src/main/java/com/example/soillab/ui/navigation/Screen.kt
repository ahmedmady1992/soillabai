package com.example.soillab.ui.navigation

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument

/**
 * تعريف مركزي لجميع شاشات التطبيق لضمان Type-Safe Navigation.
 */
sealed class Screen(val route: String, val arguments: List<NamedNavArgument> = emptyList()) {

    // الشاشات الأساسية
    object Boot : Screen("boot")
    object Dashboard : Screen("dashboard")
    object ProjectList : Screen("projectList")
    object Settings : Screen("settings")
    object ReportsHub : Screen("reportsHub")
    object Search : Screen("search")
    object TechLibrary : Screen("techLibrary")

    // شاشات تفاصيل المشروع والجسات
    object ProjectDetails : Screen(
        route = "projectDetails/{projectId}",
        arguments = listOf(navArgument("projectId") { type = NavType.StringType })
    ) {
        fun createRoute(projectId: String) = "projectDetails/$projectId"
    }

    object BoreholeDetails : Screen(
        route = "boreholeDetails/{boreholeId}",
        arguments = listOf(navArgument("boreholeId") { type = NavType.StringType })
    ) {
        fun createRoute(boreholeId: String) = "boreholeDetails/$boreholeId"
    }

    // شاشات الاختبارات (مع وسائط مشتركة)
    sealed class TestScreen(routeBase: String) : Screen(
        route = "$routeBase/{boreholeId}/{reportId}",
        arguments = listOf(
            navArgument("boreholeId") { type = NavType.StringType },
            navArgument("reportId") { type = NavType.StringType }
        )
    ) {
        fun createRoute(boreholeId: String, reportId: String) =
            route.replace("{boreholeId}", boreholeId).replace("{reportId}", reportId)

        // تعريف كائنات لكل اختبار
        object Atterberg : TestScreen("atterbergScreen")
        object CBR : TestScreen("cbrScreen")
        object Proctor : TestScreen("proctorScreen")
        object SandCone : TestScreen("sandConeScreen")
        object ResilientModulus : TestScreen("resilientModulusScreen")
        object OversizeCorrection : TestScreen("oversizeCorrectionScreen")
        object DirectShear : TestScreen("directShearScreen")
        object Unconfined : TestScreen("unconfinedScreen")
        object Triaxial : TestScreen("triaxialScreen")
        object Consolidation : TestScreen("consolidationScreen")
        object Hydrometer : TestScreen("hydrometerScreen")
        object Permeability : TestScreen("permeabilityScreen")
        object DCP : TestScreen("dcpScreen")
        object MaterialStrength : TestScreen("strengthScreen")
        object FWD : TestScreen("fwdScreen")
        object AggregateSG : TestScreen("aggregateSgScreen")
        object UnitWeight : TestScreen("unitWeightScreen")

        // شاشات جودة الركام
        object LAAbrasion : TestScreen("laAbrasionScreen")
        object ParticleShape : TestScreen("particleShapeScreen")
        object Soundness : TestScreen("soundnessScreen")
        object ClayLumps : TestScreen("clayLumpsScreen")
        object SandEquivalent : TestScreen("sandEquivalentScreen")
    }

    // شاشات اختبارات لها وسائط إضافية (Query Params)
    object SieveAnalysis : Screen(
        route = "sieveScreen/{boreholeId}/{reportId}?sampleType={sampleType}",
        arguments = listOf(
            navArgument("boreholeId") { type = NavType.StringType },
            navArgument("reportId") { type = NavType.StringType },
            navArgument("sampleType") { type = NavType.StringType; nullable = true }
        )
    ) {
        fun createRoute(boreholeId: String, reportId: String, sampleType: String = "SOIL") =
            "sieveScreen/$boreholeId/$reportId?sampleType=$sampleType"
    }

    object SpecificGravity : Screen(
        route = "specificGravityScreen/{boreholeId}/{reportId}?gsType={gsType}",
        arguments = listOf(
            navArgument("boreholeId") { type = NavType.StringType },
            navArgument("reportId") { type = NavType.StringType },
            navArgument("gsType") { type = NavType.StringType; nullable = true }
        )
    ) {
        fun createRoute(boreholeId: String, reportId: String, gsType: String = "FINE_SOIL") =
            "specificGravityScreen/$boreholeId/$reportId?gsType=$gsType"
    }
}

/**
 * Enum used in Dashboard Grid to identify tests.
 * 🟢 هذا هو التعريف الذي يحل مشكلة Unresolved reference
 */
enum class AppScreen {
    ATTERBERG_LIMITS_TEST,
    SIEVE_ANALYSIS,
    CBR_TEST,
    PROCTOR_TEST,
    SPECIFIC_GRAVITY,
    FIELD_DENSITY,
    LA_ABRASION_TEST,
    PARTICLE_SHAPE_TEST,
    SOUNDNESS_TEST,
    CLAY_LUMPS_TEST,
    SAND_EQUIVALENT_TEST,
    RESILIENT_MODULUS,
    OVERSIZE_CORRECTION,
    DIRECT_SHEAR,
    UNCONFINED_TEST,
    TRIAXIAL_TEST,
    CONSOLIDATION_TEST,
    HYDROMETER,
    PERMEABILITY,
    DCP,
    MATERIAL_STRENGTH,
    FWD,
    AGGREGATE_SG,
    AGGREGATE_UNIT_WEIGHT,
    RELATIVE_DENSITY // Placeholder
}