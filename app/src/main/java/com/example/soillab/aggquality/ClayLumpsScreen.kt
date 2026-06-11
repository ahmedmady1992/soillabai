package com.example.soillab.aggquality

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
fun ClayLumpsScreen(
    viewModel: ClayLumpsViewModel = hiltViewModel(),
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
            ClayLumpsDrawerContent(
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
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.AggregateQuality(
                            testName = "Clay Lumps and Friable Particles",
                            resultValue = res.totalWeightedLossPercent,
                            isPassing = res.isPassing,
                            additionalContext = "Standard: ASTM C142, Fractions: ${uiState.data.fractions.size}"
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
                                    Text(stringResource(R.string.clay_lumps_title), fontWeight = FontWeight.Bold)
                                    Text("ASTM C142", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                        0 -> ClayLumpsInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> ClayLumpsDataTab(uiState, viewModel)
                        2 -> ClayLumpsResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun ClayLumpsInfoTab(state: ClayLumpsUiState, onLinkBorehole: () -> Unit, viewModel: ClayLumpsViewModel) {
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

        SectionCard(title = "Sample Identification", icon = Icons.Outlined.Assignment) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NeuralInput(value = state.testInfo.sampleNo, onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(sampleNo = it)) }, label = "Sample Number")
                NeuralInput(value = state.testInfo.sampleDescription, onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(sampleDescription = it)) }, label = "Aggregate Description")
            }
        }
    }
}

@Composable
fun ClayLumpsDataTab(state: ClayLumpsUiState, viewModel: ClayLumpsViewModel) {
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
                        Text("Simulate dynamic sieve fractions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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

        itemsIndexed(state.data.fractions) { index, fraction ->
            SectionCard(
                title = "Fraction #${index + 1}",
                icon = Icons.Outlined.Science,
                action = {
                    IconButton(onClick = { viewModel.removeFraction(fraction.id) }) {
                        Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error)
                    }
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeuralInput(value = fraction.passingSieve, onValueChange = { viewModel.updateFraction(fraction.copy(passingSieve = it)) }, label = "Passing", modifier = Modifier.weight(1f))
                        NeuralInput(value = fraction.retainedSieve, onValueChange = { viewModel.updateFraction(fraction.copy(retainedSieve = it)) }, label = "Retained", modifier = Modifier.weight(1f))
                    }
                    NeuralInput(value = fraction.originalGradingPercent, onValueChange = { viewModel.updateFraction(fraction.copy(originalGradingPercent = it)) }, label = "Original Grading (%)")
                    NeuralInput(value = fraction.initialMass, onValueChange = { viewModel.updateFraction(fraction.copy(initialMass = it)) }, label = "Initial Mass (g)")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeuralInput(value = fraction.testSieve, onValueChange = { viewModel.updateFraction(fraction.copy(testSieve = it)) }, label = "Test Sieve", modifier = Modifier.weight(1f))
                        NeuralInput(value = fraction.retainedMassAfter, onValueChange = { viewModel.updateFraction(fraction.copy(retainedMassAfter = it)) }, label = "Final Mass (g)", modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            OutlinedButton(onClick = viewModel::addFraction, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Add Sieve Fraction")
            }
        }

        item {
            SectionCard(title = "Specifications", icon = Icons.Outlined.Flag) {
                NeuralInput(value = state.data.specLimit, onValueChange = { viewModel.onDataChange(state.data.copy(specLimit = it)) }, label = "Max Spec Limit (%)")
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun ClayLumpsResultsTab(state: ClayLumpsUiState) {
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
            UnifiedClayLumpsResultDashboard(state.result!!, state.data.specLimit.toDoubleOrNull() ?: 3.0)
        }
    }
}

@Composable
fun UnifiedClayLumpsResultDashboard(result: ClayLumpsResult, limit: Double) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric("Total Weighted Content", String.format(Locale.US, "%.2f%%", result.totalWeightedLossPercent))
                VerticalDivider(Modifier.height(40.dp))
                ResultMetric("Status", if(result.isPassing) "PASS" else "FAIL")
            }
        }

        SectionCard(title = "Analysis Details", icon = Icons.Outlined.FactCheck) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Deleterious substances analysis as per ASTM C142. Results represent the weighted average of friable particles across multiple sieve fractions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                HorizontalDivider()
                result.fractionCalculations.forEachIndexed { index, calc ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Fraction #${index + 1}", style = MaterialTheme.typography.bodyMedium)
                        Text("${String.format(Locale.US, "%.2f", calc.percentLoss)}% (W: ${String.format(Locale.US, "%.2f", calc.weightedLoss)}%)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClayLumpsDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
