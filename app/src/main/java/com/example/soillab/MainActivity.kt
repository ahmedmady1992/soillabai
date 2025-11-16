package com.example.soillab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.soillab.aggquality.ClayLumpsScreen
import com.example.soillab.aggquality.LAAbrasionScreen
import com.example.soillab.aggquality.ParticleShapeScreen
import com.example.soillab.aggquality.SandEquivalentScreen
import com.example.soillab.aggquality.SoundnessTestScreen
import com.example.soillab.cbr.CBRTestScreenImproved
import com.example.soillab.cbr.CBRViewModel
import com.example.soillab.consolidation.ConsolidationScreen
import com.example.soillab.consolidation.ConsolidationViewModel
import com.example.soillab.correction.OversizeCorrectionScreen
import com.example.soillab.correction.OversizeCorrectionViewModel
import com.example.soillab.data.GsTestType
// ❌ (حذف) استيراد SoilLogic غير مستخدم
// import com.example.soillab.data.SoilLogic
import com.example.soillab.data.SampleType
import com.example.soillab.di.AppViewModelProvider
import com.example.soillab.directshear.DirectShearScreen
import com.example.soillab.directshear.DirectShearViewModel
import com.example.soillab.fielddensity.SandConeScreen
import com.example.soillab.fielddensity.SandConeViewModel
import com.example.soillab.liquidlimittest.AtterbergCoreViewModel
import com.example.soillab.liquidlimittest.AtterbergLimitsScreenImproved
import com.example.soillab.proctor.ProctorScreenImproved
import com.example.soillab.proctor.ProctorViewModel
import com.example.soillab.project.BoreholeDetailsScreen
import com.example.soillab.project.BoreholeViewModel
import com.example.soillab.project.ProjectDetailsScreen
import com.example.soillab.project.ProjectDetailsViewModel
import com.example.soillab.project.ProjectListScreen
import com.example.soillab.project.ProjectViewModel
// ❌ (حذف) استيراد RelativeSandScreen غير مستخدم
// import com.example.soillab.relativesandtest.RelativeSandScreen
import com.example.soillab.reports.ReportsHubScreen
import com.example.soillab.reports.ReportsViewModel
import com.example.soillab.resilientmodulus.ResilientModulusScreen
import com.example.soillab.resilientmodulus.ResilientViewModel
import com.example.soillab.search.SearchScreen
import com.example.soillab.search.SearchViewModel
import com.example.soillab.sieveanalysis.SieveAnalysisScreenImproved
import com.example.soillab.sieveanalysis.SieveAnalysisViewModel
import com.example.soillab.specificgravity.SpecificGravityScreen
import com.example.soillab.specificgravity.SpecificGravityViewModel
import com.example.soillab.triaxial.TriaxialScreen
import com.example.soillab.triaxial.TriaxialViewModel
import com.example.soillab.ui.AppScreen
import com.example.soillab.ui.BootScreen
import com.example.soillab.ui.DashboardScreen
import com.example.soillab.ui.SettingsScreen
import com.example.soillab.ui.TechnicalLibraryScreen
import com.example.soillab.ui.theme.SoilLabTheme
import com.example.soillab.unconfined.UnconfinedScreen
import com.example.soillab.unconfined.UnconfinedViewModel
import com.example.soillab.util.LanguageViewModel
import com.example.soillab.util.LocaleUtils
import com.example.soillab.util.ThemeMode
import com.example.soillab.util.ThemeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val languageViewModel: LanguageViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val themeViewModel: ThemeViewModel = viewModel(factory = AppViewModelProvider.Factory)

            // 🟢 (تصحيح) استخدام .currentLanguage بدلاً من .language
            val language by languageViewModel.currentLanguage.collectAsState()
            // 🟢 (تصحيح) استخدام currentThemeMode وتحديد الثيم
            val themeMode by themeViewModel.currentThemeMode.collectAsState()
            val isDarkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LocaleUtils.setLocale(LocalContext.current, language)

            SoilLabTheme() {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SoilLabApp()
                }
            }
        }
    }
}

@Composable
fun SoilLabApp() {
    val navController = rememberNavController()
    // 🟢 (تصحيح) جلب projectViewModel هنا لاستخدامه في الشاشات المتعددة
    val projectViewModel: ProjectViewModel = viewModel(factory = AppViewModelProvider.Factory)

    NavHost(navController = navController, startDestination = "boot") {
        // --- الشاشات الرئيسية ---
        composable("boot") {
            BootScreen(onBootComplete = {
                navController.navigate("dashboard") {
                    popUpTo("boot") { inclusive = true }
                }
            })
        }
        composable("dashboard") {
            // 🟢 (تصحيح) استدعاء صحيح مع ViewModel و callbacks
            DashboardScreen(
                projectViewModel = projectViewModel, // 🟢 تمرير الـ ViewModel
                onNavigate = { screen, args ->
                    val boreholeId = "NEW_FROM_DASHBOARD" // Placeholder ID
                    val reportId = "new"
                    val route = getRouteForScreen(screen, boreholeId, reportId, args)
                    navController.navigate(route)
                },
                onNavigateToProjectList = { navController.navigate("projectList") },
                onNavigateToBorehole = { boreholeId, projectId ->
                    navController.navigate("boreholeDetails/$boreholeId")
                },
                // 🟢 (إضافة جديدة) تمرير دوال التنقل للبحث والإعدادات
                onNavigateToSearch = { navController.navigate("search") },
                onNavigateToSettings = { navController.navigate("settings") }
            )
        }
        composable("settings") {
            // 🟢 (تصحيح) استدعاء صحيح مع LanguageViewModel
            val languageViewModel: LanguageViewModel = viewModel(factory = AppViewModelProvider.Factory)
            SettingsScreen(languageViewModel = languageViewModel)
        }
        composable("reportsHub") {
            // 🟢 (تصحيح) استدعاء صحيح مع ViewModel وجميع دوال التحميل
            val reportsViewModel: ReportsViewModel = viewModel(factory = AppViewModelProvider.Factory)
            ReportsHubScreen(
                viewModel = reportsViewModel,
                onLoadAtterbergReport = { navController.navigate(getRouteForScreen(AppScreen.ATTERBERG_LIMITS_TEST, "FROM_HUB", it)) },
                onLoadCBRReport = { navController.navigate(getRouteForScreen(AppScreen.CBR_TEST, "FROM_HUB", it)) },
                onLoadSieveReport = { navController.navigate(getRouteForScreen(AppScreen.SIEVE_ANALYSIS, "FROM_HUB", it)) },
                onLoadProctorReport = { navController.navigate(getRouteForScreen(AppScreen.PROCTOR_TEST, "FROM_HUB", it)) },
                onLoadSpecificGravityReport = { navController.navigate(getRouteForScreen(AppScreen.SPECIFIC_GRAVITY, "FROM_HUB", it)) },
                onLoadFieldDensityReport = { navController.navigate(getRouteForScreen(AppScreen.FIELD_DENSITY, "FROM_HUB", it)) },
                onLoadLAAbrasionReport = { navController.navigate(getRouteForScreen(AppScreen.LA_ABRASION_TEST, "FROM_HUB", it)) },
                onLoadParticleShapeReport = { navController.navigate(getRouteForScreen(AppScreen.PARTICLE_SHAPE_TEST, "FROM_HUB", it)) },
                onLoadSoundnessReport = { navController.navigate(getRouteForScreen(AppScreen.SOUNDNESS_TEST, "FROM_HUB", it)) },
                onLoadClayLumpsReport = { navController.navigate(getRouteForScreen(AppScreen.CLAY_LUMPS_TEST, "FROM_HUB", it)) },
                onLoadSandEquivalentReport = { navController.navigate(getRouteForScreen(AppScreen.SAND_EQUIVALENT_TEST, "FROM_HUB", it)) },
                onLoadResilientModulusReport = { navController.navigate(getRouteForScreen(AppScreen.RESILIENT_MODULUS, "FROM_HUB", it)) },
                onLoadOversizeCorrectionReport = { navController.navigate(getRouteForScreen(AppScreen.OVERSIZE_CORRECTION, "FROM_HUB", it)) },
                onLoadDirectShearReport = { navController.navigate(getRouteForScreen(AppScreen.DIRECT_SHEAR, "FROM_HUB", it)) },
                onLoadUnconfinedReport = { navController.navigate(getRouteForScreen(AppScreen.UNCONFINED_TEST, "FROM_HUB", it)) },
                onLoadTriaxialReport = { navController.navigate(getRouteForScreen(AppScreen.TRIAXIAL_TEST, "FROM_HUB", it)) },
                onLoadConsolidationReport = { navController.navigate(getRouteForScreen(AppScreen.CONSOLIDATION_TEST, "FROM_HUB", it)) },
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable("search") {
            // 🟢 (تصحيح) استدعاء صحيح مع ViewModel و callback
            val searchViewModel: SearchViewModel = viewModel(factory = AppViewModelProvider.Factory)
            SearchScreen(
                viewModel = searchViewModel,
                onNavigateToReport = { screen, reportId ->
                    val route = getRouteForScreen(screen, "FROM_SEARCH", reportId)
                    navController.navigate(route)
                }
            )
        }
        composable("techLibrary") {
            // 🟢 (تصحيح) إزالة onNavigateUp غير المستخدم
            TechnicalLibraryScreen()
        }

        // --- شاشات إدارة المشاريع ---
        composable("projectList") {
            // 🟢 (تصحيح) استدعاء صحيح مع ViewModel
            ProjectListScreen(
                viewModel = projectViewModel, // 🟢 استخدام نفس الـ ViewModel الخاص بـ Dashboard
                onNavigateToProject = { projectId ->
                    navController.navigate("projectDetails/$projectId")
                }
            )
        }
        composable(
            route = "projectDetails/{projectId}",
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            // 🟢 (تصحيح) استدعاء ProjectDetailsScreen مع ViewModel
            val projectDetailsViewModel: ProjectDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory)
            // 🟢 (جديد) تمرير projectId إلى ViewModel
            LaunchedEffect(backStackEntry.arguments?.getString("projectId")) {
                backStackEntry.arguments?.getString("projectId")?.let {
                    projectDetailsViewModel.loadProject(it)
                }
            }
            ProjectDetailsScreen(
                viewModel = projectDetailsViewModel, // 🟢 (جديد)
                onNavigateToBorehole = { boreholeId ->
                    navController.navigate("boreholeDetails/$boreholeId")
                },
                onNavigateUp = { navController.navigateUp() }
            )
        }
        composable(
            route = "boreholeDetails/{boreholeId}",
            arguments = listOf(navArgument("boreholeId") { type = NavType.StringType })
        ) { backStackEntry ->
            // 🟢 (تصحيح) استدعاء صحيح لـ BoreholeDetailsScreen
            val boreholeViewModel: BoreholeViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val boreholeId = backStackEntry.arguments?.getString("boreholeId") ?: ""
            BoreholeDetailsScreen(
                viewModel = boreholeViewModel,
                boreholeId = boreholeId,
                onNavigateToTest = { screen, args ->
                    // args هنا هو reportId أو "new"
                    val reportId = args as? String ?: "new"
                    val route = getRouteForScreen(screen, boreholeId, reportId)
                    navController.navigate(route)
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }

        // --- شاشات الاختبارات المعملية والحقلية ---
        // 🟢 (تصحيح) تعريف المسارات (Routes) بشكل صحيح
        val arguments = listOf(
            navArgument("boreholeId") { type = NavType.StringType },
            navArgument("reportId") { type = NavType.StringType }
        )

        composable(
            route = "atterbergScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            val vm: AtterbergCoreViewModel = viewModel(factory = AppViewModelProvider.Factory)
            AtterbergLimitsScreenImproved(
                viewModel = vm,
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "sieveScreen/{boreholeId}/{reportId}?sampleType={sampleType}",
            arguments = arguments + listOf(navArgument("sampleType") {
                type = NavType.StringType
                nullable = true
            })
        ) {
            val vm: SieveAnalysisViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val sampleType = it.arguments?.getString("sampleType")?.let { typeName ->
                try { SampleType.valueOf(typeName) } catch (e: Exception) { SampleType.SOIL }
            } ?: SampleType.SOIL
            // 🟢 (جديد) تهيئة نوع العينة
            LaunchedEffect(sampleType) {
                vm.initializeWithSampleType(sampleType)
            }
            SieveAnalysisScreenImproved(
                viewModel = vm,
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "cbrScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            val vm: CBRViewModel = viewModel(factory = AppViewModelProvider.Factory)
            CBRTestScreenImproved(
                viewModel = vm,
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "proctorScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            val vm: ProctorViewModel = viewModel(factory = AppViewModelProvider.Factory)
            ProctorScreenImproved(
                viewModel = vm,
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "specificGravityScreen/{boreholeId}/{reportId}?gsType={gsType}",
            arguments = arguments + listOf(navArgument("gsType") {
                type = NavType.StringType
                nullable = true
            })
        ) {
            val vm: SpecificGravityViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val gsType = it.arguments?.getString("gsType")?.let { typeName ->
                try { GsTestType.valueOf(typeName) } catch (e: Exception) { GsTestType.FINE_SOIL }
            } ?: GsTestType.FINE_SOIL
            // 🟢 (جديد) تهيئة نوع الاختبار
            LaunchedEffect(gsType) {
                vm.initializeWithTestType(gsType)
            }
            SpecificGravityScreen(
                viewModel = vm,
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "sandConeScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            val vm: SandConeViewModel = viewModel(factory = AppViewModelProvider.Factory)
            SandConeScreen(
                viewModel = vm,
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "resilientModulusScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            val vm: ResilientViewModel = viewModel(factory = AppViewModelProvider.Factory)
            ResilientModulusScreen(
                viewModel = vm,
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "oversizeCorrectionScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            val vm: OversizeCorrectionViewModel = viewModel(factory = AppViewModelProvider.Factory)
            OversizeCorrectionScreen(
                viewModel = vm,
                projectViewModel = projectViewModel,
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "directShearScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            // 🟢 (تصحيح) استدعاء ViewModel الصحيح
            val vm: DirectShearViewModel = viewModel(factory = AppViewModelProvider.Factory)
            DirectShearScreen(
                viewModel = vm,
                onNavigateUp = { navController.navigateUp() }
            )
        }
        composable(
            route = "unconfinedScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            // 🟢 (تصحيح) استدعاء ViewModel الصحيح
            val vm: UnconfinedViewModel = viewModel(factory = AppViewModelProvider.Factory)
            UnconfinedScreen(
                viewModel = vm,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        // --- (إضافة جديدة) مسارات الثلاثي المحاور والانضغاط ---
        composable(
            route = "triaxialScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            // 🟢 (تصحيح) استدعاء ViewModel الصحيح
            val vm: TriaxialViewModel = viewModel(factory = AppViewModelProvider.Factory)
            TriaxialScreen(
                viewModel = vm,
                onNavigateUp = { navController.navigateUp() }
            )
        }
        composable(
            route = "consolidationScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            // 🟢 (تصحيح) استدعاء ViewModel الصحيح
            val vm: ConsolidationViewModel = viewModel(factory = AppViewModelProvider.Factory)
            ConsolidationScreen(
                viewModel = vm,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        // --- شاشات جودة الركام ---
        composable(
            route = "laAbrasionScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            // 🟢 (تصحيح) استدعاء ViewModel الصحيح
            LAAbrasionScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "particleShapeScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            // 🟢 (تصحيح) استدعاء ViewModel الصحيح
            ParticleShapeScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "soundnessScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            // 🟢 (تصحيح) استدعاء ViewModel الصحيح
            SoundnessTestScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "clayLumpsScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            // 🟢 (تصحيح) استدعاء ViewModel الصحيح
            ClayLumpsScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable(
            route = "sandEquivalentScreen/{boreholeId}/{reportId}",
            arguments = arguments
        ) {
            // 🟢 (تصحيح) استدعاء ViewModel الصحيح
            SandEquivalentScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                projectViewModel = projectViewModel,
                reportIdToLoad = it.arguments?.getString("reportId"),
                onNavigateBack = { navController.navigateUp() }
            )
        }

        // --- شاشات (غير مستخدمة حالياً أو قديمة) ---
        // ❌ (حذف) تم إزالة الشاشة غير المستخدمة
        /*
        composable("relativeSand") {
            RelativeSandScreen(onNavigateUp = { navController.navigateUp() })
        }
        */
    }
}

/**
 * 🟢 (جديد) دالة مساعدة لإنشاء المسار (route) الصحيح بناءً على نوع الشاشة.
 */
private fun getRouteForScreen(
    screen: AppScreen,
    boreholeId: String,
    reportId: String,
    args: Any? = null
): String {
    return when (screen) {
        AppScreen.ATTERBERG_LIMITS_TEST -> "atterbergScreen/$boreholeId/$reportId"
        AppScreen.SIEVE_ANALYSIS -> "sieveScreen/$boreholeId/$reportId?sampleType=${args ?: SampleType.SOIL.name}"
        AppScreen.CBR_TEST -> "cbrScreen/$boreholeId/$reportId"
        AppScreen.PROCTOR_TEST -> "proctorScreen/$boreholeId/$reportId"
        AppScreen.SPECIFIC_GRAVITY -> "specificGravityScreen/$boreholeId/$reportId?gsType=${args ?: GsTestType.FINE_SOIL.name}"
        AppScreen.FIELD_DENSITY -> "sandConeScreen/$boreholeId/$reportId"
        AppScreen.LA_ABRASION_TEST -> "laAbrasionScreen/$boreholeId/$reportId"
        AppScreen.PARTICLE_SHAPE_TEST -> "particleShapeScreen/$boreholeId/$reportId"
        AppScreen.SOUNDNESS_TEST -> "soundnessScreen/$boreholeId/$reportId"
        AppScreen.CLAY_LUMPS_TEST -> "clayLumpsScreen/$boreholeId/$reportId"
        AppScreen.SAND_EQUIVALENT_TEST -> "sandEquivalentScreen/$boreholeId/$reportId"
        AppScreen.RESILIENT_MODULUS -> "resilientModulusScreen/$boreholeId/$reportId"
        AppScreen.OVERSIZE_CORRECTION -> "oversizeCorrectionScreen/$boreholeId/$reportId"
        AppScreen.DIRECT_SHEAR -> "directShearScreen/$boreholeId/$reportId"
        AppScreen.UNCONFINED_TEST -> "unconfinedScreen/$boreholeId/$reportId"
        AppScreen.TRIAXIAL_TEST -> "triaxialScreen/$boreholeId/$reportId"
        AppScreen.CONSOLIDATION_TEST -> "consolidationScreen/$boreholeId/$reportId"
        // لا يوجد مسار 'else' لأن AppScreen تضمن أن تكون واحدة من هذه القيم
    }
}