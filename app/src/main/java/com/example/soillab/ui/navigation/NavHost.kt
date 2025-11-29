package com.example.soillab.ui.navigation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navOptions
import com.example.soillab.aggregate.AggregateSgScreen
import com.example.soillab.aggregate.UnitWeightScreen
import com.example.soillab.aggquality.*
import com.example.soillab.cbr.CBRTestScreenImproved
import com.example.soillab.consolidation.ConsolidationScreen
import com.example.soillab.correction.OversizeCorrectionScreen
import com.example.soillab.dcp.DcpScreen
import com.example.soillab.directshear.DirectShearScreen
import com.example.soillab.fielddensity.SandConeScreen
import com.example.soillab.fwd.FwdScreen
import com.example.soillab.hydrometer.HydrometerScreen
import com.example.soillab.liquidlimittest.AtterbergLimitsScreenImproved
import com.example.soillab.permeability.PermeabilityScreen
import com.example.soillab.proctor.ProctorScreenImproved
import com.example.soillab.project.BoreholeDetailsScreen
import com.example.soillab.project.ProjectDetailsScreen
import com.example.soillab.project.ProjectListScreen
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.relativesandtest.RelativeSandScreen
import com.example.soillab.reports.ReportsHubScreen
import com.example.soillab.reports.settings.ReportSettingsScreen
import com.example.soillab.resilientmodulus.ResilientScreen
import com.example.soillab.search.SearchScreen
import com.example.soillab.sieveanalysis.AddSpecificationScreen
import com.example.soillab.sieveanalysis.SieveAnalysisScreenImproved
import com.example.soillab.specificgravity.SpecificGravityScreen
import com.example.soillab.strength.MaterialStrengthScreen
import com.example.soillab.triaxial.TriaxialScreen
import com.example.soillab.ui.BootScreen
import com.example.soillab.ui.DashboardScreen
import com.example.soillab.ui.TechnicalLibraryScreen
import com.example.soillab.unconfined.UnconfinedScreen

@Composable
fun AppNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = AppScreen.BOOT.name,
        modifier = modifier
    ) {
        composable(AppScreen.BOOT.name) {
            BootScreen(onTimeout = {
                navController.navigate(AppScreen.DASHBOARD.name, navOptions {
                    popUpTo(AppScreen.BOOT.name) { inclusive = true }
                })
            })
        }

        composable(AppScreen.DASHBOARD.name) {
            val projectViewModel: ProjectViewModel = hiltViewModel()

            DashboardScreen(
                projectViewModel = projectViewModel,
                onNavigateToProjectList = { navController.navigate(AppScreen.PROJECT_LIST.name) },
                onNavigateToBorehole = { boreholeId, _ -> navController.navigate("${AppScreen.BOREHOLE_DETAILS.name}/$boreholeId") },
                onNavigateToSearch = { navController.navigate(AppScreen.SEARCH.name) },
                onNavigateToSettings = { navController.navigate(AppScreen.SETTINGS.name) },

                // 🟢 (هام) تفعيل التنقل عند الضغط على أيقونات الاختبارات في الشبكة
                onTestClick = { routeString ->
                    try {
                        // نحاول تحويل النص إلى Enum للتأكد من صحته
                        val screen = AppScreen.valueOf(routeString)
                        // ننتقل للاختبار بوضع "جديد" لأننا قادمون من لوحة التحكم
                        navController.navigate("${screen.name}/new/new")
                    } catch (_ : Exception) {
                        Log.e("NavHost", "Unknown test route: $routeString")
                    }
                },

                // روابط الاختصارات المباشرة (للتوافق مع الأزرار العائمة إن وجدت)
                onHydrometerClick = { navController.navigate("${AppScreen.HYDROMETER.name}/new/new") },
                onPermeabilityClick = { navController.navigate("${AppScreen.PERMEABILITY.name}/new/new") },
                onDcpClick = { navController.navigate("${AppScreen.DCP.name}/new/new") },
                onMaterialStrengthClick = { navController.navigate("${AppScreen.MATERIAL_STRENGTH.name}/new/new") },
                onFwdClick = { navController.navigate("${AppScreen.FWD.name}/new/new") },
                onAggregateSgClick = { navController.navigate("${AppScreen.AGGREGATE_SG.name}/new/new") },
                onUnitWeightClick = { navController.navigate("${AppScreen.AGGREGATE_UNIT_WEIGHT.name}/new/new") }
            )
        }

        composable(AppScreen.PROJECT_LIST.name) {
            ProjectListScreen(
                viewModel = hiltViewModel(),
                onNavigateToProject = { projectId -> navController.navigate("${AppScreen.PROJECT_DETAILS.name}/$projectId") }
            )
        }

        composable(
            route = "${AppScreen.PROJECT_DETAILS.name}/{projectId}",
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { _ ->
            ProjectDetailsScreen(
                viewModel = hiltViewModel(),
                onNavigateToBorehole = { boreholeId -> navController.navigate("${AppScreen.BOREHOLE_DETAILS.name}/$boreholeId") },
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(
            route = "${AppScreen.BOREHOLE_DETAILS.name}/{boreholeId}",
            arguments = listOf(navArgument("boreholeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val boreholeId = backStackEntry.arguments?.getString("boreholeId") ?: ""
            BoreholeDetailsScreen(
                viewModel = hiltViewModel(),
                boreholeId = boreholeId,
                onNavigateToTest = { screen, reportId ->
                    val rId = reportId.ifBlank { "new" }
                    navController.navigate("${screen.name}/$boreholeId/$rId")
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        // --- Test Screens ---
        fun testRoute(screen: AppScreen) = "${screen.name}/{boreholeId}/{reportId}"
        val testArgs = listOf(
            navArgument("boreholeId") { type = NavType.StringType },
            navArgument("reportId") { type = NavType.StringType }
        )

        composable(testRoute(AppScreen.SIEVE_ANALYSIS), testArgs) {
            SieveAnalysisScreenImproved(
                onNavigateBack = { navController.navigateUp() },
                onNavigateToSettings = { navController.navigate(AppScreen.SETTINGS.name) },
                onNavigateToAddSpec = { navController.navigate(AppScreen.ADD_SPECIFICATION.name) }
            )
        }

        composable(testRoute(AppScreen.ATTERBERG_LIMITS_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            AtterbergLimitsScreenImproved(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.PROCTOR_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            ProctorScreenImproved(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.CBR_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            CBRTestScreenImproved(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.FIELD_DENSITY), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            SandConeScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.SPECIFIC_GRAVITY), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            SpecificGravityScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.AGGREGATE_SG), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            AggregateSgScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.AGGREGATE_UNIT_WEIGHT), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            UnitWeightScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.HYDROMETER), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            HydrometerScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.PERMEABILITY), testArgs) {
            PermeabilityScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.DCP), testArgs) {
            DcpScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.FWD), testArgs) {
            FwdScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.MATERIAL_STRENGTH), testArgs) {
            MaterialStrengthScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.DIRECT_SHEAR), testArgs) {
            DirectShearScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),

                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.TRIAXIAL_TEST), testArgs) {
            TriaxialScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.UNCONFINED_TEST), testArgs) {
            UnconfinedScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.CONSOLIDATION_TEST), testArgs) {
            ConsolidationScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.RESILIENT_MODULUS), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            ResilientScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.OVERSIZE_CORRECTION), testArgs) {
            OversizeCorrectionScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.LA_ABRASION_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            LAAbrasionScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.PARTICLE_SHAPE_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            ParticleShapeScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.SOUNDNESS_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            SoundnessTestScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.CLAY_LUMPS_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            ClayLumpsScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.SAND_EQUIVALENT_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            SandEquivalentScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.RELATIVE_DENSITY), testArgs) {
            RelativeSandScreen(
                viewModel = hiltViewModel()
            )
        }

        // --- Other Screens ---
        composable(AppScreen.REPORTS_HUB.name) {
            ReportsHubScreen(
                viewModel = hiltViewModel(),
                onNavigateToTest = { screen, reportId ->
                    navController.navigate("${screen.name}/view/$reportId")
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(AppScreen.SEARCH.name) {
            SearchScreen(
                viewModel = hiltViewModel(),
                onNavigateToTest = { screen, reportId ->
                    navController.navigate("${screen.name}/view/$reportId")
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(AppScreen.SETTINGS.name) {
            ReportSettingsScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(AppScreen.TECHNICAL_LIBRARY.name) {
            TechnicalLibraryScreen()
        }

        composable(AppScreen.ADD_SPECIFICATION.name) {
            AddSpecificationScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }
    }
}