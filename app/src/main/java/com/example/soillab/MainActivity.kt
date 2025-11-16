package com.example.soillab

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.aggquality.*
// ❌ (حذف) حذف الاستيراد القديم
// import com.example.soillab.aggregatehub.AggregateHubScreen
// 🟢 (إضافة جديدة) استيراد شاشة ASTM D4718
import com.example.soillab.correction.OversizeCorrectionScreen
import com.example.soillab.correction.OversizeCorrectionViewModel
import com.example.soillab.cbr.CBRTestScreenImproved
import com.example.soillab.cbr.CBRViewModel
import com.example.soillab.data.GsTestType
import com.example.soillab.data.SampleType
import com.example.soillab.di.AppContainer
import com.example.soillab.di.AppViewModelFactory
import com.example.soillab.fielddensity.SandConeScreen
import com.example.soillab.fielddensity.SandConeViewModel
import com.example.soillab.liquidlimittest.AtterbergCoreViewModel
import com.example.soillab.liquidlimittest.AtterbergLimitsScreenImproved
import com.example.soillab.proctor.ProctorScreenImproved
import com.example.soillab.proctor.ProctorViewModel
import com.example.soillab.project.*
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
import com.example.soillab.ui.BootScreen
import com.example.soillab.ui.DashboardScreen
import com.example.soillab.ui.SettingsScreen
import com.example.soillab.ui.TechnicalLibraryScreen
import com.example.soillab.ui.theme.SoilLabTheme
import com.example.soillab.util.LanguageViewModel
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.soillab.data.reportsDataStore
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

// --- معرفات شاشات التطبيق ---
enum class AppScreen {
    BOOT_SEQUENCE,
    DASHBOARD,
    ATTERBERG_LIMITS_TEST,
    REPORTS_HUB,
    CBR_TEST,
    SETTINGS,
    SIEVE_ANALYSIS,
    PROJECT_LIST,
    PROJECT_DETAILS,
    BOREHOLE_DETAILS,
    PROCTOR_TEST,
    SPECIFIC_GRAVITY,
    FIELD_DENSITY,
    // ❌ (حذف) تم الحذف نهائياً
    LA_ABRASION_TEST,
    PARTICLE_SHAPE_TEST,
    TECHNICAL_LIBRARY,
    SEARCH_HUB,
    SOUNDNESS_TEST,
    CLAY_LUMPS_TEST,
    SAND_EQUIVALENT_TEST,
    RESILIENT_MODULUS,
    OVERSIZE_CORRECTION // 🟢 (إضافة جديدة)
}

// --- ViewModel المركزي للتنقل ---
class AppCoordinatorViewModel : ViewModel() {
    private val _currentScreen = MutableStateFlow(AppScreen.BOOT_SEQUENCE)
    val currentScreen = _currentScreen.asStateFlow()

    private val _reportToEditId = MutableStateFlow<String?>(null)
    val reportToEditId = _reportToEditId.asStateFlow()

    private val _navArgs = MutableStateFlow<Any?>(null)
    val navArgs = _navArgs.asStateFlow()

    fun navigateTo(screen: AppScreen, reportId: String? = null, args: Any? = null) {
        _reportToEditId.value = reportId
        _navArgs.value = args
        _currentScreen.value = screen
    }

    fun clearNavArgs() {
        _navArgs.value = null
    }

    fun onTestFinished(boreholeId: String?) {
        _reportToEditId.value = null
        navigateTo(AppScreen.BOREHOLE_DETAILS, args = boreholeId)
    }

    fun goBack() {
        // 🟢 (تعديل) تبسيط منطق الرجوع
        // الآن جميع شاشات الاختبار تعود إلى لوحة التحكم
        when (_currentScreen.value) {
            AppScreen.ATTERBERG_LIMITS_TEST, AppScreen.CBR_TEST, AppScreen.SIEVE_ANALYSIS,
            AppScreen.PROCTOR_TEST, AppScreen.SPECIFIC_GRAVITY, AppScreen.FIELD_DENSITY,
            AppScreen.LA_ABRASION_TEST, AppScreen.PARTICLE_SHAPE_TEST,
            AppScreen.SOUNDNESS_TEST, AppScreen.CLAY_LUMPS_TEST, AppScreen.SAND_EQUIVALENT_TEST,
            AppScreen.RESILIENT_MODULUS, AppScreen.OVERSIZE_CORRECTION // 🟢 (إضافة جديدة)
                // ❌ (حذف) AGGREGATE_HUB
                -> navigateTo(AppScreen.DASHBOARD) // 🟢 تغيير: الذهاب إلى لوحة التحكم

            AppScreen.BOREHOLE_DETAILS -> {
                // 🟢 (إصلاح) استخراج ID المشروع من الـ Pair
                val navData = _navArgs.value as? Pair<String, String>
                val projectId = navData?.second // <-- هذا هو ID المشروع
                navigateTo(AppScreen.PROJECT_DETAILS, args = projectId)
            }
            AppScreen.PROJECT_DETAILS -> navigateTo(AppScreen.PROJECT_LIST)

            AppScreen.REPORTS_HUB, AppScreen.TECHNICAL_LIBRARY, AppScreen.SETTINGS, AppScreen.SEARCH_HUB,
            AppScreen.PROJECT_LIST -> navigateTo(AppScreen.DASHBOARD)
            else -> {}
        }
    }
}

// --- نقطة الدخول الرئيسية للتطبيق ---
class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer
    private val languageViewModel: LanguageViewModel by viewModels {
        ViewModelProvider.AndroidViewModelFactory(application)
    }

    override fun attachBaseContext(newBase: Context) {
        val language = runBlocking {
            val LANGUAGE_KEY = stringPreferencesKey("app_language")
            val dataStore = newBase.applicationContext.reportsDataStore
            dataStore.data
                .map { preferences ->
                    preferences[LANGUAGE_KEY]
                }
                .firstOrNull()
                ?: Locale.getDefault().language.takeIf { it == "ar" } ?: "en"
        }
        super.attachBaseContext(newBase.wrapInLocale(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appContainer = AppContainer(applicationContext)
        setContent {
            val currentLanguage by languageViewModel.currentLanguage.collectAsState()

            SoilLabTheme {
                SoilLabApp(appContainer = appContainer, languageViewModel = languageViewModel)
            }
        }
    }
}

// --- الواجهة الرئيسية للتطبيق ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoilLabApp(appContainer: AppContainer, languageViewModel: LanguageViewModel) {
    val coordinatorViewModel: AppCoordinatorViewModel = viewModel()
    val currentScreen by coordinatorViewModel.currentScreen.collectAsState()
    val reportIdToEdit by coordinatorViewModel.reportToEditId.collectAsState()
    val navArgs by coordinatorViewModel.navArgs.collectAsState()
    val context = LocalContext.current
    val factory = appContainer.viewModelFactory

    // --- ViewModels ---
    val atterbergViewModel: AtterbergCoreViewModel = viewModel(factory = factory)
    val cbrViewModel: CBRViewModel = viewModel(factory = factory)
    val sieveViewModel: SieveAnalysisViewModel = viewModel(factory = factory)
    val reportsViewModel: ReportsViewModel = viewModel(factory = factory)
    val proctorViewModel: ProctorViewModel = viewModel(factory = factory)
    val gsViewModel: SpecificGravityViewModel = viewModel(factory = factory)
    val sandConeViewModel: SandConeViewModel = viewModel(factory = factory)
    val laAbrasionViewModel: LAAbrasionViewModel = viewModel(factory = factory)
    val particleShapeViewModel: ParticleShapeViewModel = viewModel(factory = factory)
    val soundnessViewModel: SoundnessViewModel = viewModel(factory = factory)
    val clayLumpsViewModel: ClayLumpsViewModel = viewModel(factory = factory)
    val sandEquivalentViewModel: SandEquivalentViewModel = viewModel(factory = factory)
    val searchViewModel: SearchViewModel = viewModel(factory = factory)
    val resilientViewModel: ResilientViewModel = viewModel(factory = factory)
    val projectViewModel: ProjectViewModel = viewModel(factory = factory)
    // 🟢 (جديد) جلب الـ ViewModel الصحيح
    val projectDetailsViewModel: ProjectDetailsViewModel = viewModel(factory = factory)
    val boreholeViewModel: BoreholeViewModel = viewModel(factory = factory)
    // 🟢 (إضافة جديدة)
    val oversizeViewModel: OversizeCorrectionViewModel = viewModel(factory = factory)

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()


    // --- رسائل المستخدم ---
    fun showMessageResId(messageResId: Int?) {
        messageResId?.let { resId ->
            scope.launch {
                try {
                    snackbarHostState.showSnackbar(context.getString(resId))
                } catch (e: Exception) {
                    Log.e("SoilLabApp", "Error showing snackbar", e)
                    snackbarHostState.showSnackbar("An unexpected error occurred.")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        listOf(
            atterbergViewModel.userMessage,
            cbrViewModel.userMessage,
            sieveViewModel.userMessage,
            proctorViewModel.userMessage,
            gsViewModel.userMessage,
            sandConeViewModel.userMessage,
            laAbrasionViewModel.userMessage,
            particleShapeViewModel.userMessage,
            soundnessViewModel.userMessage,
            clayLumpsViewModel.userMessage,
            sandEquivalentViewModel.userMessage,
            resilientViewModel.userMessage,
            oversizeViewModel.userMessage // 🟢 (إضافة جديدة)
        ).forEach { flow -> flow.collect { showMessageResId(it) } }
    }

    // --- الانتقال التلقائي بعد الـ Boot ---
    LaunchedEffect(Unit) {
        delay(2500L)
        if (coordinatorViewModel.currentScreen.value == AppScreen.BOOT_SEQUENCE) {
            coordinatorViewModel.navigateTo(AppScreen.DASHBOARD)
        }
    }

    // --- BackHandler ---
    BackHandler(enabled = currentScreen != AppScreen.DASHBOARD && currentScreen != AppScreen.BOOT_SEQUENCE) {
        coordinatorViewModel.goBack()
    }


    // --- Scaffold ---
    Scaffold(
        topBar = {
            if (currentScreen != AppScreen.BOOT_SEQUENCE) {
                DynamicTopAppBar(
                    currentScreen = currentScreen,
                    onSave = {
                        // 🟢 (تعديل) استدعاء saveReport() بدون معاملات
                        when (currentScreen) {
                            AppScreen.ATTERBERG_LIMITS_TEST -> atterbergViewModel.saveReport()
                            AppScreen.CBR_TEST -> cbrViewModel.saveReport()
                            AppScreen.SIEVE_ANALYSIS -> sieveViewModel.saveReport()
                            AppScreen.PROCTOR_TEST -> proctorViewModel.saveReport()
                            AppScreen.SPECIFIC_GRAVITY -> gsViewModel.saveReport()
                            AppScreen.FIELD_DENSITY -> sandConeViewModel.saveReport()
                            AppScreen.LA_ABRASION_TEST -> laAbrasionViewModel.saveReport()
                            AppScreen.PARTICLE_SHAPE_TEST -> particleShapeViewModel.saveReport()
                            AppScreen.SOUNDNESS_TEST -> soundnessViewModel.saveReport()
                            AppScreen.CLAY_LUMPS_TEST -> clayLumpsViewModel.saveReport()
                            AppScreen.SAND_EQUIVALENT_TEST -> sandEquivalentViewModel.saveReport()
                            AppScreen.RESILIENT_MODULUS -> resilientViewModel.saveReport()
                            AppScreen.OVERSIZE_CORRECTION -> oversizeViewModel.saveReport() // 🟢 (إضافة جديدة)
                            else -> {}
                        }
                    },
                    onNavigateBack = { coordinatorViewModel.goBack() },
                    onNavigateToSearch = { coordinatorViewModel.navigateTo(AppScreen.SEARCH_HUB) },
                    onNavigateToSettings = { coordinatorViewModel.navigateTo(AppScreen.SETTINGS) }
                )
            }
        },
        bottomBar = {
            val mainScreens = listOf(AppScreen.DASHBOARD, AppScreen.PROJECT_LIST, AppScreen.REPORTS_HUB, AppScreen.TECHNICAL_LIBRARY)
            if (currentScreen != AppScreen.BOOT_SEQUENCE && currentScreen in mainScreens) {
                BottomNavigationBar(currentScreen = currentScreen) { screen, _ ->
                    coordinatorViewModel.navigateTo(screen)
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(top = 16.dp)
                .background(
                    MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                )
        ) {
            Crossfade(targetState = currentScreen, animationSpec = tween(500), label = "screen_crossfade") { screen ->
                val currentNavArgs = navArgs
                // 🟢 (تعديل) لم نعد بحاجة لـ currentBoreholeId هنا
                // val currentBoreholeId = currentNavArgs as? String
                when (screen) {
                    AppScreen.BOOT_SEQUENCE -> BootScreen()
                    AppScreen.DASHBOARD -> {
                        DashboardScreen(
                            projectViewModel = projectViewModel,
                            onNavigate = { destScreen, args ->
                                // 🟢 (تعديل) الانتقال مباشرة إلى الاختبار
                                coordinatorViewModel.navigateTo(destScreen, null, args)
                            },
                            onNavigateToProjectList = { coordinatorViewModel.navigateTo(AppScreen.PROJECT_LIST) },
                            // 🟢 (إصلاح) تغيير الدالة لتمرير Pair
                            onNavigateToBorehole = { boreholeId, projectId ->
                                coordinatorViewModel.navigateTo(AppScreen.BOREHOLE_DETAILS, args = boreholeId to projectId)
                            }
                        )
                    }
                    // --- اختبارات ---
                    AppScreen.ATTERBERG_LIMITS_TEST -> AtterbergLimitsScreenImproved(
                        viewModel = atterbergViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.CBR_TEST -> CBRTestScreenImproved(
                        viewModel = cbrViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.SIEVE_ANALYSIS -> {
                        LaunchedEffect(reportIdToEdit, currentNavArgs) {
                            if (reportIdToEdit != null) {
                                sieveViewModel.loadReportForEditing(reportIdToEdit)
                            } else if (currentNavArgs is SampleType) {
                                sieveViewModel.initializeWithSampleType(currentNavArgs)
                                coordinatorViewModel.clearNavArgs()
                            } else {
                                sieveViewModel.loadReportForEditing(null)
                            }
                        }
                        SieveAnalysisScreenImproved(
                            viewModel = sieveViewModel,
                            projectViewModel = projectViewModel, // 🟢 إضافة
                            reportIdToLoad = reportIdToEdit, // 🟢 تمرير
                            onNavigateBack = { coordinatorViewModel.goBack() }
                        )
                    }
                    AppScreen.PROCTOR_TEST -> ProctorScreenImproved(
                        viewModel = proctorViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.SPECIFIC_GRAVITY -> {
                        LaunchedEffect(reportIdToEdit, currentNavArgs) {
                            if (reportIdToEdit != null) {
                                gsViewModel.loadReportForEditing(reportIdToEdit)
                            } else if (currentNavArgs is GsTestType) {
                                gsViewModel.initializeWithTestType(currentNavArgs)
                                coordinatorViewModel.clearNavArgs()
                            } else {
                                gsViewModel.loadReportForEditing(null)
                            }
                        }
                        SpecificGravityScreen(
                            viewModel = gsViewModel,
                            projectViewModel = projectViewModel, // 🟢 إضافة
                            reportIdToLoad = reportIdToEdit, // 🟢 تمرير
                            onNavigateBack = { coordinatorViewModel.goBack() }
                        )
                    }
                    AppScreen.FIELD_DENSITY -> SandConeScreen(
                        viewModel = sandConeViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    // --- اختبارات المجاميع ---
                    // ❌ (حذف) تم الحذف نهائياً
                    AppScreen.LA_ABRASION_TEST -> LAAbrasionScreen(
                        viewModel = laAbrasionViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.PARTICLE_SHAPE_TEST -> ParticleShapeScreen(
                        viewModel = particleShapeViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.SOUNDNESS_TEST -> SoundnessTestScreen(
                        viewModel = soundnessViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.CLAY_LUMPS_TEST -> ClayLumpsScreen(
                        viewModel = clayLumpsViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.SAND_EQUIVALENT_TEST -> SandEquivalentScreen(
                        viewModel = sandEquivalentViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.RESILIENT_MODULUS -> ResilientModulusScreen(
                        viewModel = resilientViewModel,
                        projectViewModel = projectViewModel, // 🟢 إضافة
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    // 🟢 (إضافة جديدة)
                    AppScreen.OVERSIZE_CORRECTION -> {
                        LaunchedEffect(reportIdToEdit, currentNavArgs) {
                            oversizeViewModel.loadReportForEditing(reportIdToEdit)
                        }
                        OversizeCorrectionScreen(
                            viewModel = oversizeViewModel,
                            projectViewModel = projectViewModel,
                            onNavigateBack = { coordinatorViewModel.goBack() }
                        )
                    }
                    // --- شاشات أخرى ---
                    AppScreen.REPORTS_HUB -> ReportsHubScreen(
                        viewModel = reportsViewModel,
                        onLoadAtterbergReport = { id -> coordinatorViewModel.navigateTo(AppScreen.ATTERBERG_LIMITS_TEST, id) },
                        onLoadCBRReport = { id -> coordinatorViewModel.navigateTo(AppScreen.CBR_TEST, id) },
                        onLoadSieveReport = { id -> coordinatorViewModel.navigateTo(AppScreen.SIEVE_ANALYSIS, id) },
                        onLoadProctorReport = { id -> coordinatorViewModel.navigateTo(AppScreen.PROCTOR_TEST, id) },
                        onLoadSpecificGravityReport = { id -> coordinatorViewModel.navigateTo(AppScreen.SPECIFIC_GRAVITY, id) },
                        onLoadFieldDensityReport = { id -> coordinatorViewModel.navigateTo(AppScreen.FIELD_DENSITY, id) },
                        onLoadLAAbrasionReport = { id -> coordinatorViewModel.navigateTo(AppScreen.LA_ABRASION_TEST, id) },
                        onLoadParticleShapeReport = { id -> coordinatorViewModel.navigateTo(AppScreen.PARTICLE_SHAPE_TEST, id) },
                        onLoadSoundnessReport = { id -> coordinatorViewModel.navigateTo(AppScreen.SOUNDNESS_TEST, id) },
                        onLoadClayLumpsReport = { id -> coordinatorViewModel.navigateTo(AppScreen.CLAY_LUMPS_TEST, id) },
                        onLoadSandEquivalentReport = { id -> coordinatorViewModel.navigateTo(AppScreen.SAND_EQUIVALENT_TEST, id) },
                        onLoadResilientModulusReport = { id -> coordinatorViewModel.navigateTo(AppScreen.RESILIENT_MODULUS, id) },
                        onLoadOversizeCorrectionReport = { id -> coordinatorViewModel.navigateTo(AppScreen.OVERSIZE_CORRECTION, id) }, // 🟢 (إضافة جديدة)
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.TECHNICAL_LIBRARY -> TechnicalLibraryScreen()
                    AppScreen.SEARCH_HUB -> SearchScreen(
                        viewModel = searchViewModel,
                        onNavigateToReport = { screen, id -> coordinatorViewModel.navigateTo(screen, id) }
                    )
                    AppScreen.SETTINGS -> SettingsScreen(languageViewModel = languageViewModel)
                    // --- إدارة المشاريع ---
                    AppScreen.PROJECT_LIST -> ProjectListScreen(
                        viewModel = projectViewModel,
                        onNavigateToProject = { id -> coordinatorViewModel.navigateTo(AppScreen.PROJECT_DETAILS, args = id) }
                    )
                    AppScreen.PROJECT_DETAILS -> {
                        val projectId = currentNavArgs as? String
                        if (projectId != null) {
                            ProjectDetailsScreen(
                                // 🟢 (تعديل) استخدام الـ ViewModel الصحيح
                                viewModel = projectDetailsViewModel,
                                projectId = projectId,
                                // 🟢 (إصلاح) تمرير Pair (boreholeId, projectId) عند النقر
                                onNavigateToBorehole = { boreholeId ->
                                    coordinatorViewModel.navigateTo(AppScreen.BOREHOLE_DETAILS, args = boreholeId to projectId)
                                },
                                onNavigateBack = { coordinatorViewModel.goBack() }
                            )
                        } else {
                            ErrorScreen(R.string.error_project_id_missing) { coordinatorViewModel.navigateTo(AppScreen.DASHBOARD) }
                        }
                    }
                    AppScreen.BOREHOLE_DETAILS -> {
                        // 🟢 (إصلاح) قراءة الـ Pair بدلاً من String
                        val navData = currentNavArgs as? Pair<String, String>
                        val boreholeId = navData?.first
                        val projectId = navData?.second // <-- ID المشروع (للرجوع)

                        if (boreholeId != null && projectId != null) { // 🟢 التحقق من كلاهما
                            BoreholeDetailsScreen(
                                viewModel = boreholeViewModel,
                                boreholeId = boreholeId,
                                //  🟢  (تصحيح) إضافة المعلمة المفقودة
                                onNavigateToTest = { screen, args -> coordinatorViewModel.navigateTo(screen, null, args ?: boreholeId) },
                                // 🟢 (إصلاح) استدعاء goBack() القياسي بدلاً من دالة مخصصة
                                // لأننا أصلحنا goBack() ليعمل بشكل صحيح
                                onNavigateBack = { coordinatorViewModel.goBack() }
                            )
                        } else {
                            // 🟢 (جديد) معالجة خطأ (إذا لم يتم العثور على projectId)
                            ErrorScreen(R.string.error_project_id_missing) { coordinatorViewModel.navigateTo(AppScreen.DASHBOARD) }
                        }
                    }
                }
            }
        }
    }
}

// --- شاشة خطأ عامة ---
@Composable
fun ErrorScreen(messageResId: Int, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(messageResId), color = MaterialTheme.colorScheme.error)
            LaunchedEffect(Unit) {
                delay(2000)
                onRetry()
            }
        }
    }
}

// --- الشريط العلوي ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicTopAppBar(
    currentScreen: AppScreen,
    onSave: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val isTestScreen = currentScreen in listOf(
        AppScreen.ATTERBERG_LIMITS_TEST, AppScreen.CBR_TEST, AppScreen.SIEVE_ANALYSIS,
        AppScreen.PROCTOR_TEST, AppScreen.SPECIFIC_GRAVITY, AppScreen.FIELD_DENSITY,
        AppScreen.LA_ABRASION_TEST, AppScreen.PARTICLE_SHAPE_TEST,
        AppScreen.SOUNDNESS_TEST, AppScreen.CLAY_LUMPS_TEST,
        AppScreen.SAND_EQUIVALENT_TEST, AppScreen.RESILIENT_MODULUS,
        AppScreen.OVERSIZE_CORRECTION // 🟢 (إضافة جديدة)
    )
    val isDashboard = currentScreen == AppScreen.DASHBOARD
    val title = when (currentScreen) {
        AppScreen.DASHBOARD -> stringResource(R.string.dashboard_title)
        AppScreen.REPORTS_HUB -> stringResource(R.string.reports_hub_title)
        AppScreen.TECHNICAL_LIBRARY -> stringResource(R.string.technical_library)
        AppScreen.SEARCH_HUB -> stringResource(R.string.search_hub_title)
        AppScreen.SETTINGS -> stringResource(R.string.settings_title)
        AppScreen.ATTERBERG_LIMITS_TEST -> stringResource(R.string.atterberg_title)
        AppScreen.CBR_TEST -> stringResource(R.string.cbr_title)
        AppScreen.SIEVE_ANALYSIS -> stringResource(R.string.sieve_title)
        AppScreen.PROCTOR_TEST -> stringResource(R.string.proctor_title)
        AppScreen.SPECIFIC_GRAVITY -> stringResource(R.string.gs_title)
        AppScreen.FIELD_DENSITY -> stringResource(R.string.sandcone_title)
        // ❌ (حذف)
        // AppScreen.AGGREGATE_HUB -> stringResource(R.string.aggregate_tests_title)
        AppScreen.LA_ABRASION_TEST -> stringResource(R.string.agg_la_abrasion_title)
        AppScreen.PARTICLE_SHAPE_TEST -> stringResource(R.string.particle_shape_title)
        AppScreen.SOUNDNESS_TEST -> stringResource(R.string.soundness_title)
        AppScreen.CLAY_LUMPS_TEST -> stringResource(R.string.clay_lumps_title)
        AppScreen.SAND_EQUIVALENT_TEST -> stringResource(R.string.sand_equivalent_title)
        AppScreen.RESILIENT_MODULUS -> stringResource(R.string.mr_title)
        AppScreen.PROJECT_LIST -> stringResource(R.string.projects_list_title)
        AppScreen.PROJECT_DETAILS -> stringResource(R.string.project_details_title)
        AppScreen.BOREHOLE_DETAILS -> stringResource(R.string.borehole_details_title)
        AppScreen.OVERSIZE_CORRECTION -> "ASTM D4718" // 🟢 (إضافة جديدة) - (نص جديد مطلوب)
        else -> ""
    }
    TopAppBar(
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            if (isDashboard) {
                Icon(Icons.Default.Grain, contentDescription = "Logo", modifier = Modifier.padding(start = 12.dp), tint = MaterialTheme.colorScheme.primary)
            } else {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            }
        },
        actions = {
            if (isDashboard) {
                IconButton(onClick = onNavigateToSearch) {
                    Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.search_hub_title))
                }
                IconButton(onClick = onNavigateToSettings) {
                    Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings_title))
                }
            }
            if (isTestScreen) {
                IconButton(onClick = onSave) {
                    Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save))
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

// --- الشريط السفلي ---
@Composable
fun BottomNavigationBar(currentScreen: AppScreen, onNavigate: (AppScreen, String?) -> Unit) {
    val items = listOf(
        BottomNavItem(AppScreen.DASHBOARD, Icons.Default.Dashboard, stringResource(R.string.dashboard_title)),
        BottomNavItem(AppScreen.PROJECT_LIST, Icons.Default.Domain, stringResource(R.string.projects_title)),
        BottomNavItem(AppScreen.REPORTS_HUB, Icons.Default.Article, stringResource(R.string.reports_hub_title_short)),
        BottomNavItem(AppScreen.TECHNICAL_LIBRARY, Icons.Filled.LibraryBooks, stringResource(R.string.technical_library))
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        items.forEach { item ->
            val isSelected = currentScreen == item.screen
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = item.title) },
                label = { Text(item.title) },
                selected = isSelected,
                onClick = { onNavigate(item.screen, null) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
            )
        }
    }
}

data class BottomNavItem(val screen: AppScreen, val icon: ImageVector, val title: String)

// --- تغيير اللغة ---
fun Context.wrapInLocale(language: String): ContextWrapper {
    val config = resources.configuration
    val locale = Locale(language)
    Locale.setDefault(locale)
    config.setLocale(locale)
    val context = createConfigurationContext(config)
    return ContextWrapper(context)
}