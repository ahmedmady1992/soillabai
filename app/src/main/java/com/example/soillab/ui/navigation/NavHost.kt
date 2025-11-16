package com.example.soillab.ui.navigation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.soillab.aggregate.AggregateSgScreen
import com.example.soillab.aggregate.UnitWeightScreen
import com.example.soillab.aggquality.*
import com.example.soillab.cbr.CBRTestScreenImproved
import com.example.soillab.consolidation.ConsolidationScreen
import com.example.soillab.correction.OversizeCorrectionScreen
import com.example.soillab.dcp.DcpScreen
import com.example.soillab.di.AppViewModelProvider
import com.example.soillab.directshear.DirectShearScreen
import com.example.soillab.fielddensity.SandConeScreen
import com.example.soillab.fwd.FwdScreen
import com.example.soillab.hydrometer.HydrometerScreen
import com.example.soillab.liquidlimittest.AtterbergLimitsScreenImproved
import com.example.soillab.permeability.PermeabilityScreen
import com.example.soillab.proctor.ProctorScreenImproved
import com.example.soillab.project.BoreholeDetailsScreen
import com.example.soillab.project.BoreholeViewModel
import com.example.soillab.project.ProjectDetailsScreen
import com.example.soillab.project.ProjectDetailsViewModel
import com.example.soillab.project.ProjectListScreen
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.reports.ReportsHubScreen
import com.example.soillab.reports.ReportsViewModel
import com.example.soillab.resilientmodulus.ResilientModulusScreen
import com.example.soillab.search.SearchScreen
import com.example.soillab.search.SearchViewModel
import com.example.soillab.sieveanalysis.SampleType
import com.example.soillab.sieveanalysis.SieveAnalysisScreenImproved
import com.example.soillab.sieveanalysis.SieveAnalysisViewModel
import com.example.soillab.specificgravity.GsTestType
import com.example.soillab.specificgravity.SpecificGravityScreen
import com.example.soillab.specificgravity.SpecificGravityViewModel
import com.example.soillab.strength.MaterialStrengthScreen
import com.example.soillab.triaxial.TriaxialScreen
import com.example.soillab.ui.AppScreen
import com.example.soillab.ui.BootScreen
import com.example.soillab.ui.DashboardScreen
import com.example.soillab.ui.SettingsScreen
import com.example.soillab.ui.TechnicalLibraryScreen
import com.example.soillab.unconfined.UnconfinedScreen

@Composable
fun AppNavigation(
    navController: NavHostController,
    projectViewModel: ProjectViewModel
) {
    NavHost(navController = navController, startDestination = Screen.Boot.route) {

        // --- الشاشات الرئيسية ---
        composable(Screen.Boot.route) {
            BootScreen(onBootComplete = {
                navController.navigate(Screen.Dashboard.route) {
                    popUpTo(Screen.Boot.route) { inclusive = true }
                }
            })
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(
                projectViewModel = projectViewModel,
                // 🟢 إصلاح: إضافة منطق التوجيه للنقرات العامة
                onTestClick = { routeString ->
                    try {
                        // تحويل النص (مثلاً "SIEVE_ANALYSIS") إلى كائن AppScreen
                        val screen = AppScreen.valueOf(routeString)
                        // إنشاء مسار جديد ببيانات افتراضية (NEW_FROM_DASHBOARD)
                        val route = mapAppScreenToRoute(screen, "NEW_FROM_DASHBOARD", "new")
                        navController.navigate(route)
                    } catch (e: Exception) {
                        Log.e("Navigation", "Error navigating to $routeString", e)
                    }
                },
                onNavigateToProjectList = { navController.navigate(Screen.ProjectList.route) },
                onNavigateToBorehole = { boreholeId, _ ->
                    navController.navigate(Screen.BoreholeDetails.createRoute(boreholeId))
                },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },

                // دوال التنقل للاختبارات الخاصة (تعمل بالفعل ولكن للتأكيد)
                onHydrometerClick = { navController.navigate(Screen.TestScreen.Hydrometer.createRoute("NEW_FROM_DASHBOARD", "new")) },
                onPermeabilityClick = { navController.navigate(Screen.TestScreen.Permeability.createRoute("NEW_FROM_DASHBOARD", "new")) },
                onDcpClick = { navController.navigate(Screen.TestScreen.DCP.createRoute("NEW_FROM_DASHBOARD", "new")) },
                onMaterialStrengthClick = { navController.navigate(Screen.TestScreen.MaterialStrength.createRoute("NEW_FROM_DASHBOARD", "new")) },
                onFwdClick = { navController.navigate(Screen.TestScreen.FWD.createRoute("NEW_FROM_DASHBOARD", "new")) },
                onAggregateSgClick = { navController.navigate(Screen.TestScreen.AggregateSG.createRoute("NEW_FROM_DASHBOARD", "new")) },
                onUnitWeightClick = { navController.navigate(Screen.TestScreen.UnitWeight.createRoute("NEW_FROM_DASHBOARD", "new")) }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(languageViewModel = viewModel(factory = AppViewModelProvider.Factory))
        }

        composable(Screen.ProjectList.route) {
            ProjectListScreen(
                viewModel = projectViewModel,
                onNavigateToProject = { projectId -> navController.navigate(Screen.ProjectDetails.createRoute(projectId)) }
            )
        }

        composable(Screen.ReportsHub.route) {
            val vm: ReportsViewModel = viewModel(factory = AppViewModelProvider.Factory)
            ReportsHubScreen(
                viewModel = vm,
                onLoadAtterbergReport = { navController.navigate(Screen.TestScreen.Atterberg.createRoute("FROM_HUB", it)) },
                onLoadCBRReport = { navController.navigate(Screen.TestScreen.CBR.createRoute("FROM_HUB", it)) },
                onLoadSieveReport = { navController.navigate(Screen.SieveAnalysis.createRoute("FROM_HUB", it)) },
                onLoadProctorReport = { navController.navigate(Screen.TestScreen.Proctor.createRoute("FROM_HUB", it)) },
                onLoadSpecificGravityReport = { navController.navigate(Screen.SpecificGravity.createRoute("FROM_HUB", it)) },
                onLoadFieldDensityReport = { navController.navigate(Screen.TestScreen.SandCone.createRoute("FROM_HUB", it)) },
                onLoadLAAbrasionReport = { navController.navigate(Screen.TestScreen.LAAbrasion.createRoute("FROM_HUB", it)) },
                onLoadParticleShapeReport = { navController.navigate(Screen.TestScreen.ParticleShape.createRoute("FROM_HUB", it)) },
                onLoadSoundnessReport = { navController.navigate(Screen.TestScreen.Soundness.createRoute("FROM_HUB", it)) },
                onLoadClayLumpsReport = { navController.navigate(Screen.TestScreen.ClayLumps.createRoute("FROM_HUB", it)) },
                onLoadSandEquivalentReport = { navController.navigate(Screen.TestScreen.SandEquivalent.createRoute("FROM_HUB", it)) },
                onLoadResilientModulusReport = { navController.navigate(Screen.TestScreen.ResilientModulus.createRoute("FROM_HUB", it)) },
                onLoadOversizeCorrectionReport = { navController.navigate(Screen.TestScreen.OversizeCorrection.createRoute("FROM_HUB", it)) },
                onLoadDirectShearReport = { navController.navigate(Screen.TestScreen.DirectShear.createRoute("FROM_HUB", it)) },
                onLoadUnconfinedReport = { navController.navigate(Screen.TestScreen.Unconfined.createRoute("FROM_HUB", it)) },
                onLoadTriaxialReport = { navController.navigate(Screen.TestScreen.Triaxial.createRoute("FROM_HUB", it)) },
                onLoadConsolidationReport = { navController.navigate(Screen.TestScreen.Consolidation.createRoute("FROM_HUB", it)) },
                onLoadHydrometerReport = { navController.navigate(Screen.TestScreen.Hydrometer.createRoute("FROM_HUB", it)) },
                onLoadPermeabilityReport = { navController.navigate(Screen.TestScreen.Permeability.createRoute("FROM_HUB", it)) },
                onLoadDcpReport = { navController.navigate(Screen.TestScreen.DCP.createRoute("FROM_HUB", it)) },
                onLoadMaterialStrengthReport = { navController.navigate(Screen.TestScreen.MaterialStrength.createRoute("FROM_HUB", it)) },
                onLoadFwdReport = { navController.navigate(Screen.TestScreen.FWD.createRoute("FROM_HUB", it)) },
                onLoadAggregateSgReport = { navController.navigate(Screen.TestScreen.AggregateSG.createRoute("FROM_HUB", it)) },
                onLoadUnitWeightReport = { navController.navigate(Screen.TestScreen.UnitWeight.createRoute("FROM_HUB", it)) },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.Search.route) {
            val vm: SearchViewModel = viewModel(factory = AppViewModelProvider.Factory)
            SearchScreen(
                viewModel = vm,
                onNavigateToReport = { screen, reportId ->
                    val route = mapAppScreenToRoute(screen, "FROM_SEARCH", reportId)
                    navController.navigate(route)
                }
            )
        }

        composable(Screen.TechLibrary.route) { TechnicalLibraryScreen() }

        composable(route = Screen.ProjectDetails.route, arguments = Screen.ProjectDetails.arguments) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId")
            val vm: ProjectDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory)
            LaunchedEffect(projectId) { projectId?.let { vm.loadProject(it) } }
            ProjectDetailsScreen(
                viewModel = vm,
                onNavigateToBorehole = { boreholeId -> navController.navigate(Screen.BoreholeDetails.createRoute(boreholeId)) },
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(route = Screen.BoreholeDetails.route, arguments = Screen.BoreholeDetails.arguments) { backStackEntry ->
            val boreholeId = backStackEntry.arguments?.getString("boreholeId") ?: ""
            val vm: BoreholeViewModel = viewModel(factory = AppViewModelProvider.Factory)
            BoreholeDetailsScreen(
                viewModel = vm,
                boreholeId = boreholeId,
                onNavigateToTest = { screen, args ->
                    val reportId = args as? String ?: "new"
                    val route = mapAppScreenToRoute(screen, boreholeId, reportId)
                    navController.navigate(route)
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        // --- شاشات الاختبارات ---

        composable(route = Screen.SieveAnalysis.route, arguments = Screen.SieveAnalysis.arguments) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId")
            val sampleTypeStr = backStackEntry.arguments?.getString("sampleType") ?: "SOIL"
            val vm: SieveAnalysisViewModel = viewModel(factory = AppViewModelProvider.Factory)
            LaunchedEffect(sampleTypeStr) {
                try { vm.initializeWithSampleType(SampleType.valueOf(sampleTypeStr)) }
                catch (e: Exception) { vm.initializeWithSampleType(SampleType.SOIL) }
            }
            SieveAnalysisScreenImproved(viewModel = vm, projectViewModel = projectViewModel, reportIdToLoad = reportId, onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.Atterberg.route) {
            AtterbergLimitsScreenImproved(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.CBR.route) {
            CBRTestScreenImproved(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.Proctor.route) {
            ProctorScreenImproved(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(route = Screen.SpecificGravity.route, arguments = Screen.SpecificGravity.arguments) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId")
            val gsTypeStr = backStackEntry.arguments?.getString("gsType") ?: "FINE_SOIL"
            val vm: SpecificGravityViewModel = viewModel(factory = AppViewModelProvider.Factory)
            LaunchedEffect(gsTypeStr) {
                try { vm.initializeWithTestType(GsTestType.valueOf(gsTypeStr)) }
                catch (e: Exception) { vm.initializeWithTestType(GsTestType.FINE_SOIL) }
            }
            SpecificGravityScreen(viewModel = vm, projectViewModel = projectViewModel, reportIdToLoad = reportId, onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.SandCone.route) {
            SandConeScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.Hydrometer.route) {
            HydrometerScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.Permeability.route) {
            PermeabilityScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.DCP.route) {
            DcpScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.MaterialStrength.route) {
            MaterialStrengthScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.FWD.route) {
            FwdScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.AggregateSG.route) {
            AggregateSgScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.UnitWeight.route) {
            UnitWeightScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.DirectShear.route) {
            DirectShearScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.Consolidation.route) {
            ConsolidationScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.Unconfined.route) {
            UnconfinedScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.Triaxial.route) {
            TriaxialScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), onNavigateUp = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.ResilientModulus.route) {
            ResilientModulusScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.OversizeCorrection.route) {
            OversizeCorrectionScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.LAAbrasion.route) {
            LAAbrasionScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.ParticleShape.route) {
            ParticleShapeScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.Soundness.route) {
            SoundnessTestScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.ClayLumps.route) {
            ClayLumpsScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }

        composable(Screen.TestScreen.SandEquivalent.route) {
            SandEquivalentScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory), projectViewModel = projectViewModel, reportIdToLoad = it.arguments?.getString("reportId"), onNavigateBack = { navController.navigateUp() })
        }
    }
}

fun mapAppScreenToRoute(screen: AppScreen, boreholeId: String, reportId: String): String {
    return when (screen) {
        AppScreen.ATTERBERG_LIMITS_TEST -> Screen.TestScreen.Atterberg.createRoute(boreholeId, reportId)
        AppScreen.SIEVE_ANALYSIS -> Screen.SieveAnalysis.createRoute(boreholeId, reportId)
        AppScreen.CBR_TEST -> Screen.TestScreen.CBR.createRoute(boreholeId, reportId)
        AppScreen.PROCTOR_TEST -> Screen.TestScreen.Proctor.createRoute(boreholeId, reportId)
        AppScreen.SPECIFIC_GRAVITY -> Screen.SpecificGravity.createRoute(boreholeId, reportId)
        AppScreen.FIELD_DENSITY -> Screen.TestScreen.SandCone.createRoute(boreholeId, reportId)
        AppScreen.LA_ABRASION_TEST -> Screen.TestScreen.LAAbrasion.createRoute(boreholeId, reportId)
        AppScreen.PARTICLE_SHAPE_TEST -> Screen.TestScreen.ParticleShape.createRoute(boreholeId, reportId)
        AppScreen.SOUNDNESS_TEST -> Screen.TestScreen.Soundness.createRoute(boreholeId, reportId)
        AppScreen.CLAY_LUMPS_TEST -> Screen.TestScreen.ClayLumps.createRoute(boreholeId, reportId)
        AppScreen.SAND_EQUIVALENT_TEST -> Screen.TestScreen.SandEquivalent.createRoute(boreholeId, reportId)
        AppScreen.RESILIENT_MODULUS -> Screen.TestScreen.ResilientModulus.createRoute(boreholeId, reportId)
        AppScreen.OVERSIZE_CORRECTION -> Screen.TestScreen.OversizeCorrection.createRoute(boreholeId, reportId)
        AppScreen.DIRECT_SHEAR -> Screen.TestScreen.DirectShear.createRoute(boreholeId, reportId)
        AppScreen.UNCONFINED_TEST -> Screen.TestScreen.Unconfined.createRoute(boreholeId, reportId)
        AppScreen.TRIAXIAL_TEST -> Screen.TestScreen.Triaxial.createRoute(boreholeId, reportId)
        AppScreen.CONSOLIDATION_TEST -> Screen.TestScreen.Consolidation.createRoute(boreholeId, reportId)
        AppScreen.HYDROMETER -> Screen.TestScreen.Hydrometer.createRoute(boreholeId, reportId)
        AppScreen.PERMEABILITY -> Screen.TestScreen.Permeability.createRoute(boreholeId, reportId)
        AppScreen.DCP -> Screen.TestScreen.DCP.createRoute(boreholeId, reportId)
        AppScreen.MATERIAL_STRENGTH -> Screen.TestScreen.MaterialStrength.createRoute(boreholeId, reportId)
        AppScreen.FWD -> Screen.TestScreen.FWD.createRoute(boreholeId, reportId)
        AppScreen.AGGREGATE_SG -> Screen.TestScreen.AggregateSG.createRoute(boreholeId, reportId)
        AppScreen.AGGREGATE_UNIT_WEIGHT -> Screen.TestScreen.UnitWeight.createRoute(boreholeId, reportId)
        AppScreen.RELATIVE_DENSITY -> Screen.Dashboard.route // Placeholder for now
    }
}