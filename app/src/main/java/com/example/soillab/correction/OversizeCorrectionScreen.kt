package com.example.soillab.correction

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
fun OversizeCorrectionScreen(
    viewModel: OversizeCorrectionViewModel = hiltViewModel(),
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
        viewModel.userMessage.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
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
            onBoreholeCreated = { _ -> showBoreholeSelector = false }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            OversizeCorrectionDrawerContent(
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
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.FieldDensity(
                            dryDensity = res.correctedDryDensity,
                            moisture = res.correctedWaterContent,
                            compactionPercent = null,
                            requiredCompaction = 100.0 // Corrected reference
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
                                    Text(stringResource(R.string.oversize_correction_title), fontWeight = FontWeight.Bold)
                                    Text("ASTM D4718", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                        0 -> OversizeInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> OversizeDataTab(uiState, viewModel)
                        2 -> OversizeResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun OversizeInfoTab(state: OversizeCorrectionUiState, onLinkBorehole: () -> Unit, viewModel: OversizeCorrectionViewModel) {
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

        SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Assignment) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NeuralInput(value = state.testInfo.sampleNo, onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(sampleNo = it)) }, label = stringResource(R.string.sample_no))
                NeuralInput(value = state.testInfo.sampleDescription, onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(sampleDescription = it)) }, label = stringResource(R.string.description_label))
            }
        }

        // Task 2: Smart ASTM Guide Card
        SectionCard(title = stringResource(R.string.oc_smart_guide_title), icon = Icons.Outlined.AutoAwesome) {
            Text(
                text = stringResource(R.string.oc_smart_guide_text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun OversizeDataTab(state: OversizeCorrectionUiState, viewModel: OversizeCorrectionViewModel) {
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
                        Text(stringResource(R.string.example_data), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.agg_sg_example_desc), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(
                        onClick = { viewModel.loadExampleData() },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.randomize))
                    }
                }
            }
        }

        item {
            SectionCard(title = stringResource(R.string.dual_fraction_data), icon = Icons.Outlined.Balance) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.fine_fraction_header), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    NeuralInput(value = state.data.fineDryDensity, onValueChange = { viewModel.onDataChange(state.data.copy(fineDryDensity = it)) }, label = stringResource(R.string.oc_label_df))
                    NeuralInput(value = state.data.fineWaterContent, onValueChange = { viewModel.onDataChange(state.data.copy(fineWaterContent = it)) }, label = stringResource(R.string.oc_label_wf))
                    
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    
                    Text(stringResource(R.string.coarse_fraction_header), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    NeuralInput(value = state.data.percentFine, onValueChange = { viewModel.onDataChange(state.data.copy(percentFine = it)) }, label = stringResource(R.string.oc_label_pf))
                    NeuralInput(value = state.data.coarseSpecGravity, onValueChange = { viewModel.onDataChange(state.data.copy(coarseSpecGravity = it)) }, label = stringResource(R.string.oc_label_gs))
                    NeuralInput(value = state.data.coarseWaterContent, onValueChange = { viewModel.onDataChange(state.data.copy(coarseWaterContent = it)) }, label = stringResource(R.string.oc_label_wc))
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun OversizeResultsTab(state: OversizeCorrectionUiState) {
    if (!state.isCalculated || state.result == null) {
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
            UnifiedOversizeResultDashboard(state.result!!)
        }
    }
}

@Composable
fun UnifiedOversizeResultDashboard(result: OversizeCorrectionResult) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Task 3: Dynamic Result Warning
        if (result.isOversizeExceedingLimit) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFF9800).copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, Color(0xFFFF9800))
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFE65100))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.oc_warning_exceeding_limit),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE65100),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric("Corr. MDD", String.format(Locale.US, "%.3f", result.correctedDryDensity))
                VerticalDivider(Modifier.height(40.dp))
                ResultMetric("Corr. OMC", String.format(Locale.US, "%.1f%%", result.correctedWaterContent))
            }
        }

        SectionCard(title = stringResource(R.string.analysis_details), icon = Icons.Outlined.FactCheck) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultDisplay("Coarse Content (Pc)", "${String.format(Locale.US, "%.1f", result.percentCoarse)}%")
                ResultDisplay("Fine Content (Pf)", "${String.format(Locale.US, "%.1f", result.percentFine)}%")
                HorizontalDivider()
                Text(stringResource(R.string.oc_method_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OversizeCorrectionDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
