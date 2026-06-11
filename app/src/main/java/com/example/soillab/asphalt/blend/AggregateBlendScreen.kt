package com.example.soillab.asphalt.blend

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.soillab.asphalt.common.EmptyResultsPlaceholder
import com.example.soillab.asphalt.common.ResultItemRow
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.util.FileOpener
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateBlendScreen(
    viewModel: AggregateBlendViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Info, 0),
        Triple(stringResource(R.string.data_tab), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.results_tab), Icons.Default.Analytics, 2)
    )

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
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
                projectViewModel.uiState.value.currentProject?.let { viewModel.onBoreholeSelected(it, borehole) }
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.report_header_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer))
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp))
                    TestInfoSection(info = uiState.testInfo, onInfoChange = viewModel::onTestInfoChange)
                }
            }
        }
    ) {
        val aiViewModel: SpecAdvisorViewModel = hiltViewModel()
        AIBotWrapper(
            showButton = uiState.combinedGsbOd > 0,
            aiViewModel = aiViewModel,
            onBotOpen = {
                aiViewModel.analyzeTest(
                    com.example.soillab.ui.ai.request.TestAnalysisRequest.AsphaltAggregateBlend(
                        combinedGsb = uiState.combinedGsbOd,
                        combinedAbs = uiState.combinedAbs,
                        binCount = uiState.bins.size,
                        totalPercentage = uiState.totalPercentage
                    )
                )
            }
        ) {
            Scaffold(
                topBar = {
                    Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Combined Aggregate SG", fontWeight = FontWeight.Bold)
                                    Text("ASTM C127 / C128", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.EditNote, null) }
                                
                                Box(contentAlignment = Alignment.Center) {
                                    IconButton(
                                        onClick = { 
                                            val activity = context as Activity
                                            viewModel.exportToPdf(activity) { uri ->
                                                uri?.let { FileOpener.openFile(context, it) }
                                            }
                                        },
                                        enabled = !uiState.isSaving
                                    ) { 
                                        Icon(Icons.Default.PictureAsPdf, null) 
                                    }
                                    if (uiState.isSaving) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                    }
                                }
                                
                                IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, null) }
                            }
                        )
                        SecondaryTabRow(selectedTabIndex = selectedTab) {
                            tabs.forEach { (title, icon, index) ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = { Text(title, fontSize = 11.sp) },
                                    icon = { Icon(icon, null, modifier = Modifier.size(18.dp)) }
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Column(Modifier.padding(padding).fillMaxSize()) {
                    SoilMasterAdBanner(isPro = false, onUpgradeClick = {})
                    
                    AnimatedContent(targetState = selectedTab, label = "TabTransition") { targetTab ->
                        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            when (targetTab) {
                                0 -> BlendInfoTab(uiState, onLinkBorehole = { showBoreholeSelector = true })
                                1 -> BlendDataTab(uiState, viewModel)
                                2 -> BlendResultsTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlendInfoTab(uiState: AggregateBlendUiState, onLinkBorehole: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(onClick = onLinkBorehole, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Link, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.location_bh), style = MaterialTheme.typography.labelSmall)
                    Text(uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.primary)
            }
        }

        SectionCard(title = "Blend Composition", icon = Icons.Default.PieChart) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.bins.forEach { bin ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(bin.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("${bin.percentage}%", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Total Percentage", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text("${uiState.totalPercentage}%", color = if(Math.abs(uiState.totalPercentage - 100.0) < 0.1) Color(0xFF4CAF50) else Color.Red, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun BlendDataTab(uiState: AggregateBlendUiState, viewModel: AggregateBlendViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.data_tab), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { viewModel.loadExample() },
                    modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Bolt, stringResource(R.string.load_example_btn), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        items(uiState.bins) { bin ->
            var expanded by remember { mutableStateOf(false) }
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { expanded = !expanded }) { Icon(if(expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null) }
                        Column(Modifier.weight(1f)) {
                            NeuralInput(value = bin.name, onValueChange = { viewModel.updateBin(bin.id, bin.copy(name = it)) }, label = "Size / Bin Name")
                        }
                        Spacer(Modifier.width(8.dp))
                        NeuralInput(value = bin.percentage, onValueChange = { viewModel.updateBin(bin.id, bin.copy(percentage = it)) }, label = "% Blend", modifier = Modifier.width(80.dp), keyboardType = KeyboardType.Decimal)
                        IconButton(onClick = { viewModel.removeBin(bin.id) }) { Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.6f)) }
                    }

                    if (expanded) {
                        Spacer(Modifier.height(8.dp))
                        bin.trials.forEachIndexed { idx, trial ->
                            Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeuralInput(value = trial.gsbOd, onValueChange = { 
                                    val newList = bin.trials.toMutableList(); newList[idx] = trial.copy(gsbOd = it)
                                    viewModel.updateBin(bin.id, bin.copy(trials = newList))
                                }, label = "Gsb(OD)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                                NeuralInput(value = trial.gsbSsd, onValueChange = { 
                                    val newList = bin.trials.toMutableList(); newList[idx] = trial.copy(gsbSsd = it)
                                    viewModel.updateBin(bin.id, bin.copy(trials = newList))
                                }, label = "Gsb(SSD)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                                NeuralInput(value = trial.gsa, onValueChange = { 
                                    val newList = bin.trials.toMutableList(); newList[idx] = trial.copy(gsa = it)
                                    viewModel.updateBin(bin.id, bin.copy(trials = newList))
                                }, label = "Gsa", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                                NeuralInput(value = trial.absorption, onValueChange = { 
                                    val newList = bin.trials.toMutableList(); newList[idx] = trial.copy(absorption = it)
                                    viewModel.updateBin(bin.id, bin.copy(trials = newList))
                                }, label = "Abs%", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                            }
                        }
                        TextButton(onClick = { viewModel.addTrial(bin.id) }) { Icon(Icons.Default.Add, null); Text("Add Trial") }
                    }
                }
            }
        }

        item {
            Button(onClick = viewModel::addBin, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Add Aggregate Size")
            }
        }
    }
}

@Composable
fun BlendResultsTab(uiState: AggregateBlendUiState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (uiState.combinedGsbOd > 0) {
            SectionCard(title = "Weighted Average (Combined)", icon = Icons.Default.Calculate) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ResultItemRow("COMBINED BULK Gsb (OD)", String.format(Locale.US, "%.3f", uiState.combinedGsbOd))
                    ResultItemRow("COMBINED BULK Gsb (SSD)", String.format(Locale.US, "%.3f", uiState.combinedGsbSsd))
                    ResultItemRow("COMBINED APPARENT Gsa", String.format(Locale.US, "%.3f", uiState.combinedGsa))
                    ResultItemRow("COMBINED ABSORPTION", String.format(Locale.US, "%.3f %%", uiState.combinedAbs))
                    
                    Surface(Modifier.fillMaxWidth().padding(top = 8.dp), color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(8.dp)) {
                        Text("These values are essential for JMF volumetric calculations (VTM, VMA, VFA).", Modifier.padding(12.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            SectionCard(title = stringResource(R.string.ai_engineering_insights), icon = Icons.Default.AutoAwesome) {
                Text(uiState.aiAnalysis, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            EmptyResultsPlaceholder()
        }
    }
}
