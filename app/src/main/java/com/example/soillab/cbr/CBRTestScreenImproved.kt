package com.example.soillab.cbr

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.fielddensity.ProctorSelectorSheet
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.ChartGenerator
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRTestScreenImproved(
    viewModel: CBRViewModel = hiltViewModel(),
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

    LaunchedEffect(uiState.singleSampleState.result) {
        uiState.singleSampleState.result?.let {
            viewModel.setChartBitmap(ChartGenerator.generateCbrChart(it, context))
        }
    }

    LaunchedEffect(uiState.designState.designCbrResult) {
        val designState = uiState.designState
        if (designState.targetDensityResult != null && designState.designCbrResult != null) {
            val specimenResults = designState.specimens.mapNotNull {
                val cbr = it.result?.finalCbrValue ?: return@mapNotNull null
                val dens = it.achievedDryDensity.toDoubleOrNull() ?: return@mapNotNull null
                DesignCbrCalculator.SpecimenResult(dens, cbr)
            }
            if (specimenResults.isNotEmpty()) {
                viewModel.setChartBitmap(ChartGenerator.generateDesignCbrChart(
                    specimenResults, designState.targetDensityResult, designState.designCbrResult, context
                ))
            }
        }
    }

    LaunchedEffect(uiState.designState.specimens) {
        if (uiState.testType == CbrTestType.DESIGN) {
            val specimensWithPoints = uiState.designState.specimens.map { state ->
                CbrSpecimenWithPoints(
                    specimen = CbrSpecimen(
                        specimenId = state.specimenId,
                        designTestId = uiState.designState.designTestId,
                        blowCount = state.blowCount,
                        moistureContent = state.moistureContent.toDoubleOrNull() ?: 0.0,
                        achievedDryDensity = state.achievedDryDensity.toDoubleOrNull() ?: 0.0,
                        result = CbrResult(state.specimenId, 0.0, 0.0, 0.0, 0.0, 0.0, false, insights = emptyList())
                    ),
                    points = state.points.map { p ->
                        CbrDataPointEntity(state.specimenId, p.id, p.penetration.toDoubleOrNull() ?: 0.0, p.load.toDoubleOrNull() ?: 0.0)
                    }
                )
            }
            if (specimensWithPoints.any { it.points.isNotEmpty() }) {
                viewModel.setDesignMultiCurveBitmap(
                    ChartGenerator.generateDesignCbrMultiCurveChart(
                        specimensWithPoints,
                        uiState.designState.loadUnit,
                        TestStandard.safeValueOf(uiState.testInfo.testStandard),
                        context
                    )
                )
            }
        }
    }

    if (uiState.showProctorSelector) {
        ProctorSelectorSheet(
            reports = uiState.availableProctorTests,
            onDismiss = { viewModel.toggleProctorSelector(false) },
            onSelected = { viewModel.onProctorReportSelected(it) }
        )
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
            CbrDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        AIBotWrapper(
            showButton = uiState.singleSampleState.result != null || uiState.designState.designCbrResult != null,
            aiViewModel = aiViewModel,
            onBotOpen = {
                if (uiState.testType == CbrTestType.SINGLE) {
                    uiState.singleSampleState.result?.let { res ->
                        aiViewModel.analyzeTest(
                            com.example.soillab.ui.ai.request.TestAnalysisRequest.CBR(
                                cbrValue = res.finalCbrValue,
                                swell = uiState.singleSampleState.swellPercent,
                                moisture = uiState.singleSampleState.moistureContent,
                                density = uiState.singleSampleState.dryDensity,
                                isDesign = false
                            )
                        )
                    }
                } else {
                    uiState.designState.designCbrResult?.let { res ->
                        aiViewModel.analyzeTest(
                            com.example.soillab.ui.ai.request.TestAnalysisRequest.CBR(
                                cbrValue = res,
                                swell = uiState.designState.specimens.firstOrNull()?.swellPercent,
                                moisture = uiState.designState.specimens.firstOrNull()?.moistureContent ?: "N/A",
                                density = uiState.designState.targetDensityResult?.toString() ?: "N/A",
                                isDesign = true
                            )
                        )
                    }
                }
            }
        ) {
            Scaffold(
                topBar = {
                    Column {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(stringResource(R.string.cbr_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.CBR_TEST.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.EditNote, contentDescription = "Edit Header")
                                }
                                IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, null) }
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
                                }, enabled = uiState.singleSampleState.result != null || uiState.designState.designCbrResult != null) {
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
                        0 -> CbrInfoTab(
                            state = uiState, 
                            onLinkBorehole = { showBoreholeSelector = true }, 
                            viewModel = viewModel
                        )
                        1 -> CbrDataTab(uiState, viewModel)
                        2 -> CbrResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun CbrInfoTab(state: CbrUiState, onLinkBorehole: () -> Unit, viewModel: CBRViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Standard Identity Header
        Card(
            onClick = onLinkBorehole,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.borehole_linked), style = MaterialTheme.typography.labelSmall)
                    Text(state.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Icon(
                    imageVector = if (state.boreholeId.isNullOrEmpty()) Icons.Default.Link else Icons.Default.LinkOff,
                    contentDescription = "Toggle Link",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        SectionCard(title = "Test Configuration", icon = Icons.Outlined.Settings) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SegmentedControl(
                    label = "Test Mode",
                    options = listOf("Single Sample", "Design (3 Specimens)"),
                    selectedIndex = if (state.testType == CbrTestType.SINGLE) 0 else 1,
                    onOptionSelected = { viewModel.onTestTypeChange(if (it == 0) CbrTestType.SINGLE else CbrTestType.DESIGN) }
                )
                
                UnifiedStandardSelector(
                    currentStandard = TestStandard.safeValueOf(state.testInfo.testStandard),
                    onStandardChange = viewModel::onStandardChange
                )

                val currentLoadUnit = if (state.testType == CbrTestType.SINGLE) state.singleSampleState.loadUnit else state.designState.loadUnit
                UnifiedLoadUnitSelector(
                    currentUnit = currentLoadUnit,
                    onUnitChange = viewModel::onLoadUnitChange
                )

                if (currentLoadUnit == LoadUnit.DIAL) {
                    NeuralInput(
                        value = state.singleSampleState.provingRingFactor,
                        onValueChange = viewModel::onSingleProvingRingFactorChange,
                        label = stringResource(R.string.proving_ring_factor),
                        keyboardType = KeyboardType.Decimal
                    )
                }
            }
        }
    }
}

@Composable
fun CbrDataTab(state: CbrUiState, viewModel: CBRViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { viewModel.loadExampleData() }) {
                    Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.load_example_btn))
                }
            }
        }

        if (state.testType == CbrTestType.SINGLE) {
            item { SingleSampleDataEntry(state.singleSampleState, state, viewModel) }
        } else {
            item { DesignCbrDataEntry(state.designState, state, viewModel) }
        }

        item {
            Button(
                onClick = { viewModel.compute() },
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
fun SingleSampleDataEntry(state: SingleSampleState, fullState: CbrUiState, viewModel: CBRViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(title = "Sample Properties", icon = Icons.Outlined.Description) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    NeuralInput(value = state.dryDensity, onValueChange = viewModel::onSingleDensityChange, label = "Dry Density", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    FilledTonalIconButton(
                        onClick = { viewModel.toggleProctorSelector(true) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ManageSearch, contentDescription = "Import from Proctor")
                    }
                }
                
                NeuralInput(value = state.moistureContent, onValueChange = viewModel::onSingleMoistureChange, label = "Moisture (%)", modifier = Modifier.fillMaxWidth(), keyboardType = KeyboardType.Decimal)

                if (fullState.selectedProctorTest != null) {
                    ProctorLinkageCard(
                        boreholeNo = fullState.selectedProctorTest.test.testInfo.boreholeNo,
                        sampleNo = fullState.selectedProctorTest.test.testInfo.sampleNo,
                        onUnlink = { viewModel.onProctorReportSelected(null) }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuralInput(value = state.initialSwellReading, onValueChange = viewModel::onSingleInitialSwellReadingChange, label = "Initial Swell (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = state.finalSwellReading, onValueChange = viewModel::onSingleFinalSwellReadingChange, label = "Final Swell (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                }
            }
        }

        SectionCard(title = "Load-Penetration Data", icon = Icons.Outlined.TableChart) {
            CbrDataTable(
                points = state.points,
                penetrationInput = state.penetrationInput,
                dialInput = state.dialReadingInput,
                loadUnitLabel = stringResource(state.loadUnit.displayNameResId),
                onPenetrationChange = viewModel::onSinglePenetrationChange,
                onDialChange = viewModel::onSingleDialReadingChange,
                onAddPoint = viewModel::addSinglePoint,
                onRemovePoint = viewModel::removeSinglePoint
            )
        }
    }
}

@Composable
fun DesignCbrDataEntry(state: DesignState, fullState: CbrUiState, viewModel: CBRViewModel) {
    val activeSpecimen = state.specimens[state.activeSpecimenIndex]
    
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(title = "Proctor Reference", icon = Icons.Outlined.Analytics) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    NeuralInput(value = state.proctorMDD, onValueChange = viewModel::onProctorMDDChange, label = "Proctor MDD", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    FilledTonalIconButton(
                        onClick = { viewModel.toggleProctorSelector(true) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ManageSearch, contentDescription = "Import from Proctor")
                    }
                }
                
                NeuralInput(value = state.targetCompaction, onValueChange = viewModel::onTargetCompactionChange, label = "Target %", modifier = Modifier.fillMaxWidth(), keyboardType = KeyboardType.Decimal)

                if (fullState.selectedProctorTest != null) {
                    ProctorLinkageCard(
                        boreholeNo = fullState.selectedProctorTest.test.testInfo.boreholeNo,
                        sampleNo = fullState.selectedProctorTest.test.testInfo.sampleNo,
                        onUnlink = { viewModel.onProctorReportSelected(null) }
                    )
                }
            }
        }

        TabRow(selectedTabIndex = state.activeSpecimenIndex, containerColor = Color.Transparent) {
            state.specimens.forEachIndexed { index, spec ->
                Tab(selected = state.activeSpecimenIndex == index, onClick = { viewModel.onSpecimenSelected(index) }, text = { Text("${spec.blowCount} Blows") })
            }
        }

        SectionCard(title = "Specimen Properties", icon = Icons.Outlined.Assignment) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuralInput(value = activeSpecimen.achievedDryDensity, onValueChange = { viewModel.onSpecimenAchievedDryDensityChange(state.activeSpecimenIndex, it) }, label = "Dry Density", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = activeSpecimen.moistureContent, onValueChange = { viewModel.onSpecimenMoistureContentChange(state.activeSpecimenIndex, it) }, label = "Moisture (%)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuralInput(value = activeSpecimen.initialSwellReading, onValueChange = { viewModel.onSpecimenInitialSwellReadingChange(state.activeSpecimenIndex, it) }, label = "Initial Swell", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = activeSpecimen.finalSwellReading, onValueChange = { viewModel.onSpecimenFinalSwellReadingChange(state.activeSpecimenIndex, it) }, label = "Final Swell", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                }
            }
        }

        SectionCard(title = "Load-Penetration Data", icon = Icons.Outlined.TableChart) {
            CbrDataTable(
                points = activeSpecimen.points,
                penetrationInput = activeSpecimen.penetrationInput,
                dialInput = activeSpecimen.dialReadingInput,
                loadUnitLabel = stringResource(state.loadUnit.displayNameResId),
                onPenetrationChange = { viewModel.onSpecimenPenetrationChange(state.activeSpecimenIndex, it) },
                onDialChange = { viewModel.onSpecimenDialReadingChange(state.activeSpecimenIndex, it) },
                onAddPoint = { viewModel.addSpecimenPoint() },
                onRemovePoint = { viewModel.removeSpecimenPoint(it) }
            )
        }
    }
}

@Composable
fun CbrDataTable(
    points: List<CbrUiDataPoint>,
    penetrationInput: String,
    dialInput: String,
    loadUnitLabel: String,
    onPenetrationChange: (String) -> Unit,
    onDialChange: (String) -> Unit,
    onAddPoint: () -> Unit,
    onRemovePoint: (CbrUiDataPoint) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeuralInput(value = penetrationInput, onValueChange = onPenetrationChange, label = "Pen (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = dialInput, onValueChange = onDialChange, label = loadUnitLabel, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            IconButton(onClick = onAddPoint, modifier = Modifier.padding(top = 16.dp)) { Icon(Icons.Default.AddCircle, null, tint = MaterialTheme.colorScheme.primary) }
        }
        
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        
        points.forEach { point ->
            key(point.id) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${point.penetration} mm", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("${point.load} $loadUnitLabel", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    IconButton(onClick = { onRemovePoint(point) }) { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)) }
                }
            }
        }
    }
}

@Composable
fun CbrResultsTab(state: CbrUiState) {
    val hasResult = (state.testType == CbrTestType.SINGLE && state.singleSampleState.result != null) ||
                    (state.testType == CbrTestType.DESIGN && state.designState.designCbrResult != null)

    if (!hasResult) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.QueryStats, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                Text(stringResource(R.string.no_results_yet), color = MaterialTheme.colorScheme.outline)
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.testType == CbrTestType.SINGLE) {
                UnifiedSingleCbrResults(state.singleSampleState, state.chartBitmap)
            } else {
                UnifiedDesignCbrResults(state.designState, state.chartBitmap, state.designMultiCurveBitmap)
            }
        }
    }
}

@Composable
fun UnifiedSingleCbrResults(state: SingleSampleState, chartBitmap: Bitmap?) {
    val res = state.result ?: return
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric("Final CBR", String.format(Locale.US, "%.1f%%", res.finalCbrValue))
                VerticalDivider(Modifier.height(40.dp))
                ResultMetric("Swell", String.format(Locale.US, "%.2f%%", state.swellPercent ?: 0.0))
            }
        }

        // technical alerts
        if (res.isCorrected || res.needsRetest) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (res.isCorrected) {
                    AlertCard(
                        message = "Curve corrected for initial concavity. Offset: ${String.format("%.2f", res.correctionOffset)} mm",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        icon = Icons.Default.AutoFixHigh
                    )
                }
                if (res.needsRetest) {
                    AlertCard(
                        message = "Warning: CBR @ 5.08mm > 2.54mm. ASTM recommends repeating the test.",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        icon = Icons.Default.WarningAmber
                    )
                }
            }
        }

        SectionCard(title = "Load-Penetration Curve", icon = Icons.Outlined.ShowChart) {
            chartBitmap?.let { 
                Image(bitmap = it.asImageBitmap(), contentDescription = "CBR Chart", modifier = Modifier.fillMaxWidth().height(250.dp), contentScale = ContentScale.Fit) 
            }
        }

        SectionCard(title = "Analysis Details", icon = Icons.Outlined.FactCheck) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultDisplay("CBR @ 2.54mm", "${String.format("%.1f", res.cbrAt2_5)}%")
                ResultDisplay("CBR @ 5.08mm", "${String.format("%.1f", res.cbrAt5_0)}%")
                HorizontalDivider()
                res.insights.forEach { insight ->
                    Text("• $insight", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Composable
fun AlertCard(message: String, containerColor: Color, icon: ImageVector) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(message, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun UnifiedDesignCbrResults(state: DesignState, chartBitmap: Bitmap?, multiCurveBitmap: Bitmap?) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric("Design CBR", String.format(Locale.US, "%.1f%%", state.designCbrResult ?: 0.0))
                VerticalDivider(Modifier.height(40.dp))
                ResultMetric("Target Density", String.format(Locale.US, "%.3f", state.targetDensityResult ?: 0.0))
            }
        }

        SectionCard(title = "Combined Load-Penetration Curves", icon = Icons.Outlined.AutoGraph) {
            multiCurveBitmap?.let { 
                Image(bitmap = it.asImageBitmap(), contentDescription = "Design Curves", modifier = Modifier.fillMaxWidth().height(250.dp), contentScale = ContentScale.Fit) 
            } ?: Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                Text("Add data to generate combined chart", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
        }

        SectionCard(title = "Density-CBR Relationship", icon = Icons.Outlined.ShowChart) {
            chartBitmap?.let { 
                Image(bitmap = it.asImageBitmap(), contentDescription = "Design Chart", modifier = Modifier.fillMaxWidth().height(250.dp), contentScale = ContentScale.Fit) 
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedStandardSelector(currentStandard: TestStandard, onStandardChange: (TestStandard) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = currentStandard.name, onValueChange = {}, readOnly = true,
            label = { Text("Standard") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TestStandard.entries.forEach { std ->
                DropdownMenuItem(text = { Text(std.name) }, onClick = { onStandardChange(std); expanded = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedLoadUnitSelector(currentUnit: LoadUnit, onUnitChange: (LoadUnit) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = stringResource(currentUnit.displayNameResId), onValueChange = {}, readOnly = true,
            label = { Text("Load Unit") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            LoadUnit.entries.forEach { unit ->
                DropdownMenuItem(text = { Text(stringResource(unit.displayNameResId)) }, onClick = { onUnitChange(unit); expanded = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorSelectorSheet(
    reports: List<com.example.soillab.proctor.ProctorTestWithDetails>,
    onDismiss: () -> Unit,
    onSelected: (com.example.soillab.proctor.ProctorTestWithDetails) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(16.dp).padding(bottom = 32.dp)) {
            Text(stringResource(R.string.select_proctor_ref), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            
            if (reports.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_proctor_reports_found), color = MaterialTheme.colorScheme.outline)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(reports) { item ->
                        ElevatedCard(
                            onClick = { onSelected(item) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ListItem(
                                headlineContent = { Text("Sample: ${item.test.testInfo.sampleNo}") },
                                supportingContent = { 
                                    Text("MDD: ${String.format(Locale.US, "%.3f", item.result?.maxDryDensity)} | OMC: ${item.result?.optimumMoistureContent}%") 
                                },
                                trailingContent = { Text(item.test.testInfo.testDate) },
                                leadingContent = { Icon(Icons.Default.Link, contentDescription = "Link", tint = MaterialTheme.colorScheme.primary) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProctorLinkageCard(boreholeNo: String, sampleNo: String, onUnlink: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        ListItem(
            overlineContent = { Text(stringResource(R.string.linked_proctor)) },
            headlineContent = { Text("$boreholeNo / $sampleNo") },
            trailingContent = {
                IconButton(onClick = onUnlink) {
                    Icon(Icons.Default.LinkOff, contentDescription = "Unlink")
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CbrDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
