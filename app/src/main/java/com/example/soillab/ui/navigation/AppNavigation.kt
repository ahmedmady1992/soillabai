package com.example.soillab.ui.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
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
import com.example.soillab.resilientmodulus.ResilientModulusScreen
import com.example.soillab.search.SearchScreen
import com.example.soillab.sieveanalysis.AddSpecificationScreen
import com.example.soillab.sieveanalysis.SieveAnalysisScreenImproved
import com.example.soillab.specificgravity.SpecificGravityScreen
import com.example.soillab.strength.MaterialStrengthScreen
import com.example.soillab.triaxial.TriaxialTestScreen
import com.example.soillab.ui.BootScreen
import com.example.soillab.ui.DashboardRoute
import com.example.soillab.ui.TechnicalLibraryScreen
import com.example.soillab.ui.developer.DeveloperInfoScreen
import com.example.soillab.unconfined.UnconfinedScreen
import com.example.soillab.ui.reports.SavedReportsScreen

@Composable
fun AppNavigation(
    navController: NavHostController
) {
    NavHost(
        navController = navController,
        startDestination = Boot
    ) {
        composable<Boot> {
            BootScreen(onTimeout = {
                navController.navigate(Dashboard) {
                    popUpTo(Boot) { inclusive = true }
                }
            })
        }

        composable<Dashboard> {
            DashboardRoute(
                onNavigateToProjectList = { navController.navigate(ProjectList) },
                onNavigateToBorehole = { boreholeId, _ -> navController.navigate(BoreholeDetails(boreholeId = boreholeId)) },
                onNavigateToSearch = { navController.navigate(Search) },
                onNavigateToSettings = { navController.navigate(Settings) },
                onNavigateToDeveloperInfo = { navController.navigate(DeveloperInfo) },
                onTestClick = { testName -> navController.navigate(TestScreen(boreholeId = "new", reportId = "new", testName = testName))},
                onNavigateToQuickTest = { /* TODO: Implement navigation for Quick Test */ },
                onNavigateToLibrary = { navController.navigate(TechnicalLibrary) },
                onNavigateToSavedReports = { navController.navigate(SavedReports) }
            )
        }

        composable<ProjectList> {
            ProjectListScreen(
                viewModel = hiltViewModel(),
                onNavigateToProject = { projectId -> navController.navigate(ProjectDetails(projectId = projectId)) }
            )
        }

        composable<ProjectDetails> {
            ProjectDetailsScreen(
                viewModel = hiltViewModel(),
                onNavigateToBorehole = { boreholeId -> navController.navigate(BoreholeDetails(boreholeId = boreholeId)) },
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable<BoreholeDetails> { backStackEntry ->
            val boreholeDetails: BoreholeDetails = backStackEntry.toRoute()
            if (boreholeDetails.boreholeId.isBlank() || boreholeDetails.boreholeId == "new") {
                // Fallback route
                navController.navigate(Dashboard) {
                    popUpTo(BoreholeDetails(boreholeId = boreholeDetails.boreholeId)) { inclusive = true }
                }
            } else {
                BoreholeDetailsScreen(
                    viewModel = hiltViewModel(),
                    boreholeId = boreholeDetails.boreholeId,
                    onNavigateToTest = { screen, reportId ->
                        val rId = reportId.ifBlank { "new" }
                        navController.navigate(TestScreen(boreholeId = boreholeDetails.boreholeId, reportId = rId, testName = screen.name))
                    },
                    onNavigateBack = { navController.navigateUp() }
                )
            }
        }

        composable<TestScreen> { backStackEntry ->
            val testScreen: TestScreen = backStackEntry.toRoute()
            when (testScreen.testName) {
                AppScreen.SIEVE_ANALYSIS.name -> SieveAnalysisScreenImproved(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() },
                    onNavigateToAddSpec = { navController.navigate(AddSpecification) }
                )
                AppScreen.ATTERBERG_LIMITS_TEST.name -> AtterbergLimitsScreenImproved(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                AppScreen.PROCTOR_TEST.name -> ProctorScreenImproved(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                AppScreen.CBR_TEST.name -> CBRTestScreenImproved(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                AppScreen.FIELD_DENSITY.name -> SandConeScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                AppScreen.SPECIFIC_GRAVITY.name -> SpecificGravityScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                 AppScreen.AGGREGATE_SG.name -> AggregateSgScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                AppScreen.AGGREGATE_UNIT_WEIGHT.name -> UnitWeightScreen(
                     viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    reportIdToLoad = testScreen.reportId,
                    onNavigateUp = { navController.navigateUp() }
                )
                 AppScreen.HYDROMETER.name -> HydrometerScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                AppScreen.PERMEABILITY.name -> PermeabilityScreen(
                     viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateUp = { navController.navigateUp() }
                )
                 AppScreen.DCP.name -> DcpScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateUp = { navController.navigateUp() }
                )
                 AppScreen.FWD.name -> FwdScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateUp = { navController.navigateUp() }
                )
                 AppScreen.MATERIAL_STRENGTH.name -> MaterialStrengthScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateUp = { navController.navigateUp() }
                )
                 AppScreen.DIRECT_SHEAR.name -> DirectShearScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                 AppScreen.TRIAXIAL_TEST.name -> TriaxialTestScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    reportIdToLoad = testScreen.reportId,
                    onNavigateUp = { navController.navigateUp() }
                )
                 AppScreen.UNCONFINED_TEST.name -> UnconfinedScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                 AppScreen.CONSOLIDATION_TEST.name -> ConsolidationScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateUp = { navController.navigateUp() }
                )
                AppScreen.RESILIENT_MODULUS.name -> ResilientModulusScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                AppScreen.OVERSIZE_CORRECTION.name -> OversizeCorrectionScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                 AppScreen.LA_ABRASION_TEST.name -> LAAbrasionScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                 AppScreen.PARTICLE_SHAPE_TEST.name -> ParticleShapeScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                AppScreen.SOUNDNESS_TEST.name -> SoundnessTestScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    reportIdToLoad = testScreen.reportId,
                    onNavigateBack = { navController.navigateUp() }
                )
                 AppScreen.CLAY_LUMPS_TEST.name -> ClayLumpsScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                 AppScreen.SAND_EQUIVALENT_TEST.name -> SandEquivalentScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = hiltViewModel(),
                    onNavigateBack = { navController.navigateUp() }
                )
                 AppScreen.RELATIVE_DENSITY.name -> RelativeSandScreen(
                    onNavigateBack = { navController.navigateUp() }
                )
                else -> {
                    // Fallback for unknown test
                    navController.navigateUp()
                }
            }
        }

        composable<AddSpecification> {
             AddSpecificationScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }
         composable<ReportsHub> {
            ReportsHubScreen(
                viewModel = hiltViewModel(),
                onNavigateToReport = { screen, boreholeId, reportId ->
                    navController.navigate(TestScreen(boreholeId = boreholeId, reportId = reportId, testName = screen.name))
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<Search> {
            SearchScreen(
                viewModel = hiltViewModel(),
                onNavigateToReport = { screen, boreholeId, reportId ->
                    navController.navigate(TestScreen(boreholeId = boreholeId, reportId = reportId, testName = screen.name))
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable<Settings> {
            ReportSettingsScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<DeveloperInfo> {
            DeveloperInfoScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<TechnicalLibrary> {
            TechnicalLibraryScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<SavedReports> {
            SavedReportsScreen(
                viewModel = hiltViewModel(),
                onNavigateBack = { navController.navigateUp() },
                onNavigateToReport = { screen, boreholeId, reportId ->
                    navController.navigate(TestScreen(boreholeId = boreholeId, reportId = reportId, testName = screen.name))
                }
            )
        }
    }
}