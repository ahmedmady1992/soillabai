package com.example.soillab.ui.navigation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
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
import com.example.soillab.ui.DashboardRoute
import com.example.soillab.ui.TechnicalLibraryScreen
import com.example.soillab.unconfined.UnconfinedScreen
import com.example.soillab.ui.reports.SavedReportsScreen

@Composable
fun AppNavigation(
    navController: NavHostController
) {
    NavHost(
        navController = navController,
        startDestination = AppScreen.BOOT.name
    ) {
        composable(AppScreen.BOOT.name) {
            BootScreen(onTimeout = {
                navController.navigate(AppScreen.DASHBOARD.name) {
                    popUpTo(AppScreen.BOOT.name) { inclusive = true }
                }
            })
        }

        composable(AppScreen.DASHBOARD.name) {
            DashboardRoute(
                onNavigateToProjectList = { navController.navigate(route = AppScreen.PROJECT_LIST.name) },
                onNavigateToBorehole = { boreholeId: String, _: String -> navController.navigate(route = "${AppScreen.BOREHOLE_DETAILS.name}/$boreholeId") },
                onNavigateToSearch = { navController.navigate(route = AppScreen.SEARCH.name) },
                onNavigateToSettings = { navController.navigate(route = AppScreen.SETTINGS.name) },
                onTestClick = { routeString ->
                    try {
                        val screen = AppScreen.valueOf(routeString)
                        navController.navigate(route = "${screen.name}/new/new")
                    } catch (_ : Exception) {
                        Log.e("NavHost", "Unknown test route: $routeString")
                    }
                },
                onHydrometerClick = { navController.navigate(route = "${AppScreen.HYDROMETER.name}/new/new") },
                onPermeabilityClick = { navController.navigate(route = "${AppScreen.PERMEABILITY.name}/new/new") },
                onDcpClick = { navController.navigate(route = "${AppScreen.DCP.name}/new/new") },
                onMaterialStrengthClick = { navController.navigate(route = "${AppScreen.MATERIAL_STRENGTH.name}/new/new") },
                onFwdClick = { navController.navigate(route = "${AppScreen.FWD.name}/new/new") },
                onAggregateSgClick = { navController.navigate(route = "${AppScreen.AGGREGATE_SG.name}/new/new") },
                onUnitWeightClick = { navController.navigate(route = "${AppScreen.AGGREGATE_UNIT_WEIGHT.name}/new/new") },
                onNavigateToQuickTest = { /* TODO: Implement navigation for Quick Test */ },
                onNavigateToLibrary = { navController.navigate(route = AppScreen.TECHNICAL_LIBRARY.name) },
                onNavigateToSavedReports = { navController.navigate(route = AppScreen.SAVED_REPORTS.name) }
            )
        }

        composable(AppScreen.PROJECT_LIST.name) {
            ProjectListScreen(
                viewModel = hiltViewModel(),
                onNavigateToProject = { projectId -> navController.navigate(route = "${AppScreen.PROJECT_DETAILS.name}/$projectId") }
            )
        }

        composable(
            route = "${AppScreen.PROJECT_DETAILS.name}/{projectId}",
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { _ ->
            ProjectDetailsScreen(
                viewModel = hiltViewModel(),
                onNavigateToBorehole = { boreholeId -> navController.navigate(route = "${AppScreen.BOREHOLE_DETAILS.name}/$boreholeId") },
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
                    navController.navigate(route = "${screen.name}/$boreholeId/$rId")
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
                onNavigateToSettings = { navController.navigate(route = AppScreen.SETTINGS.name) },
                onNavigateToAddSpec = { navController.navigate(route = AppScreen.ADD_SPECIFICATION.name) }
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

        composable(testRoute(AppScreen.PERMEABILITY), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            PermeabilityScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.DCP), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            DcpScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.FWD), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            FwdScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.MATERIAL_STRENGTH), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            MaterialStrengthScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.DIRECT_SHEAR), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            DirectShearScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.TRIAXIAL_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            TriaxialScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.UNCONFINED_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            UnconfinedScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(testRoute(AppScreen.CONSOLIDATION_TEST), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            ConsolidationScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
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

        composable(testRoute(AppScreen.OVERSIZE_CORRECTION), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            OversizeCorrectionScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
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

        composable(testRoute(AppScreen.RELATIVE_DENSITY), testArgs) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId") ?: "new"
            RelativeSandScreen(
                viewModel = hiltViewModel(),
                reportIdToLoad = reportId
            )
        }

        // --- Other Screens ---
        composable(AppScreen.REPORTS_HUB.name) {
            ReportsHubScreen(
                viewModel = hiltViewModel(),
                onNavigateToTest = { screen, reportId ->
                    navController.navigate(route = "${screen.name}/view/$reportId")
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(AppScreen.SEARCH.name) {
            SearchScreen(
                viewModel = hiltViewModel(),
                onNavigateToTest = { screen, reportId ->
                    navController.navigate(route = "${screen.name}/view/$reportId")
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
            TechnicalLibraryScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(AppScreen.SAVED_REPORTS.name) {
            SavedReportsScreen(
                viewModel = hiltViewModel(),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(AppScreen.ADD_SPECIFICATION.name) {
            AddSpecificationScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }
    }
}