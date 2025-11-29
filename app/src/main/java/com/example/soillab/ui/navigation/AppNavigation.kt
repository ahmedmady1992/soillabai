package com.example.soillab.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.soillab.screens.DashboardScreen
import com.example.soillab.screens.ProjectDetailScreen
import com.example.soillab.screens.ProjectListScreen
import com.example.soillab.screens.TestHubScreen
import com.example.soillab.sieveanalysis.SieveAnalysisScreenImproved
import com.example.soillab.atterberg.AtterbergLimitsScreen
import com.example.soillab.proctor.ProctorScreen
import com.example.soillab.cbr.CbrScreen
import com.example.soillab.specificgravity.SpecificGravityScreen
import com.example.soillab.consolidation.ConsolidationScreen


@Composable
fun AppNavigation(navController: NavHostController) {
    NavHost(navController, startDestination = AppScreen.DASHBOARD.route) {
        composable(AppScreen.DASHBOARD.route) {
            DashboardScreen(navController)
        }
        composable(AppScreen.PROJECTS.route) {
            ProjectListScreen(navController)
        }
        composable(
            "${AppScreen.PROJECT_DETAIL.route}/{projectId}",
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            ProjectDetailScreen(
                navController = navController,
                projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            )
        }
        composable(AppScreen.TEST_HUB.route) {
            TestHubScreen(navController)
        }

        // --- Test Screens ---
        composable(
            route = "${AppScreen.SIEVE_ANALYSIS.route}?reportId={reportId}&boreholeId={boreholeId}",
            arguments = listOf(
                navArgument("reportId") { nullable = true; defaultValue = null },
                navArgument("boreholeId") { nullable = true; defaultValue = null }
            )
        ) {
            SieveAnalysisScreenImproved(onNavigateUp = { navController.navigateUp() })
        }
        composable(
            route = "${AppScreen.ATTERBERG_LIMITS.route}?reportId={reportId}&boreholeId={boreholeId}",
            arguments = listOf(
                navArgument("reportId") { nullable = true; defaultValue = null },
                navArgument("boreholeId") { nullable = true; defaultValue = null }
            )
        ) {
            AtterbergLimitsScreen(onNavigateUp = { navController.navigateUp() })
        }
        composable(
            route = "${AppScreen.PROCTOR_TEST.route}?reportId={reportId}&boreholeId={boreholeId}",
            arguments = listOf(
                navArgument("reportId") { nullable = true; defaultValue = null },
                navArgument("boreholeId") { nullable = true; defaultValue = null }
            )
        ) {
            ProctorScreen(onNavigateUp = { navController.navigateUp() })
        }
        composable(
            route = "${AppScreen.CBR_TEST.route}?reportId={reportId}&boreholeId={boreholeId}",
            arguments = listOf(
                navArgument("reportId") { nullable = true; defaultValue = null },
                navArgument("boreholeId") { nullable = true; defaultValue = null }
            )
        ) {
            CbrScreen(onNavigateUp = { navController.navigateUp() })
        }

        composable(
            route = "${AppScreen.SPECIFIC_GRAVITY.route}?reportId={reportId}&boreholeId={boreholeId}",
            arguments = listOf(
                navArgument("reportId") { nullable = true; defaultValue = null },
                navArgument("boreholeId") { nullable = true; defaultValue = null }
            )
        ) {
            SpecificGravityScreen(onNavigateUp = { navController.navigateUp() })
        }

        composable(
            route = "${AppScreen.CONSOLIDATION_TEST.route}?reportId={reportId}&boreholeId={boreholeId}",
            arguments = listOf(
                navArgument("reportId") { nullable = true; defaultValue = null },
                navArgument("boreholeId") { nullable = true; defaultValue = null }
            )
        ) {
            ConsolidationScreen(onNavigateUp = { navController.navigateUp() })
        }


    }
}
