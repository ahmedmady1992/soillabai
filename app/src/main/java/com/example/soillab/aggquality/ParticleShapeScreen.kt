package com.example.soillab.aggquality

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
fun ParticleShapeScreen(
    viewModel: ParticleShapeViewModel = hiltViewModel(),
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
            onBoreholeCreated = { _ -> showBoreholeSelector = false }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ParticleShapeDrawerContent(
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
                            testName = "Particle Shape (${uiState.data.particleType.name})",
                            resultValue = res.percentExceedingRatio,
                            isPassing = null,
                            additionalContext = "Ratio: ${uiState.data.ratio}:1, Standard: ASTM D4791"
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
                                    Text(stringResource(R.string.particle_shape_title), fontWeight = FontWeight.Bold)
                                    Text("ASTM D4791", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                        0 -> ParticleShapeInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> ParticleShapeDataTab(uiState, viewModel)
                        2 -> ParticleShapeResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun ParticleShapeInfoTab(state: ParticleShapeUiState, onLinkBorehole: () -> Unit, viewModel: ParticleShapeViewModel) {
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

        SectionCard(title = "Analysis Configuration", icon = Icons.Outlined.Tune) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                UnifiedParticleTypeSelector(state.data.particleType) { viewModel.onDataChange(state.data.copy(particleType = it)) }
                NeuralInput(value = state.data.ratio, onValueChange = { viewModel.onDataChange(state.data.copy(ratio = it)) }, label = "Dimensional Ratio (e.g. 3:1)")
            }
        }
    }
}

@Composable
fun ParticleShapeDataTab(state: ParticleShapeUiState, viewModel: ParticleShapeViewModel) {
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
                        Text("Simulate random flakiness/elongation", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
            SectionCard(title = "Weight Measurements", icon = Icons.Outlined.Scale) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeuralInput(value = state.data.initialWeight, onValueChange = { viewModel.onDataChange(state.data.copy(initialWeight = it)) }, label = "Initial Weight (g)")
                    NeuralInput(value = state.data.weightExceedingRatio, onValueChange = { viewModel.onDataChange(state.data.copy(weightExceedingRatio = it)) }, label = "Weight Exceeding Ratio (g)")
                    NeuralInput(value = state.data.specLimit, onValueChange = { viewModel.onDataChange(state.data.copy(specLimit = it)) }, label = "Spec Limit (%)")
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun ParticleShapeResultsTab(state: ParticleShapeUiState) {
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
            UnifiedParticleShapeResultDashboard(state.result!!, state.data.specLimit.toDoubleOrNull() ?: 15.0)
        }
    }
}

@Composable
fun UnifiedParticleShapeResultDashboard(result: ParticleShapeResult, limit: Double) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric("Exceeding Ratio", String.format(Locale.US, "%.1f%%", result.percentExceedingRatio))
                VerticalDivider(Modifier.height(40.dp))
                val isPassing = result.percentExceedingRatio <= limit
                ResultMetric("Status", if(isPassing) "PASS" else "FAIL")
            }
        }

        SectionCard(title = "Analysis Details", icon = Icons.Outlined.FactCheck) {
            Text("Particle shape analysis evaluates the morphological characteristics of aggregates which directly affect concrete workability and strength.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedParticleTypeSelector(current: ParticleShapeType, onSelect: (ParticleShapeType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = stringResource(current.displayResId), onValueChange = {}, readOnly = true,
            label = { Text("Particle Type") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ParticleShapeType.entries.forEach { type ->
                DropdownMenuItem(text = { Text(stringResource(type.displayResId)) }, onClick = { onSelect(type); expanded = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticleShapeDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
