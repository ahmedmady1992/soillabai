package com.example.soillab.ui.navigation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.soillab.aggregate.AggregateSgScreen
import com.example.soillab.aggregate.AggregateSgViewModel
import com.example.soillab.aggregate.UnitWeightScreen
import com.example.soillab.aggregate.UnitWeightViewModel
import com.example.soillab.aggquality.*
import com.example.soillab.cbr.CBRTestScreenImproved
import com.example.soillab.cbr.CBRViewModel
import com.example.soillab.consolidation.ConsolidationScreen
import com.example.soillab.consolidation.ConsolidationViewModel
import com.example.soillab.correction.OversizeCorrectionScreen
import com.example.soillab.correction.OversizeCorrectionViewModel
import com.example.soillab.dcp.DcpScreen
import com.example.soillab.dcp.DcpViewModel
import com.example.soillab.directshear.DirectShearScreen
import com.example.soillab.directshear.DirectShearViewModel
import com.example.soillab.fielddensity.SandConeScreen
import com.example.soillab.fielddensity.SandConeViewModel
import com.example.soillab.fwd.FwdScreen
import com.example.soillab.fwd.FwdViewModel
import com.example.soillab.hydrometer.HydrometerScreen
import com.example.soillab.hydrometer.HydrometerViewModel
import com.example.soillab.liquidlimittest.AtterbergLimitsScreenImproved
import com.example.soillab.liquidlimittest.AtterbergCoreViewModel
import com.example.soillab.permeability.PermeabilityScreen
import com.example.soillab.permeability.PermeabilityViewModel
import com.example.soillab.proctor.ProctorScreenImproved
import com.example.soillab.proctor.ProctorViewModel
import com.example.soillab.project.BoreholeDetailsScreen
import com.example.soillab.project.BoreholeViewModel
import com.example.soillab.project.ProjectDetailsScreen
import com.example.soillab.project.ProjectDetailsViewModel
import com.example.soillab.project.ProjectListScreen
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.reports.ReportsHubScreen
import com.example.soillab.reports.ReportsViewModel
import com.example.soillab.resilientmodulus.ResilientModulusScreen
import com.example.soillab.resilientmodulus.ResilientViewModel
import com.example.soillab.search.SearchScreen
import com.example.soillab.search.SearchViewModel
import com.example.soillab.sieveanalysis.SampleType
import com.example.soillab.sieveanalysis.SieveAnalysisScreenImproved
import com.example.soillab.sieveanalysis.SieveAnalysisViewModel
import com.example.soillab.specificgravity.GsTestType
import com.example.soillab.specificgravity.SpecificGravityScreen
import com.example.soillab.specificgravity.SpecificGravityViewModel
import com.example.soillab.strength.MaterialStrengthScreen
import com.example.soillab.strength.MaterialStrengthViewModel
import com.example.soillab.triaxial.TriaxialScreen
import com.example.soillab.triaxial.TriaxialViewModel
import com.example.soillab.ui.BootScreen
import com.example.soillab.ui.DashboardScreen
import com.example.soillab.ui.SettingsScreen
import com.example.soillab.ui.TechnicalLibraryScreen
import com.example.soillab.unconfined.UnconfinedScreen
import com.example.soillab.unconfined.UnconfinedViewModel

@Composable
fun AppNavigation(
    navController: NavHostController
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
            val projectViewModel: ProjectViewModel = hiltViewModel()

            DashboardScreen(
                projectViewModel = projectViewModel,
                onTestClick = { routeString ->
                    try {
                        // تحويل النص (اسم الـ Enum) المستلم من TestGridComponent إلى كائن AppScreen
                        // ملاحظة: تأكد من أن AppScreen هو Enum المعرف في Screen.kt
                        val screen = AppScreen.valueOf(routeString)
                        // 🟢 استخدام دالة المساعدة المعرفة في الأسفل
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

                // Callbacks للتوافق (يستحسن استبدالها بـ onTestClick الموحد)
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
            SettingsScreen(languageViewModel = hiltViewModel())
        }

        composable(Screen.ProjectList.route) {
            val projectViewModel: ProjectViewModel = hiltViewModel()
            ProjectListScreen(
                viewModel = projectViewModel,
                onNavigateToProject = { projectId -> navController.navigate(Screen.ProjectDetails.createRoute(projectId)) }
            )
        }

        composable(Screen.ReportsHub.route) {
            val reportsViewModel: ReportsViewModel = hiltViewModel()
            ReportsHubScreen(
                viewModel = reportsViewModel,
                // 🟢 استخدام دالة المساعدة هنا أيضاً
                onLoadAtterbergReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.ATTERBERG_LIMITS_TEST, "FROM_HUB", id)) },
                onLoadCBRReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.CBR_TEST, "FROM_HUB", id)) },
                onLoadSieveReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.SIEVE_ANALYSIS, "FROM_HUB", id)) },
                onLoadProctorReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.PROCTOR_TEST, "FROM_HUB", id)) },
                onLoadSpecificGravityReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.SPECIFIC_GRAVITY, "FROM_HUB", id)) },
                onLoadFieldDensityReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.FIELD_DENSITY, "FROM_HUB", id)) },
                onLoadLAAbrasionReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.LA_ABRASION_TEST, "FROM_HUB", id)) },
                onLoadParticleShapeReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.PARTICLE_SHAPE_TEST, "FROM_HUB", id)) },
                onLoadSoundnessReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.SOUNDNESS_TEST, "FROM_HUB", id)) },
                onLoadClayLumpsReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.CLAY_LUMPS_TEST, "FROM_HUB", id)) },
                onLoadSandEquivalentReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.SAND_EQUIVALENT_TEST, "FROM_HUB", id)) },
                onLoadResilientModulusReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.RESILIENT_MODULUS, "FROM_HUB", id)) },
                onLoadOversizeCorrectionReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.OVERSIZE_CORRECTION, "FROM_HUB", id)) },
                onLoadDirectShearReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.DIRECT_SHEAR, "FROM_HUB", id)) },
                onLoadUnconfinedReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.UNCONFINED_TEST, "FROM_HUB", id)) },
                onLoadTriaxialReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.TRIAXIAL_TEST, "FROM_HUB", id)) },
                onLoadConsolidationReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.CONSOLIDATION_TEST, "FROM_HUB", id)) },
                onLoadHydrometerReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.HYDROMETER, "FROM_HUB", id)) },
                onLoadPermeabilityReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.PERMEABILITY, "FROM_HUB", id)) },
                onLoadDcpReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.DCP, "FROM_HUB", id)) },
                onLoadMaterialStrengthReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.MATERIAL_STRENGTH, "FROM_HUB", id)) },
                onLoadFwdReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.FWD, "FROM_HUB", id)) },
                onLoadAggregateSgReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.AGGREGATE_SG, "FROM_HUB", id)) },
                onLoadUnitWeightReport = { id -> navController.navigate(mapAppScreenToRoute(AppScreen.AGGREGATE_UNIT_WEIGHT, "FROM_HUB", id)) },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.Search.route) {
            SearchScreen(
                viewModel = hiltViewModel<SearchViewModel>(),
                onNavigateToReport = { screen, reportId ->
                    // 🟢 استخدام دالة المساعدة
                    val route = mapAppScreenToRoute(screen, "FROM_SEARCH", reportId)
                    navController.navigate(route)
                }
            )
        }

        composable(Screen.TechLibrary.route) { TechnicalLibraryScreen() }

        // --- تفاصيل المشاريع والجسات ---

        composable(route = Screen.ProjectDetails.route, arguments = Screen.ProjectDetails.arguments) {
            val vm: ProjectDetailsViewModel = hiltViewModel()
            ProjectDetailsScreen(
                viewModel = vm,
                onNavigateToBorehole = { boreholeId -> navController.navigate(Screen.BoreholeDetails.createRoute(boreholeId)) },
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(route = Screen.BoreholeDetails.route, arguments = Screen.BoreholeDetails.arguments) { backStackEntry ->
            val boreholeId = backStackEntry.arguments?.getString("boreholeId") ?: ""
            val vm: BoreholeViewModel = hiltViewModel()
            BoreholeDetailsScreen(
                viewModel = vm,
                boreholeId = boreholeId,
                onNavigateToTest = { screen, args ->
                    val reportId = args as? String ?: "new"
                    // 🟢 استخدام دالة المساعدة
                    // ملاحظة: 'screen' هنا من نوع AppScreen (Enum)
                    if (screen is AppScreen) {
                        val route = mapAppScreenToRoute(screen, boreholeId, reportId)
                        navController.navigate(route)
                    }
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        // --- شاشات الاختبارات ---

        composable(route = Screen.SieveAnalysis.route, arguments = Screen.SieveAnalysis.arguments) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId")
            val sampleTypeStr = backStackEntry.arguments?.getString("sampleType") ?: "SOIL"
            val vm: SieveAnalysisViewModel = hiltViewModel()
            val projectViewModel: ProjectViewModel = hiltViewModel()

            LaunchedEffect(sampleTypeStr) {
                try { vm.initializeWithSampleType(SampleType.valueOf(sampleTypeStr)) }
                catch (e: Exception) { vm.initializeWithSampleType(SampleType.SOIL) }
            }
            SieveAnalysisScreenImproved(
                viewModel = vm,
                projectViewModel = projectViewModel,
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.Atterberg.route) {
            AtterbergLimitsScreenImproved(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.CBR.route) {
            CBRTestScreenImproved(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.Proctor.route) {
            ProctorScreenImproved(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(route = Screen.SpecificGravity.route, arguments = Screen.SpecificGravity.arguments) { backStackEntry ->
            val reportId = backStackEntry.arguments?.getString("reportId")
            val gsTypeStr = backStackEntry.arguments?.getString("gsType") ?: "FINE_SOIL"
            val vm: SpecificGravityViewModel = hiltViewModel()

            LaunchedEffect(gsTypeStr) {
                try { vm.initializeWithTestType(GsTestType.valueOf(gsTypeStr)) }
                catch (e: Exception) { vm.initializeWithTestType(GsTestType.FINE_SOIL) }
            }
            SpecificGravityScreen(
                viewModel = vm,
                projectViewModel = hiltViewModel(),
                reportIdToLoad = reportId,
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.SandCone.route) {
            SandConeScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.Hydrometer.route) {
            HydrometerScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.Permeability.route) {
            PermeabilityScreen(
                viewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.DCP.route) {
            DcpScreen(
                viewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.MaterialStrength.route) {
            MaterialStrengthScreen(
                viewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.FWD.route) {
            FwdScreen(
                viewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.AggregateSG.route) {
            AggregateSgScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(), // إضافة الـ ViewModel المطلوب
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.UnitWeight.route) {
            UnitWeightScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(), // إضافة الـ ViewModel المطلوب
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.DirectShear.route) {
            DirectShearScreen(
                viewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.Consolidation.route) {
            ConsolidationScreen(
                viewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.Unconfined.route) {
            UnconfinedScreen(
                viewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.Triaxial.route) {
            TriaxialScreen(
                viewModel = hiltViewModel(),
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.ResilientModulus.route) {
            ResilientModulusScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.OversizeCorrection.route) {
            OversizeCorrectionScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.LAAbrasion.route) {
            LAAbrasionScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.ParticleShape.route) {
            ParticleShapeScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.Soundness.route) {
            SoundnessTestScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.ClayLumps.route) {
            ClayLumpsScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        composable(Screen.TestScreen.SandEquivalent.route) {
            SandEquivalentScreen(
                viewModel = hiltViewModel(),
                projectViewModel = hiltViewModel(),
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
    }
}

// 🟢 دالة المساعدة لربط الـ Enum بالمسارات (موجودة في نفس الملف للوصول المباشر)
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
        AppScreen.RELATIVE_DENSITY -> Screen.Dashboard.route // Placeholder
    }
}