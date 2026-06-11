package com.soilmaster.lab.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.soilmaster.lab.aggregate.AggregateSgScreen
import com.soilmaster.lab.aggregate.AggregateUnitWeightScreen
import com.soilmaster.lab.aggquality.ClayLumpsScreen
import com.soilmaster.lab.aggquality.LAAbrasionScreen
import com.soilmaster.lab.aggquality.ParticleShapeScreen
import com.soilmaster.lab.aggquality.SandEquivalentScreen
import com.soilmaster.lab.aggquality.SoundnessScreen
import com.soilmaster.lab.asphalt.*
import com.soilmaster.lab.asphalt.marshall.MarshallScreen
import com.soilmaster.lab.asphalt.marshall.MarshallDesignScreen
import com.soilmaster.lab.asphalt.gmm.GmmScreen
import com.soilmaster.lab.asphalt.extraction.ExtractionScreen
import com.soilmaster.lab.asphalt.jmf.MixDesignScreen
import com.soilmaster.lab.asphalt.coredensity.CoreDensityScreen
import com.soilmaster.lab.asphalt.durability.TsrScreen
import com.soilmaster.lab.asphalt.sieving.AsphaltSieveScreen
import com.soilmaster.lab.asphalt.sprayrate.SprayRateScreen
import com.soilmaster.lab.asphalt.batching.AsphaltBatchFractionScreen
import com.soilmaster.lab.cbr.CBRTestScreenImproved
import com.soilmaster.lab.consolidation.ConsolidationScreen
import com.soilmaster.lab.correction.OversizeCorrectionScreen
import com.soilmaster.lab.dcp.DcpScreen
import com.soilmaster.lab.directshear.DirectShearScreen
import com.soilmaster.lab.fielddensity.SandConeScreen
import com.soilmaster.lab.fwd.FwdScreen
import com.soilmaster.lab.hydrometer.HydrometerScreen
import com.soilmaster.lab.liquidlimittest.AtterbergLimitsScreenImproved
import com.soilmaster.lab.permeability.PermeabilityScreen
import com.soilmaster.lab.proctor.ProctorScreenImproved
import com.soilmaster.lab.project.BoreholeDetailsScreen
import com.soilmaster.lab.project.ProjectDetailsScreen
import com.soilmaster.lab.project.ProjectListScreen
import com.soilmaster.lab.project.ProjectViewModel
import com.soilmaster.lab.relativesandtest.RelativeSandScreen
import com.soilmaster.lab.resilientmodulus.ResilientModulusScreen
import com.soilmaster.lab.sieveanalysis.SieveAnalysisScreenImproved
import com.soilmaster.lab.specificgravity.SpecificGravityScreen
import com.soilmaster.lab.strength.MaterialStrengthScreen
import com.soilmaster.lab.triaxial.TriaxialTestScreen
import com.soilmaster.lab.unconfined.UnconfinedScreen
import com.soilmaster.lab.ui.BootScreen
import com.soilmaster.lab.ui.DashboardRoute
import com.soilmaster.lab.ui.PrivacyPolicyScreen
import com.soilmaster.lab.search.SearchScreen
import com.soilmaster.lab.library.LibraryScreen
import com.soilmaster.lab.ui.QuickTestScreen
import com.soilmaster.lab.ui.ChronometerScreen
import com.soilmaster.lab.ui.MainContainerScreen
import com.soilmaster.lab.ui.SettingsScreen
import com.soilmaster.lab.ui.ai.SpecAdvisorScreen
import com.soilmaster.lab.ui.ai.SpecAdvisorViewModel
import com.soilmaster.lab.ui.auth.AuthScreen
import com.soilmaster.lab.ui.auth.UserManager
import com.soilmaster.lab.ui.developer.DeveloperInfoScreen
import com.soilmaster.lab.ui.hubs.*
import com.soilmaster.lab.ui.profile.ProfileScreen
import com.soilmaster.lab.ui.spec.SpecificationDetailScreen
import com.soilmaster.lab.ui.auth.ResetPasswordScreen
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
                    navController.navigate(TestScreen(boreholeId = "new", reportId = "new", testName = routeName))
                }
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
                "ASPHALT_BATCH_FRACTIONS" -> AsphaltBatchFractionScreen(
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
