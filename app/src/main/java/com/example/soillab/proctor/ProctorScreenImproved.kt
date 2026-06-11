package com.example.soillab.proctor

import android.app.Activity
import android.content.Intent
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorScreenImproved(
    viewModel: ProctorViewModel = hiltViewModel(),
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

    if (uiState.isCalculatorOpen) {
        MoistureContentCalculatorDialog(
            onDismiss = { viewModel.showMoistureCalculator(false) },
            onCalculate = { moisture ->
                viewModel.onMoistureChange(moisture)
                viewModel.showMoistureCalculator(false)
            }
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
                projectViewModel.uiState.value.currentProject?.let { currentProject ->
                    viewModel.onBoreholeSelected(currentProject, borehole)
                }
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ProctorDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        AIBotWrapper(
            showButton = uiState.result != null,
            aiViewModel = aiViewModel,
            onBotOpen = {
                uiState.result?.let { res ->
                    aiViewModel.analyzeTest(
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.Proctor(
                            mdd = res.maxDryDensity,
                            omc = res.optimumMoistureContent,
                            type = if (uiState.testType == ProctorTestType.MODIFIED) "Modified" else "Standard"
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
                                    Text(stringResource(R.string.proctor_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.PROCTOR_TEST.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                        0 -> ProctorInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> ProctorDataTab(uiState, viewModel)
                        2 -> ProctorResultsTab(uiState, viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun ProctorInfoTab(state: ProctorUiState, onLinkBorehole: () -> Unit, viewModel: ProctorViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Core Identity Header
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onLinkBorehole() },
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

        ProctorSetupPanel(
            uiState = state,
            onTestTypeChange = viewModel::onTestTypeChange,
            onMoldTypeChange = viewModel::onMoldTypeChange,
            onCompactionMethodChange = viewModel::onCompactionMethodChange,
            onMoldWeightChange = viewModel::onMoldWeightChange,
            onMoldVolumeChange = viewModel::onMoldVolumeChange
        )

        ProctorOversizePanel(
            percentage = state.oversizePercentage,
            gs = state.oversizeGs,
            absorption = state.oversizeAbsorption,
            onPercentageChange = viewModel::onOversizePercentageChange,
            onGsChange = viewModel::onOversizeGsChange,
            onAbsorptionChange = viewModel::onOversizeAbsorptionChange
        )
    }
}

@Composable
fun ProctorDataTab(state: ProctorUiState, viewModel: ProctorViewModel) {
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
                        Text("Simulate randomized compaction test points", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
            ProctorDataEntryPanel(
                uiState = state,
                onWetSoilMoldChange = viewModel::onWetSoilMoldChange,
                onMoistureChange = viewModel::onMoistureChange,
                onAddPoint = viewModel::addPoint,
                onRemovePoint = viewModel::removePoint,
                onShowCalculator = { viewModel.showMoistureCalculator(true) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun ProctorResultsTab(state: ProctorUiState, viewModel: ProctorViewModel) {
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
            UnifiedProctorResultsSection(
                result = state.result,
                points = state.dataPoints
            )
        }
    }
}

@Composable
fun UnifiedProctorResultsSection(
    result: ProctorResult,
    points: List<ProctorDataPointUiModel>
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    ResultMetric("Lab MDD", String.format(Locale.US, "%.3f", result.maxDryDensity))
                    VerticalDivider(Modifier.height(40.dp))
                    ResultMetric("Lab OMC", String.format(Locale.US, "%.1f%%", result.optimumMoistureContent))
                }
                
                if (result.isOversizeCorrectionApplied) {
                    HorizontalDivider(Modifier.padding(vertical = 12.dp))
                    Text("ASTM D4718 Corrected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        ResultMetric("Corrected MDD", String.format(Locale.US, "%.3f", result.correctedMDD ?: 0f))
                        VerticalDivider(Modifier.height(40.dp))
                        ResultMetric("Corrected OMC", String.format(Locale.US, "%.1f%%", result.correctedOMC ?: 0f))
                    }
                }
            }
        }

        SectionCard(title = "Compaction Curve", icon = Icons.Outlined.ShowChart) {
            ProctorChart(result = result, points = points, modifier = Modifier.fillMaxWidth().height(320.dp))
        }

        SectionCard(title = stringResource(R.string.prediction_panel_title), icon = Icons.Outlined.Psychology) {
             result.predictedSoakedCBR?.let { 
                ResultDisplayWithInfo(title = stringResource(R.string.proctor_predicted_cbr), value = String.format(Locale.US, "~ %.0f%%", it), infoTitleResId = R.string.info_prediction_title, infoContentResId = R.string.info_prediction_content) 
            }
            result.swellPotential?.let { ResultDisplayWithInfo(title = stringResource(R.string.proctor_swell_potential), value = it.name, infoTitleResId = R.string.info_swell_title, infoContentResId = R.string.info_swell_content) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorSetupPanel(
    uiState: ProctorUiState,
    onTestTypeChange: (ProctorTestType) -> Unit,
    onMoldTypeChange: (MoldType) -> Unit,
    onCompactionMethodChange: (CompactionMethod) -> Unit,
    onMoldWeightChange: (String) -> Unit,
    onMoldVolumeChange: (String) -> Unit
) {
    SectionCard(title = stringResource(R.string.proctor_setup_title), icon = Icons.Outlined.Settings) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(
                            value = stringResource(uiState.testType.displayNameResId),
                            onValueChange = {}, readOnly = true, label = { Text("Standard") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            ProctorTestType.entries.forEach { type ->
                                DropdownMenuItem(text = { Text(stringResource(type.displayNameResId)) }, onClick = { onTestTypeChange(type); expanded = false })
                            }
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(
                            value = uiState.moldType.name.replace("_", " "),
                            onValueChange = {}, readOnly = true, label = { Text("Mold Size") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            MoldType.entries.forEach { type ->
                                DropdownMenuItem(text = { Text(type.name.replace("_", " ")) }, onClick = { onMoldTypeChange(type); expanded = false })
                            }
                        }
                    }
                }
            }

            var methodExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = methodExpanded, onExpandedChange = { methodExpanded = !methodExpanded }) {
                OutlinedTextField(
                    value = uiState.compactionMethod.name.replace("_", " "),
                    onValueChange = {}, readOnly = true, label = { Text("ASTM Compaction Method") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(methodExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = methodExpanded, onDismissRequest = { methodExpanded = false }) {
                    CompactionMethod.entries.forEach { method ->
                        DropdownMenuItem(text = { Text(method.name.replace("_", " ")) }, onClick = { onCompactionMethodChange(method); methodExpanded = false })
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = uiState.moldWeight, onValueChange = onMoldWeightChange, label = "Mold Mass (g)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = uiState.moldVolume, onValueChange = onMoldVolumeChange, label = "Volume (cm³)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
        }
    }
}

@Composable
fun ProctorOversizePanel(
    percentage: String,
    gs: String,
    absorption: String,
    onPercentageChange: (String) -> Unit,
    onGsChange: (String) -> Unit,
    onAbsorptionChange: (String) -> Unit
) {
    SectionCard(title = "Oversize Correction (ASTM D4718)", icon = Icons.Outlined.Scale) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Enter data if >5% is retained on 3/4\" (19mm) or No.4 (4.75mm) sieve.", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            NeuralInput(value = percentage, onValueChange = onPercentageChange, label = "Oversize Percentage (%)", keyboardType = KeyboardType.Decimal)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = gs, onValueChange = onGsChange, label = "Oversize Gs", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = absorption, onValueChange = onAbsorptionChange, label = "Absorption (%)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
        }
    }
}

@Composable
fun ProctorDataEntryPanel(
    uiState: ProctorUiState,
    onWetSoilMoldChange: (String) -> Unit,
    onMoistureChange: (String) -> Unit,
    onAddPoint: () -> Unit,
    onRemovePoint: (ProctorDataPointUiModel) -> Unit,
    onShowCalculator: () -> Unit
) {
    SectionCard(title = stringResource(R.string.proctor_data_entry_title), icon = Icons.Outlined.Input) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NeuralInput(value = uiState.currentWetSoilMold, onValueChange = onWetSoilMoldChange, label = stringResource(R.string.proctor_wet_soil_mold_g), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    NeuralInput(value = uiState.currentMoisture, onValueChange = onMoistureChange, label = stringResource(R.string.proctor_moisture_content_percent), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    IconButton(onClick = onShowCalculator, modifier = Modifier.padding(top = 16.dp)) {
                        Icon(Icons.Default.Calculate, contentDescription = "Calculator")
                    }
                }
            }
            Button(onClick = onAddPoint, modifier = Modifier.fillMaxWidth(), enabled = uiState.currentWetSoilMold.isNotBlank() && uiState.currentMoisture.isNotBlank()) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_point))
            }
            
            uiState.dataPoints.forEach { point ->
                key(point.id) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "w: ${point.moistureContent}% | γd: ${String.format(Locale.US, "%.3f", point.dryDensity)}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onRemovePoint(point) }) { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)) }
                    }
                }
            }
        }
    }
}

@Composable
fun ProctorChart(result: ProctorResult, points: List<ProctorDataPointUiModel>, modifier: Modifier = Modifier) {
    val onSurface = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val primary = MaterialTheme.colorScheme.primary.toArgb()

    val curveEntries by remember(result.fittedCurvePoints) {
        derivedStateOf { result.fittedCurvePoints.map { Entry(it.mc, it.dd) } }
    }
    val pointEntries by remember(points) {
        derivedStateOf { points.map { Entry(it.moistureContent.toFloatOrNull() ?: 0f, it.dryDensity.toFloat()) } }
    }

    AndroidView(
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false; setBackgroundColor(Color.Transparent.toArgb())
                xAxis.apply { position = XAxis.XAxisPosition.BOTTOM; textColor = onSurface; isGranularityEnabled = true; axisMinimum = 0f; axisMaximum = 30f }
                axisLeft.textColor = onSurface; axisRight.isEnabled = false
                legend.apply { textColor = onSurface; verticalAlignment = Legend.LegendVerticalAlignment.TOP; horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER }
            }
        },
        update = { chart ->
            val curveSet = LineDataSet(curveEntries, "Compaction Curve").apply { 
                color = primary
                lineWidth = 3f
                setDrawCircles(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
                setDrawValues(false) // Disable cluttering labels along the curve
            }
            val pointSet = LineDataSet(pointEntries, "Lab Points").apply { 
                color = primary
                setCircleColor(primary)
                circleRadius = 5f
                lineWidth = 0f
                setDrawValues(true) // Keep labels for actual data points only
                valueTextColor = primary
                valueTextSize = 8f
            }
            
            chart.axisLeft.removeAllLimitLines()
            chart.axisLeft.addLimitLine(LimitLine(result.maxDryDensity, "MDD").apply { 
                lineColor = primary
                lineWidth = 1f
                enableDashedLine(10f, 10f, 0f)
                labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
                textColor = primary
                textSize = 10f
            })
            
            chart.xAxis.removeAllLimitLines()
            chart.xAxis.addLimitLine(LimitLine(result.optimumMoistureContent, "OMC").apply { 
                lineColor = primary
                lineWidth = 1f
                enableDashedLine(10f, 10f, 0f)
                labelPosition = LimitLine.LimitLabelPosition.RIGHT_BOTTOM
                textColor = primary
                textSize = 10f
            })
            
            chart.data = LineData(mutableListOf<ILineDataSet>(curveSet, pointSet))
            
            // Adjust Y-Axis to focus on results
            val minDD = (points.mapNotNull { it.dryDensity.toFloat() }.minOrNull() ?: 1.5f)
            chart.axisLeft.axisMinimum = (minDD * 0.85f).coerceAtLeast(1.0f)
            chart.axisLeft.axisMaximum = (result.maxDryDensity * 1.15f).coerceAtMost(3.0f)

            chart.invalidate()
        },
        modifier = modifier
    )
}
