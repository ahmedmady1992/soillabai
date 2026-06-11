package com.example.soillab.aggregate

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.reports.engine.renderers.UnitWeightReportRenderer
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitWeightScreen(
    viewModel: UnitWeightViewModel = hiltViewModel(),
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
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msgId ->
            msgId?.let { Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show() }
        }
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
            UnitWeightDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        AIBotWrapper(
            showButton = uiState.isCalculated,
            aiViewModel = aiViewModel,
            onBotOpen = {
                uiState.unitWeight?.let { uw ->
                    aiViewModel.sendMessage("تحليل نتائج اختبار الوزن الحجمي للركام:\n- القيمة: ${String.format("%.1f", uw)} kg/m³\n- نسبة الفراغات: ${uiState.voidsPercent ?: "N/A"}%\nيرجى تقديم رأي فني.")
                }
            }
        ) {
            Scaffold(
                topBar = {
                    Column {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(stringResource(R.string.unit_weight_title), fontWeight = FontWeight.Bold)
                                    Text("ASTM C29", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                                        if (uiState.isCalculated && uiState.unitWeight != null) {
                                            val report = UnitWeightReport(
                                                id = uiState.currentReportId?.toString() ?: UUID.randomUUID().toString(),
                                                boreholeId = uiState.selectedBorehole?.boreholeId?.toString() ?: "",
                                                testInfo = uiState.testInfo,
                                                data = UnitWeightData(uiState.measureMass, uiState.measurePlusAggMass, uiState.measureVolume, uiState.bulkDrySpecificGravity),
                                                result = UnitWeightResult(uiState.unitWeight!!, uiState.voidsPercent)
                                            )
                                            UnitWeightReportRenderer.createPdf(context, report, projectViewModel.uiState.value.currentProject)
                                        }
                                    }
                                }, enabled = uiState.isCalculated) {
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
                        0 -> UnitWeightInfoTab(uiState, { viewModel.requestBoreholeLink() }, viewModel)
                        1 -> UnitWeightDataTab(uiState, viewModel)
                        2 -> UnitWeightResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun UnitWeightInfoTab(state: UnitWeightUiState, onLinkBorehole: () -> Unit, viewModel: UnitWeightViewModel) {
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

        SectionCard(title = "Measure Properties", icon = Icons.Outlined.Scale) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NeuralInput(value = state.measureMass, onValueChange = { viewModel.onDataChange(m = it, s = state.measurePlusAggMass, v = state.measureVolume, gs = state.bulkDrySpecificGravity) }, label = "Measure Mass (kg)")
                NeuralInput(value = state.measureVolume, onValueChange = { viewModel.onDataChange(m = state.measureMass, s = state.measurePlusAggMass, v = it, gs = state.bulkDrySpecificGravity) }, label = "Measure Volume (m³)")
            }
        }
    }
}

@Composable
fun UnitWeightDataTab(state: UnitWeightUiState, viewModel: UnitWeightViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = viewModel::loadAndSaveSampleData) {
                    Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.load_example_btn))
                }
            }
        }

        item {
            SectionCard(title = "Aggregate Measurement", icon = Icons.Outlined.Inbox) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeuralInput(value = state.measurePlusAggMass, onValueChange = { viewModel.onDataChange(m = state.measureMass, s = it, v = state.measureVolume, gs = state.bulkDrySpecificGravity) }, label = "Measure + Aggregate (kg)")
                    NeuralInput(value = state.bulkDrySpecificGravity, onValueChange = { viewModel.onDataChange(m = state.measureMass, s = state.measurePlusAggMass, v = state.measureVolume, gs = it) }, label = "Bulk Dry SG (Optional for Voids)")
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.calculate() },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Calculate, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.calculate_btn), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun UnitWeightResultsTab(state: UnitWeightUiState) {
    if (!state.isCalculated || state.unitWeight == null) {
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
            UnifiedUnitWeightResultDashboard(state.unitWeight!!, state.voidsPercent)
        }
    }
}

@Composable
fun UnifiedUnitWeightResultDashboard(uw: Double, voids: Double?) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric("Unit Weight", "${String.format(Locale.US, "%.1f", uw)} kg/m³")
                if (voids != null) {
                    VerticalDivider(Modifier.height(40.dp))
                    ResultMetric("Voids", "${String.format(Locale.US, "%.1f", voids)}%")
                }
            }
        }

        SectionCard(title = "Analysis Details", icon = Icons.Outlined.FactCheck) {
            Text("Bulk properties of aggregate as per ASTM C29 standard. This value is essential for concrete and asphalt mix design.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitWeightDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
