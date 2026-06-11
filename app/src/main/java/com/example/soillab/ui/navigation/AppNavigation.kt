package com.example.soillab.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.soillab.aggregate.AggregateSgScreen
import com.example.soillab.aggregate.AggregateUnitWeightScreen
import com.example.soillab.aggquality.ClayLumpsScreen
import com.example.soillab.aggquality.LAAbrasionScreen
import com.example.soillab.aggquality.ParticleShapeScreen
import com.example.soillab.aggquality.SandEquivalentScreen
import com.example.soillab.aggquality.SoundnessScreen
import com.example.soillab.asphalt.*
import com.example.soillab.asphalt.blend.AggregateBlendScreen
import com.example.soillab.asphalt.marshall.MarshallScreen
import com.example.soillab.asphalt.marshall.MarshallDesignScreen
import com.example.soillab.asphalt.gmm.GmmScreen
import com.example.soillab.asphalt.gmm.SuperpaveSgcScreen
import com.example.soillab.asphalt.extraction.ExtractionScreen
import com.example.soillab.asphalt.jmf.MixDesignScreen
import com.example.soillab.asphalt.coredensity.CoreDensityScreen
import com.example.soillab.asphalt.durability.TsrScreen
import com.example.soillab.asphalt.sieving.AsphaltSieveScreen
import com.example.soillab.asphalt.sprayrate.SprayRateScreen
import com.example.soillab.asphalt.common.PlantBatchingScreen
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
import com.example.soillab.resilientmodulus.ResilientModulusScreen
import com.example.soillab.sieveanalysis.SieveAnalysisScreenImproved
import com.example.soillab.specificgravity.SpecificGravityScreen
import com.example.soillab.strength.MaterialStrengthScreen
import com.example.soillab.triaxial.TriaxialTestScreen
import com.example.soillab.unconfined.UnconfinedScreen
import com.example.soillab.ui.BootScreen
import com.example.soillab.ui.DashboardRoute
import com.example.soillab.ui.PrivacyPolicyScreen
import com.example.soillab.search.SearchScreen
import com.example.soillab.library.LibraryScreen
import com.example.soillab.ui.QuickTestScreen
import com.example.soillab.ui.ChronometerScreen
import com.example.soillab.ui.MainContainerScreen
import com.example.soillab.ui.SettingsScreen
import com.example.soillab.ui.ai.SpecAdvisorScreen
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.auth.AuthScreen
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.developer.DeveloperInfoScreen
import com.example.soillab.ui.hubs.*
import com.example.soillab.ui.profile.ProfileScreen
import com.example.soillab.ui.spec.SpecificationDetailScreen
import com.example.soillab.ui.auth.ResetPasswordScreen
import androidx.navigation.navDeepLink

@Composable
fun AppNavigation(
    navController: NavHostController,
    userManager: UserManager
) {
    NavHost(
        navController = navController,
        startDestination = Boot
    ) {
        composable<Boot> {
            BootScreen(
                onTimeout = {
                    if (userManager.isLoggedIn) {
                        navController.navigate(Dashboard) {
                            popUpTo(Boot) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Auth) {
                            popUpTo(Boot) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable<Auth> {
            AuthScreen(
                onAuthSuccess = { navController.navigate(Dashboard) }
            )
        }

        composable<Dashboard> {
            MainContainerScreen(
                onNavigateToProjectList = { navController.navigate(ProjectList) },
                onNavigateToLibrary = { navController.navigate(Library) },
                onProjectClick = { projectId -> navController.navigate(ProjectDetails(projectId)) },
                onNavigateToSettings = { navController.navigate(Settings) },
                onTestClick = { routeName -> 
                    navController.navigate(TestScreen(boreholeId = "new", reportId = "new", testName = routeName))
                },
                onReportClick = { boreholeId, reportId, testName ->
                    navController.navigate(TestScreen(boreholeId = boreholeId, reportId = reportId, testName = testName))
                },
                onNavigateToQuickTest = { navController.navigate(QuickTest) },
                onNavigateToChronometer = { navController.navigate(Chronometer) },
                onNavigateToDeveloperInfo = { navController.navigate(DeveloperInfo) },
                onNavigateToAISpecAdvisor = { navController.navigate(AISpecAdvisor) },
                onNavigateToBorehole = { bhId, bhName -> 
                    navController.navigate(BoreholeDetails(bhId))
                },
                onNavigateToSearch = { navController.navigate(Search) },
                onAsphaltHubClick = { navController.navigate(AsphaltHub) },
                onSoilHubClick = { navController.navigate(SoilHub) },
                onAggregateHubClick = { navController.navigate(AggregateHub) },
                onGeotechnicalHubClick = { navController.navigate(GeotechnicalHub) },
                onFieldHubClick = { navController.navigate(FieldHub) },
                onLogoutSuccess = {
                    navController.navigate(Auth) {
                        popUpTo(Dashboard) { inclusive = true }
                    }
                }
            )
        }

        composable<AsphaltHub> {
            AsphaltHubScreen(
                onNavigateBack = { navController.navigateUp() },
                onTestClick = { routeName ->
                    if (routeName == "BATCHING_CORRECTION") {
                        navController.navigate(BatchingCorrection)
                    } else {
                        navController.navigate(TestScreen(boreholeId = "new", reportId = "new", testName = routeName))
                    }
                }
            )
        }

        composable<SoilHub> {
            SoilHubScreen(
                onNavigateBack = { navController.navigateUp() },
                onTestClick = { routeName ->
                    navController.navigate(TestScreen(boreholeId = "new", reportId = "new", testName = routeName))
                }
            )
        }

        composable<AggregateHub> {
            AggregateHubScreen(
                onNavigateBack = { navController.navigateUp() },
                onTestClick = { routeName ->
                    navController.navigate(TestScreen(boreholeId = "new", reportId = "new", testName = routeName))
                }
            )
        }

        composable<GeotechnicalHub> {
            GeotechnicalHubScreen(
                onNavigateBack = { navController.navigateUp() },
                onTestClick = { routeName ->
                    navController.navigate(TestScreen(boreholeId = "new", reportId = "new", testName = routeName))
                }
            )
        }

        composable<FieldHub> {
            FieldHubScreen(
                onNavigateBack = { navController.navigateUp() },
                onTestClick = { routeName ->
                    navController.navigate(TestScreen(boreholeId = "new", reportId = "new", testName = routeName))
                }
            )
        }

        composable<PrivacyPolicy> {
            PrivacyPolicyScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<BatchingCorrection> {
            PlantBatchingScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<ProjectList> {
            ProjectListScreen(
                viewModel = hiltViewModel(),
                onNavigateToProject = { projectId -> navController.navigate(ProjectDetails(projectId)) }
            )
        }

        composable<ProjectDetails> { backStackEntry ->
            val route = backStackEntry.toRoute<ProjectDetails>()
            ProjectDetailsScreen(
                onNavigateToBorehole = { bhId -> navController.navigate(BoreholeDetails(bhId)) },
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable<BoreholeDetails> { backStackEntry ->
            val route = backStackEntry.toRoute<BoreholeDetails>()
            BoreholeDetailsScreen(
                boreholeId = route.boreholeId,
                onNavigateToTest = { screen, reportId ->
                    navController.navigate(TestScreen(boreholeId = route.boreholeId, reportId = reportId, testName = screen.name))
                },
                onNavigateBack = { navController.navigateUp() },
                onNavigateToAI = { navController.navigate(AISpecAdvisor) }
            )
        }

        composable<QuickTest> {
            QuickTestScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<Chronometer> {
            ChronometerScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<Search> {
            SearchScreen(
                onNavigateBack = { navController.navigateUp() },
                onNavigateToReport = { screen, bhId, reportId ->
                    navController.navigate(TestScreen(boreholeId = bhId, reportId = reportId, testName = screen.name))
                }
            )
        }

        composable<Library> {
            LibraryScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<AISpecAdvisor> {
            SpecAdvisorScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<Settings> {
            SettingsScreen(
                navController = navController
            )
        }

        composable<DeveloperInfo> {
            DeveloperInfoScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<SavedReports> {
            // Re-using Archive logic from Dashboard or creating a dedicated route if needed
            // For now, let's redirect to Dashboard with Archive tab if possible, 
            // or just navigate up as it's typically a back action from a report.
            navController.navigateUp()
        }

        // --- DYNAMIC TEST ROUTE ---
        composable<TestScreen> { backStackEntry ->
            val route = backStackEntry.toRoute<TestScreen>()
            val onBack = { 
                navController.navigateUp()
                Unit
            }
            val projectViewModel: ProjectViewModel = hiltViewModel()
            val specAdvisorViewModel: SpecAdvisorViewModel = hiltViewModel()
            
            when (route.testName) {
                "SIEVE_ANALYSIS" -> SieveAnalysisScreenImproved(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack, 
                    onNavigateToAddSpec = {
                        navController.navigate(AddSpecification)
                    }
                )
                "ATTERBERG_LIMITS_TEST" -> AtterbergLimitsScreenImproved(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "LA_ABRASION_TEST" -> LAAbrasionScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "SAND_EQUIVALENT_TEST" -> SandEquivalentScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "CLAY_LUMPS_TEST" -> ClayLumpsScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "PARTICLE_SHAPE_TEST" -> ParticleShapeScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "SOUNDNESS_TEST" -> SoundnessScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "HYDROMETER" -> HydrometerScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "SPECIFIC_GRAVITY" -> SpecificGravityScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "PERMEABILITY" -> PermeabilityScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateUp = onBack
                )
                "PROCTOR_TEST" -> ProctorScreenImproved(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "CBR_TEST" -> CBRTestScreenImproved(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "FIELD_DENSITY" -> SandConeScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "DCP" -> DcpScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateUp = onBack
                )
                "UNCONFINED_TEST" -> UnconfinedScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "DIRECT_SHEAR" -> DirectShearScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "TRIAXIAL_TEST" -> TriaxialTestScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    reportIdToLoad = if (route.reportId == "new") null else route.reportId,
                    onNavigateUp = onBack
                )
                "CONSOLIDATION_TEST" -> ConsolidationScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateUp = onBack
                )
                "AGGREGATE_SG" -> AggregateSgScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "AGGREGATE_UNIT_WEIGHT" -> AggregateUnitWeightScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = projectViewModel,
                    onBack = onBack
                )
                "RELATIVE_DENSITY" -> RelativeSandScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "FWD" -> FwdScreen(
                    viewModel = hiltViewModel(),
                    projectViewModel = projectViewModel,
                    onNavigateBack = onBack
                )
                "RESILIENT_MODULUS" -> ResilientModulusScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "OVERSIZE_CORRECTION" -> OversizeCorrectionScreen(
                    projectViewModel = projectViewModel,
                    aiViewModel = specAdvisorViewModel,
                    onNavigateBack = onBack
                )
                "MATERIAL_STRENGTH" -> MaterialStrengthScreen(
                    modifier = Modifier.fillMaxSize(),
                    projectViewModel = projectViewModel,
                    onNavigateUp = onBack
                )
                "MARSHALL_TEST" -> MarshallScreen(
                    onNavigateBack = onBack
                )
                "MARSHALL_DESIGN" -> MarshallDesignScreen(
                    onNavigateBack = onBack
                )
                "GMM_TEST" -> GmmScreen(
                    onNavigateBack = onBack
                )
                "SGC_TEST" -> SuperpaveSgcScreen(
                    onNavigateBack = onBack
                )
                "EXTRACTED_SIEVE" -> AsphaltSieveScreen(
                    onNavigateBack = onBack
                )
                "EXTRACTION_TEST" -> ExtractionScreen(
                    onNavigateBack = onBack
                )
                "JMF_LIBRARY" -> MixDesignScreen(
                    onNavigateBack = onBack
                )
                "CORE_DENSITY" -> CoreDensityScreen(
                    onNavigateBack = onBack
                )
                "SPRAY_RATE" -> SprayRateScreen(
                    onNavigateBack = onBack
                )
                "TSR_TEST" -> TsrScreen(
                    onNavigateBack = onBack
                )
                "AGGREGATE_BLEND" -> AggregateBlendScreen(
                    onNavigateBack = onBack
                )
                else -> { /* Handle unknown test */ }
            }
        }

        composable<AddSpecification> {
            SpecificationDetailScreen(
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable<ResetPassword>(
            deepLinks = listOf(
                navDeepLink<ResetPassword>(basePath = "soillab://reset-password")
            )
        ) {
            ResetPasswordScreen(
                onSuccess = {
                    navController.navigate(Dashboard) {
                        popUpTo(Auth) { inclusive = true }
                    }
                }
            )
        }
    }
}
