package com.example.soillab

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log // استيراد Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack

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
// استيراد الشاشات و ViewModels
import com.example.soillab.aggquality.LAAbrasionScreen
import com.example.soillab.aggquality.LAAbrasionViewModel
import com.example.soillab.aggquality.ParticleShapeScreen
import com.example.soillab.aggquality.ParticleShapeViewModel
// --- (إضافة) استيراد الشاشات الجديدة ---
import com.example.soillab.aggquality.SoundnessTestScreen
import com.example.soillab.aggquality.SoundnessViewModel
import com.example.soillab.aggquality.ClayLumpsScreen
import com.example.soillab.aggquality.ClayLumpsViewModel
import com.example.soillab.aggquality.SandEquivalentScreen
import com.example.soillab.aggquality.SandEquivalentViewModel
// --- (نهاية) ---
import com.example.soillab.aggregatehub.AggregateHubScreen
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
import com.example.soillab.reports.ReportsHubScreen
import com.example.soillab.reports.ReportsViewModel
// --- استيراد شاشة البحث ---
import com.example.soillab.search.SearchScreen
import com.example.soillab.search.SearchViewModel
// --- نهاية ---
import com.example.soillab.sieveanalysis.SieveAnalysisScreenImproved
import com.example.soillab.sieveanalysis.SieveAnalysisViewModel
import com.example.soillab.specificgravity.SpecificGravityScreen
import com.example.soillab.specificgravity.SpecificGravityViewModel
import com.example.soillab.ui.BootScreen
import com.example.soillab.ui.HubScreen
import com.example.soillab.ui.SettingsScreen
// --- استيراد المكتبة الفنية ---
import com.example.soillab.ui.TechnicalLibraryScreen
// --- نهاية ---
import com.example.soillab.ui.theme.SoilLabTheme
import com.example.soillab.util.LanguageViewModel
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
    PROJECTS, // (لم يعد مستخدماً في التنقل الرئيسي)
    PROCTOR_TEST,
    SPECIFIC_GRAVITY,
    FIELD_DENSITY,
    AGGREGATE_HUB,
    LA_ABRASION_TEST,
    PARTICLE_SHAPE_TEST,
    // --- الشاشات الجديدة ---
    TECHNICAL_LIBRARY,
    SEARCH_HUB,
    // --- (إضافة) شاشات جودة الركام الجديدة ---
    SOUNDNESS_TEST,
    CLAY_LUMPS_TEST,
    SAND_EQUIVALENT_TEST
    // --- نهاية ---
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

    fun clearNavArgs() { _navArgs.value = null }
    fun onTestFinished() { _reportToEditId.value = null; navigateTo(AppScreen.REPORTS_HUB) }

    fun goBack() {
        when (_currentScreen.value) {
            AppScreen.ATTERBERG_LIMITS_TEST, AppScreen.CBR_TEST, AppScreen.SIEVE_ANALYSIS,
            AppScreen.PROCTOR_TEST, AppScreen.SPECIFIC_GRAVITY, AppScreen.FIELD_DENSITY,
            AppScreen.LA_ABRASION_TEST, AppScreen.PARTICLE_SHAPE_TEST,
                // --- (إضافة) شاشات الاختبار الجديدة ---
            AppScreen.SOUNDNESS_TEST, AppScreen.CLAY_LUMPS_TEST, AppScreen.SAND_EQUIVALENT_TEST,
                // --- (نهاية) ---
            AppScreen.AGGREGATE_HUB -> navigateTo(AppScreen.DASHBOARD)
            // --- تعديل الرجوع للشاشات الجديدة ---
            AppScreen.REPORTS_HUB, AppScreen.TECHNICAL_LIBRARY, AppScreen.SETTINGS, AppScreen.SEARCH_HUB -> navigateTo(AppScreen.DASHBOARD)
            // --- نهاية التعديل ---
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
        // لا تحاول الوصول إلى languageViewModel هنا
        super.attachBaseContext(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appContainer = AppContainer(applicationContext) // تهيئة حاوية الاعتماديات

        setContent {
            // --- تطبيق اللغة هنا داخل Composable ---
            val currentLanguage by languageViewModel.currentLanguage.collectAsState()
            val localizedContext = remember(currentLanguage) { this.wrapInLocale(currentLanguage) }
            // --- نهاية ---

            // توفير السياق المحلي المترجم للتطبيق
            CompositionLocalProvider(LocalContext provides localizedContext) {
                SoilLabTheme {  // تطبيق الثيم الخاص بالتطبيق
                    SoilLabApp(appContainer = appContainer, languageViewModel = languageViewModel) // بناء واجهة التطبيق الرئيسية
                }
            }
        }
    }
}

// --- الواجهة الرئيسية للتطبيق (Composable) ---
@OptIn(ExperimentalMaterial3Api::class) // لاستخدام مكونات Material3
@Composable
fun SoilLabApp(appContainer: AppContainer, languageViewModel: LanguageViewModel) {
    val coordinatorViewModel: AppCoordinatorViewModel = viewModel() // ViewModel للتنقل
    val currentScreen by coordinatorViewModel.currentScreen.collectAsState()
    val reportIdToEdit by coordinatorViewModel.reportToEditId.collectAsState()
    val context = LocalContext.current
    val factory = appContainer.viewModelFactory // استخدام المصنع من الحاوية

    // تهيئة ViewModels
    val atterbergViewModel: AtterbergCoreViewModel = viewModel(factory = factory)
    val cbrViewModel: CBRViewModel = viewModel(factory = factory)
    val sieveViewModel: SieveAnalysisViewModel = viewModel(factory = factory)
    val reportsViewModel: ReportsViewModel = viewModel(factory = factory)
    val proctorViewModel: ProctorViewModel = viewModel(factory = factory)
    val gsViewModel: SpecificGravityViewModel = viewModel(factory = factory)
    val sandConeViewModel: SandConeViewModel = viewModel(factory = factory)
    val laAbrasionViewModel: LAAbrasionViewModel = viewModel(factory = factory)
    val particleShapeViewModel: ParticleShapeViewModel = viewModel(factory = factory)
    // --- (إضافة) تهيئة ViewModels الجديدة ---
    val soundnessViewModel: SoundnessViewModel = viewModel(factory = factory)
    val clayLumpsViewModel: ClayLumpsViewModel = viewModel(factory = factory)
    val sandEquivalentViewModel: SandEquivalentViewModel = viewModel(factory = factory)
    // --- (نهاية) ---
    // --- تهيئة SearchViewModel ---
    val searchViewModel: SearchViewModel = viewModel(factory = factory)
    // --- نهاية ---

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // دالة موحدة للتعامل مع رسائل (Int? - معرفات الموارد)
    fun showMessageResId(messageResId: Int?) {
        messageResId?.let { resId ->
            scope.launch {
                try {
                    snackbarHostState.showSnackbar(context.getString(resId))
                } catch (e: Exception) {
                    Log.e("SoilLabApp", "Error showing snackbar for resId $resId", e)
                    snackbarHostState.showSnackbar("An unexpected error occurred.")
                }
            }
        }
    }

    // مراقبة الرسائل من جميع ViewModels
    LaunchedEffect(Unit) { atterbergViewModel.userMessage.collect { showMessageResId(it) } }
    LaunchedEffect(Unit) { cbrViewModel.userMessage.collect { showMessageResId(it) } }
    LaunchedEffect(Unit) { sieveViewModel.userMessage.collect { showMessageResId(it) } }
    LaunchedEffect(Unit) { proctorViewModel.userMessage.collect { showMessageResId(it) } }
    LaunchedEffect(Unit) { gsViewModel.userMessage.collect { showMessageResId(it) } }
    LaunchedEffect(Unit) { sandConeViewModel.userMessage.collect { showMessageResId(it) } }
    LaunchedEffect(Unit) { laAbrasionViewModel.userMessage.collect { showMessageResId(it) } }
    LaunchedEffect(Unit) { particleShapeViewModel.userMessage.collect { showMessageResId(it) } }
    // --- (إضافة) مراقبة الرسائل الجديدة ---
    LaunchedEffect(Unit) { soundnessViewModel.userMessage.collect { showMessageResId(it) } }
    LaunchedEffect(Unit) { clayLumpsViewModel.userMessage.collect { showMessageResId(it) } }
    LaunchedEffect(Unit) { sandEquivalentViewModel.userMessage.collect { showMessageResId(it) } }
    // --- (نهاية) ---

    // معالج زر الرجوع المخصص
    BackHandler(enabled = currentScreen != AppScreen.DASHBOARD && currentScreen != AppScreen.BOOT_SEQUENCE) {
        coordinatorViewModel.goBack()
    }

    // تأثير لتأخير الانتقال من شاشة الإقلاع
    LaunchedEffect(Unit) {
        delay(2500L) // تأخير
        if (coordinatorViewModel.currentScreen.value == AppScreen.BOOT_SEQUENCE) { // تحقق إضافي للتأكد
            coordinatorViewModel.navigateTo(AppScreen.DASHBOARD)
        }
    }

    // بناء الهيكل العام للتطبيق (Scaffold)
    Scaffold(
        topBar = {
            if (currentScreen != AppScreen.BOOT_SEQUENCE) {
                DynamicTopAppBar(
                    currentScreen = currentScreen,
                    onSave = {
                        when (currentScreen) {
                            AppScreen.ATTERBERG_LIMITS_TEST -> atterbergViewModel.saveReport()
                            AppScreen.CBR_TEST -> cbrViewModel.saveReport()
                            AppScreen.SIEVE_ANALYSIS -> sieveViewModel.saveReport()
                            AppScreen.PROCTOR_TEST -> proctorViewModel.saveReport()
                            AppScreen.SPECIFIC_GRAVITY -> gsViewModel.saveReport()
                            AppScreen.FIELD_DENSITY -> sandConeViewModel.saveReport()
                            AppScreen.LA_ABRASION_TEST -> laAbrasionViewModel.saveReport()
                            AppScreen.PARTICLE_SHAPE_TEST -> particleShapeViewModel.saveReport()
                            // --- (إضافة) ربط أزرار الحفظ ---
                            AppScreen.SOUNDNESS_TEST -> soundnessViewModel.saveReport()
                            AppScreen.CLAY_LUMPS_TEST -> clayLumpsViewModel.saveReport()
                            AppScreen.SAND_EQUIVALENT_TEST -> sandEquivalentViewModel.saveReport()
                            // --- (نهاية) ---
                            else -> {}
                        }
                    },
                    onNavigateBack = { coordinatorViewModel.goBack() },
                    // --- تمرير دالة الانتقال للبحث ---
                    onNavigateToSearch = { coordinatorViewModel.navigateTo(AppScreen.SEARCH_HUB) },
                    onNavigateToSettings = { coordinatorViewModel.navigateTo(AppScreen.SETTINGS) }
                    // --- نهاية ---
                )
            }
        },
        bottomBar = {
            if (currentScreen != AppScreen.BOOT_SEQUENCE) {
                BottomNavigationBar(currentScreen = currentScreen) { screen, reportId ->
                    coordinatorViewModel.navigateTo(screen, reportId)
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // --- استخدام لون السطح (الأغمق) للخلفية الرئيسية ---
        containerColor = MaterialTheme.colorScheme.surface
        // --- نهاية ---
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                // --- البطاقة الرئيسية (رمادي داكن) ---
                .fillMaxSize()
                .padding(top = 16.dp) // إضافة هامش علوي
                .background(
                    MaterialTheme.colorScheme.background, // (الآن رمادي داكن)
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                )
            // --- نهاية ---
        ) {
            // استخدام Crossfade لتأثير الانتقال بين الشاشات
            Crossfade(targetState = currentScreen, animationSpec = tween(500), label = "screen_crossfade") { screen ->
                when (screen) {
                    AppScreen.BOOT_SEQUENCE -> BootScreen()
                    AppScreen.DASHBOARD -> HubScreen { dest, id ->
                        coordinatorViewModel.navigateTo(dest, id)
                    }
                    AppScreen.ATTERBERG_LIMITS_TEST -> AtterbergLimitsScreenImproved(
                        viewModel = atterbergViewModel,
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.REPORTS_HUB -> ReportsHubScreen(
                        viewModel = reportsViewModel,
                        onLoadAtterbergReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.ATTERBERG_LIMITS_TEST, reportId) },
                        onLoadCBRReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.CBR_TEST, reportId) },
                        onLoadSieveReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.SIEVE_ANALYSIS, reportId) },
                        onLoadProctorReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.PROCTOR_TEST, reportId) },
                        onLoadSpecificGravityReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.SPECIFIC_GRAVITY, reportId) },
                        onLoadFieldDensityReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.FIELD_DENSITY, reportId) },
                        onLoadLAAbrasionReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.LA_ABRASION_TEST, reportId) },
                        onLoadParticleShapeReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.PARTICLE_SHAPE_TEST, reportId) },
                        // --- (إضافة) إصلاح الخطأ الأصلي هنا ---
                        onLoadSoundnessReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.SOUNDNESS_TEST, reportId) },
                        onLoadClayLumpsReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.CLAY_LUMPS_TEST, reportId) },
                        onLoadSandEquivalentReport = { reportId: String -> coordinatorViewModel.navigateTo(AppScreen.SAND_EQUIVALENT_TEST, reportId) },
                        // --- (نهاية) ---
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.CBR_TEST -> CBRTestScreenImproved(
                        viewModel = cbrViewModel,
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.SIEVE_ANALYSIS -> {
                        LaunchedEffect(reportIdToEdit, coordinatorViewModel.navArgs.collectAsState().value) {
                            val args = coordinatorViewModel.navArgs.value
                            if (args is SampleType) {
                                sieveViewModel.initializeWithSampleType(args)
                                coordinatorViewModel.clearNavArgs()
                            } else {
                                sieveViewModel.loadReportForEditing(reportIdToEdit)
                            }
                        }
                        SieveAnalysisScreenImproved(
                            viewModel = sieveViewModel,
                            onNavigateBack = { coordinatorViewModel.goBack() }
                        )
                    }
                    AppScreen.PROCTOR_TEST -> ProctorScreenImproved(
                        viewModel = proctorViewModel,
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.SPECIFIC_GRAVITY -> {
                        LaunchedEffect(reportIdToEdit, coordinatorViewModel.navArgs.collectAsState().value) {
                            val args = coordinatorViewModel.navArgs.value
                            if (args is GsTestType) {
                                gsViewModel.initializeWithTestType(args)
                                coordinatorViewModel.clearNavArgs()
                            } else {
                                gsViewModel.loadReportForEditing(reportIdToEdit)
                            }
                        }
                        SpecificGravityScreen(
                            viewModel = gsViewModel,
                            onNavigateBack = { coordinatorViewModel.goBack() }
                        )
                    }
                    AppScreen.FIELD_DENSITY -> SandConeScreen(
                        viewModel = sandConeViewModel,
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.AGGREGATE_HUB -> AggregateHubScreen { screenNav: AppScreen, args: Any? ->
                        coordinatorViewModel.navigateTo(screenNav, null, args)
                    }
                    AppScreen.LA_ABRASION_TEST -> LAAbrasionScreen(
                        viewModel = laAbrasionViewModel,
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.PARTICLE_SHAPE_TEST -> ParticleShapeScreen(
                        viewModel = particleShapeViewModel,
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    // --- (إضافة) إضافة الشاشات الجديدة إلى التنقل ---
                    AppScreen.SOUNDNESS_TEST -> SoundnessTestScreen(
                        viewModel = soundnessViewModel,
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.CLAY_LUMPS_TEST -> ClayLumpsScreen(
                        viewModel = clayLumpsViewModel,
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    AppScreen.SAND_EQUIVALENT_TEST -> SandEquivalentScreen(
                        viewModel = sandEquivalentViewModel,
                        reportIdToLoad = reportIdToEdit,
                        onNavigateBack = { coordinatorViewModel.goBack() }
                    )
                    // --- (نهاية) ---
                    // --- إضافة الشاشات الجديدة ---
                    AppScreen.TECHNICAL_LIBRARY -> {
                        TechnicalLibraryScreen()
                    }
                    AppScreen.SEARCH_HUB -> {
                        SearchScreen(
                            viewModel = searchViewModel,
                            onNavigateToReport = { screen, id ->
                                coordinatorViewModel.navigateTo(screen, id)
                            }
                        )
                    }
                    // --- نهاية ---
                    AppScreen.PROJECTS -> { // (هذه لم نعد نستخدمها في الشريط السفلي)
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text("Projects Screen (Future)", color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    AppScreen.SETTINGS -> {
                        SettingsScreen(languageViewModel = languageViewModel)
                    }
                }
            }
        }
    }
}

// --- الشريط العلوي الديناميكي ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicTopAppBar(
    currentScreen: AppScreen,
    onSave: () -> Unit,
    onNavigateBack: () -> Unit,
    // --- إضافة دالة البحث ---
    onNavigateToSearch: () -> Unit,
    // --- نهاية ---
    onNavigateToSettings: () -> Unit
) {
    val isTestScreen = currentScreen in listOf(
        AppScreen.ATTERBERG_LIMITS_TEST, AppScreen.CBR_TEST, AppScreen.SIEVE_ANALYSIS,
        AppScreen.PROCTOR_TEST, AppScreen.SPECIFIC_GRAVITY, AppScreen.FIELD_DENSITY,
        AppScreen.LA_ABRASION_TEST, AppScreen.PARTICLE_SHAPE_TEST,
        // --- (إضافة) ---
        AppScreen.SOUNDNESS_TEST, AppScreen.CLAY_LUMPS_TEST, AppScreen.SAND_EQUIVALENT_TEST
        // --- (نهاية) ---
    )
    val isDashboard = currentScreen == AppScreen.DASHBOARD

    // --- تعديل العناوين للشاشات الجديدة ---
    val title = when (currentScreen) {
        AppScreen.DASHBOARD -> "Soil Master"
        AppScreen.REPORTS_HUB -> stringResource(R.string.reports_hub_title)
        AppScreen.TECHNICAL_LIBRARY -> stringResource(R.string.technical_library)
        AppScreen.SEARCH_HUB -> stringResource(R.string.search_hub_title)
        AppScreen.SETTINGS -> "Settings"
        AppScreen.ATTERBERG_LIMITS_TEST -> stringResource(R.string.atterberg_title)
        AppScreen.CBR_TEST -> stringResource(R.string.cbr_title)
        AppScreen.SIEVE_ANALYSIS -> stringResource(R.string.sieve_title)
        AppScreen.PROCTOR_TEST -> stringResource(R.string.proctor_title)
        AppScreen.SPECIFIC_GRAVITY -> stringResource(R.string.gs_title)
        AppScreen.FIELD_DENSITY -> stringResource(R.string.sandcone_title)
        AppScreen.AGGREGATE_HUB -> stringResource(R.string.aggregate_tests_title)
        AppScreen.LA_ABRASION_TEST -> stringResource(R.string.agg_la_abrasion_title)
        AppScreen.PARTICLE_SHAPE_TEST -> stringResource(R.string.particle_shape_title)
        // --- (إضافة) ---
        AppScreen.SOUNDNESS_TEST -> stringResource(R.string.soundness_title)
        AppScreen.CLAY_LUMPS_TEST -> stringResource(R.string.clay_lumps_title)
        AppScreen.SAND_EQUIVALENT_TEST -> stringResource(R.string.sand_equivalent_title)
        // --- (نهاية) ---
        else -> ""
    }
    // --- نهاية ---

    TopAppBar(
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            if (isDashboard) {
                Icon(
                    imageVector = Icons.Default.Grain,
                    contentDescription = "Logo",
                    modifier = Modifier.padding(start = 12.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            }
        },
        actions = {
            if (isDashboard) {
                // --- تفعيل زر البحث ---
                IconButton(onClick = onNavigateToSearch) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search")
                }
                // --- نهاية ---
                IconButton(onClick = onNavigateToSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                }
            }
            if (isTestScreen) {
                IconButton(onClick = onSave) {
                    Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save))
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            // --- استخدام ألوان الثيم الداكن ---
            containerColor = MaterialTheme.colorScheme.surface, // (داكن)
            titleContentColor = MaterialTheme.colorScheme.onSurface, // (فاتح)
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant, // (فاتح)
            navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant // (فاتح)
            // --- نهاية ---
        )
    )
}

// --- الشريط السفلي للتنقل ---
@Composable
fun BottomNavigationBar(currentScreen: AppScreen, onNavigate: (screen: AppScreen, reportId: String?) -> Unit) {
    // --- (تعديل) إزالة "البحث" وإبقاء الأقسام الرئيسية فقط ---
    val items = listOf(
        BottomNavItem(AppScreen.DASHBOARD, Icons.Default.Dashboard, "Dashboard"),
        BottomNavItem(AppScreen.REPORTS_HUB, Icons.Default.Article, "Reports"),
        BottomNavItem(AppScreen.TECHNICAL_LIBRARY, Icons.Filled.LibraryBooks, "Library")
    )
    // --- نهاية التعديل ---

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

// نموذج بيانات لعنصر الشريط السفلي
data class BottomNavItem(val screen: AppScreen, val icon: ImageVector, val title: String)

// دالة لتغليف السياق بلغة معينة (لتغيير لغة التطبيق)
fun Context.wrapInLocale(language: String): ContextWrapper {
    val config = resources.configuration
    val locale = Locale(language)
    Locale.setDefault(locale)
    config.setLocale(locale)
    val context = createConfigurationContext(config)
    return ContextWrapper(context)
}
