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
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgScreen(
    viewModel: AggregateSgViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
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
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let { Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show() }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole ->
                viewModel.onBoreholeSelected(project, borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeCreated(borehole)
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AggregateSgDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        AIBotWrapper(
            showButton = uiState.result != null,
            aiViewModel = aiViewModel,
            onBotOpen = {
                uiState.result?.let { res ->
                    aiViewModel.sendMessage("تحليل نتائج الوزن النوعي للركام:\n- النوع: ${uiState.testType}\n- Gs (Bulk): ${String.format("%.3f", res.bulkDryGs)}\n- الامتصاص: ${String.format("%.2f", res.absorption)}%\nيرجى تقديم تقييم فني.")
                }
            }
        ) {
            Scaffold(
                topBar = {
                    Column {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(stringResource(R.string.agg_sg_abs_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.AGGREGATE_SG.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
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
                        0 -> AggregateSgInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> AggregateSgDataTab(uiState, viewModel)
                        2 -> AggregateSgResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun AggregateSgInfoTab(state: AggregateSgUiState, onLinkBorehole: () -> Unit, viewModel: AggregateSgViewModel) {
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
                    Text(state.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onLinkBorehole) {
                    Icon(if (state.boreholeId == null) Icons.Default.Link else Icons.Default.LinkOff, contentDescription = "Toggle Link")
                }
            }
        }

        SectionCard(title = "Aggregate Type", icon = Icons.Outlined.Tune) {
            SegmentedControl(
                label = "Test Method",
                options = listOf("Coarse (C127)", "Fine (C128)"),
                selectedIndex = if (state.testType == AggregateSgTestType.COARSE) 0 else 1,
                onOptionSelected = { viewModel.onTestTypeChange(if (it == 0) AggregateSgTestType.COARSE else AggregateSgTestType.FINE) }
            )
        }
    }
}

@Composable
fun AggregateSgDataTab(state: AggregateSgUiState, viewModel: AggregateSgViewModel) {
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
                        Text("Load random aggregate measurements", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
            if (state.testType == AggregateSgTestType.COARSE) {
                CoarseSgForm(state.data, viewModel)
            } else {
                FineSgForm(state.data, viewModel)
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun CoarseSgForm(data: AggregateSgData, viewModel: AggregateSgViewModel) {
    SectionCard(title = "Measurement (Weights)", icon = Icons.Outlined.Scale) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = data.coarseDryMass, onValueChange = { viewModel.onCoarseInputChanged(it, data.coarseSsdMass, data.coarseSubmergedMass) }, label = stringResource(R.string.agg_dry_mass_a))
            NeuralInput(value = data.coarseSsdMass, onValueChange = { viewModel.onCoarseInputChanged(data.coarseDryMass, it, data.coarseSubmergedMass) }, label = stringResource(R.string.agg_ssd_mass_b))
            NeuralInput(value = data.coarseSubmergedMass, onValueChange = { viewModel.onCoarseInputChanged(data.coarseDryMass, data.coarseSsdMass, it) }, label = stringResource(R.string.agg_submerged_mass_c))
        }
    }
}

@Composable
fun FineSgForm(data: AggregateSgData, viewModel: AggregateSgViewModel) {
    SectionCard(title = "Measurement (Weights)", icon = Icons.Outlined.Scale) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = data.fineDryMass, onValueChange = { viewModel.onFineInputChanged(it, data.pycnometerWaterMass, data.pycnometerSampleWaterMass, data.fineSsdMass) }, label = "Oven Dry Mass (g)")
            NeuralInput(value = data.pycnometerWaterMass, onValueChange = { viewModel.onFineInputChanged(data.fineDryMass, it, data.pycnometerSampleWaterMass, data.fineSsdMass) }, label = "Pyc + Water (g)")
            NeuralInput(value = data.pycnometerSampleWaterMass, onValueChange = { viewModel.onFineInputChanged(data.fineDryMass, data.pycnometerWaterMass, it, data.fineSsdMass) }, label = "Pyc + Soil + Water (g)")
            NeuralInput(value = data.fineSsdMass, onValueChange = { viewModel.onFineInputChanged(data.fineDryMass, data.pycnometerWaterMass, data.pycnometerSampleWaterMass, it) }, label = "SSD Mass (g)")
        }
    }
}

@Composable
fun AggregateSgResultsTab(state: AggregateSgUiState) {
    if (state.result == null) {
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
            UnifiedAggregateSgResultDashboard(state.result!!)
        }
    }
}

@Composable
fun UnifiedAggregateSgResultDashboard(result: AggregateSgResult) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric("Bulk Gs (Dry)", String.format(Locale.US, "%.3f", result.bulkDryGs))
                VerticalDivider(Modifier.height(40.dp))
                ResultMetric("Absorption", String.format(Locale.US, "%.2f%%", result.absorption))
            }
        }

        SectionCard(title = "Analysis Details", icon = Icons.Outlined.FactCheck) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultDisplay("Bulk Gs (SSD)", String.format(Locale.US, "%.3f", result.bulkSsdGs))
                ResultDisplay("Apparent Gs", String.format(Locale.US, "%.3f", result.apparentGs))
                HorizontalDivider()
                Text("Quality Check: ${if (result.absorption < 2.0) "Low Absorption (Good)" else "High Absorption (Monitor)"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
