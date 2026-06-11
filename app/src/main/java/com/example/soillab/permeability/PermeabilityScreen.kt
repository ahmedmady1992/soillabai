package com.example.soillab.permeability

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.util.*
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermeabilityScreen(
    viewModel: PermeabilityViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Info, 0),
        Triple(stringResource(R.string.data_tab), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.results_tab), Icons.Default.Analytics, 2)
    )

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            PermeabilityDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        AIBotWrapper(
            showButton = uiState.isCalculated && uiState.result != null,
            aiViewModel = aiViewModel,
            onBotOpen = {
                uiState.result?.let { res ->
                    aiViewModel.analyzeTest(
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.Permeability(
                            k = res.permeability,
                            testType = uiState.testType.name,
                            data = uiState.data
                        )
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    Column {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(stringResource(R.string.permeability_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.PERMEABILITY.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateUp) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.EditNote, contentDescription = "Edit Header")
                                }
                                IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, null) }
                                IconButton(onClick = {
                                    val activity = context as Activity
                                    RewardedAdManager.showAd(activity) {
                                        viewModel.exportToPdf(
                                            onComplete = { uri ->
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/pdf")
                                                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Open Report"))
                                            },
                                            onError = { _ -> }
                                        )
                                    }
                                }, enabled = uiState.result != null) {
                                    Icon(Icons.Default.PictureAsPdf, null)
                                }
                            }
                        )
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            tabs.forEach { (label, icon, index) ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) }
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> PermeabilityInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> PermeabilityDataTab(uiState, viewModel)
                        2 -> PermeabilityResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun PermeabilityInfoTab(state: PermeabilityUiState, onLinkBorehole: () -> Unit, viewModel: PermeabilityViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Standard Identity Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.borehole_linked), style = MaterialTheme.typography.labelSmall)
                    Text(state.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onLinkBorehole) {
                    Icon(if (state.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff, contentDescription = "Toggle Link")
                }
            }
        }

        SectionCard(title = stringResource(R.string.test_method), icon = Icons.Outlined.Settings) {
            SegmentedControl(
                label = stringResource(R.string.perm_type_label),
                options = listOf(stringResource(R.string.perm_constant_head), stringResource(R.string.perm_falling_head)),
                selectedIndex = if (state.testType == PermeabilityTestType.CONSTANT_HEAD) 0 else 1,
                onOptionSelected = { viewModel.onTestTypeChange(if (it == 0) PermeabilityTestType.CONSTANT_HEAD else PermeabilityTestType.FALLING_HEAD) }
            )
        }
    }
}

@Composable
fun PermeabilityDataTab(state: PermeabilityUiState, viewModel: PermeabilityViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Example Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Load random flow measurements", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(
                        onClick = { viewModel.loadExampleData() },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Randomize")
                    }
                }
            }
        }

        item {
            if (state.testType == PermeabilityTestType.CONSTANT_HEAD) {
                ConstantHeadForm(state.data, viewModel)
            } else {
                FallingHeadForm(state.data, viewModel)
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun ConstantHeadForm(data: PermeabilityData, viewModel: PermeabilityViewModel) {
    SectionCard(title = stringResource(R.string.perm_measurements_title), icon = Icons.Outlined.WaterDrop) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = data.constHeadSampleLength, onValueChange = { viewModel.onConstHeadInputChanged(l = it) }, label = stringResource(R.string.perm_sample_length_l), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = data.constHeadSampleArea, onValueChange = { viewModel.onConstHeadInputChanged(a = it) }, label = stringResource(R.string.perm_sample_area_a), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            NeuralInput(value = data.constHeadHeadDiff, onValueChange = { viewModel.onConstHeadInputChanged(h = it) }, label = stringResource(R.string.perm_head_diff_h), keyboardType = KeyboardType.Decimal)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = data.constHeadTime, onValueChange = { viewModel.onConstHeadInputChanged(t = it) }, label = stringResource(R.string.perm_time_t), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = data.constHeadQuantity, onValueChange = { viewModel.onConstHeadInputChanged(q = it) }, label = stringResource(R.string.perm_quantity_q), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
        }
    }
}

@Composable
fun FallingHeadForm(data: PermeabilityData, viewModel: PermeabilityViewModel) {
    SectionCard(title = stringResource(R.string.perm_measurements_title), icon = Icons.Outlined.Opacity) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = data.fallHeadSampleLength, onValueChange = { viewModel.onFallHeadInputChanged(sampleLength = it) }, label = stringResource(R.string.perm_sample_length_l), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = data.fallHeadSampleArea, onValueChange = { viewModel.onFallHeadInputChanged(sampleArea = it) }, label = stringResource(R.string.perm_sample_area_a), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            NeuralInput(value = data.fallHeadStandpipeArea, onValueChange = { viewModel.onFallHeadInputChanged(standpipeArea = it) }, label = stringResource(R.string.perm_standpipe_area_a), keyboardType = KeyboardType.Decimal)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = data.fallHeadInitialHead, onValueChange = { viewModel.onFallHeadInputChanged(initialHead = it) }, label = stringResource(R.string.perm_initial_head_h1), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = data.fallHeadFinalHead, onValueChange = { viewModel.onFallHeadInputChanged(finalHead = it) }, label = stringResource(R.string.perm_final_head_h2), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            NeuralInput(value = data.fallHeadTime, onValueChange = { viewModel.onFallHeadInputChanged(time = it) }, label = stringResource(R.string.perm_time_t), keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun PermeabilityResultsTab(state: PermeabilityUiState) {
    val res = state.result
    if (!state.isCalculated || res == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.QueryStats, contentDescription = null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                Text(stringResource(R.string.no_results_yet), color = MaterialTheme.colorScheme.outline)
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            UnifiedPermeabilityResultDashboard(res.permeability)
        }
    }
}

@Composable
fun UnifiedPermeabilityResultDashboard(k: Double) {
    val df = DecimalFormat("0.00E0")
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                ResultMetric(stringResource(R.string.perm_coefficient_k), "${df.format(k)} cm/s")
            }
        }

        SectionCard(title = stringResource(R.string.perm_drainage_characteristics), icon = Icons.AutoMirrored.Outlined.FactCheck) {
            val description = when {
                k > 10.0.pow(-1.0) -> stringResource(R.string.perm_high_gravel)
                k > 10.0.pow(-3.0) -> stringResource(R.string.perm_medium_sand)
                k > 10.0.pow(-5.0) -> stringResource(R.string.perm_low_silty)
                k > 10.0.pow(-7.0) -> stringResource(R.string.perm_very_low_silt)
                else -> stringResource(R.string.perm_impervious_clay)
            }
            Text(description, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermeabilityDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
    ModalDrawerSheet {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, null) }
            }
            HorizontalDivider()
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange)
        }
    }
}
