package com.example.soillab.hydrometer

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.HydrometerResult
import com.example.soillab.data.HydrometerResultPoint
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.launch
import java.util.*
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerScreen(
    viewModel: HydrometerViewModel = hiltViewModel(),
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
            HydrometerDrawerContent(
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
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.Hydrometer(
                            soilWeight = uiState.soilWeight.toDoubleOrNull() ?: 50.0,
                            gs = uiState.specificGravity.toDoubleOrNull() ?: 2.70,
                            testTemp = uiState.testTemperature.toDoubleOrNull() ?: 22.0,
                            resultPoints = res.resultPoints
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
                                    Text(stringResource(R.string.hydrometer_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.HYDROMETER.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                        0 -> HydrometerInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> HydrometerDataTab(uiState, viewModel)
                        2 -> HydrometerResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun HydrometerInfoTab(state: HydrometerUiState, onLinkBorehole: () -> Unit, viewModel: HydrometerViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Core Identity Header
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

        UnifiedHydrometerSetupPanel(
            uiState = state,
            onHydrometerTypeChange = viewModel::onHydrometerTypeChange,
            onSoilWeightChange = viewModel::onSoilWeightChange,
            onSpecificGravityChange = viewModel::onSpecificGravityChange,
            onDispersingAgentCorrectionChange = viewModel::onDispersingAgentCorrectionChange,
            onMeniscusCorrectionChange = viewModel::onMeniscusCorrectionChange,
            onZeroCorrectionChange = viewModel::onZeroCorrectionChange,
            onTestTemperatureChange = viewModel::onTestTemperatureChange
        )
    }
}

@Composable
fun HydrometerDataTab(state: HydrometerUiState, viewModel: HydrometerViewModel) {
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
                        Text("Simulate sedimentation sequence", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
            UnifiedHydrometerReadingPanel(
                readings = state.readings,
                onAddReading = viewModel::addReading,
                onAddStandardProtocol = viewModel::addStandardProtocolReadings,
                onRemoveReading = viewModel::removeReading,
                onReadingChanged = viewModel::onReadingChanged
            )
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun HydrometerResultsTab(state: HydrometerUiState) {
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
            UnifiedHydrometerResultPanel(state.result)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedHydrometerSetupPanel(
    uiState: HydrometerUiState,
    onHydrometerTypeChange: (HydrometerType) -> Unit,
    onSoilWeightChange: (String) -> Unit,
    onSpecificGravityChange: (String) -> Unit,
    onDispersingAgentCorrectionChange: (String) -> Unit,
    onMeniscusCorrectionChange: (String) -> Unit,
    onZeroCorrectionChange: (String) -> Unit,
    onTestTemperatureChange: (String) -> Unit
) {
    SectionCard(title = stringResource(R.string.hydrometer_setup_title), icon = Icons.Outlined.Settings) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(
                    value = uiState.hydrometerType.name, onValueChange = {}, readOnly = true,
                    label = { Text(stringResource(R.string.hydrometer_type_label)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    HydrometerType.entries.forEach { type ->
                        DropdownMenuItem(text = { Text(type.name) }, onClick = { onHydrometerTypeChange(type); expanded = false })
                    }
                }
            }

            NeuralInput(value = uiState.specificGravity, onValueChange = onSpecificGravityChange, label = stringResource(R.string.gs_label), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.soilWeight, onValueChange = onSoilWeightChange, label = stringResource(R.string.soil_weight_label), keyboardType = KeyboardType.Decimal)
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = uiState.dispersingAgentCorrection, onValueChange = onDispersingAgentCorrectionChange, label = stringResource(R.string.cd_label), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = uiState.meniscusCorrection, onValueChange = onMeniscusCorrectionChange, label = stringResource(R.string.cm_label), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = uiState.zeroCorrection, onValueChange = onZeroCorrectionChange, label = stringResource(R.string.cz_label), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            NeuralInput(value = uiState.testTemperature, onValueChange = onTestTemperatureChange, label = stringResource(R.string.test_temp_label), keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun UnifiedHydrometerReadingPanel(
    readings: List<HydrometerReading>,
    onAddReading: () -> Unit,
    onAddStandardProtocol: () -> Unit,
    onRemoveReading: (String) -> Unit,
    onReadingChanged: (String, String, String, String) -> Unit
) {
    SectionCard(title = stringResource(R.string.hydrometer_readings_title), icon = Icons.Outlined.Input) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddReading,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.manual_btn), fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = onAddStandardProtocol,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.History, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.standard_btn), fontSize = 13.sp)
                }
            }

            // --- Professional Table Header ---
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("#", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.time_min_col), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.reading_r_col), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.temp_c_col), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(40.dp)) // Space for delete icon
                }
            }

            // --- Zebra Striped Data Rows ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
            ) {
                readings.forEachIndexed { index, reading ->
                    val isEven = index % 2 == 0
                    key(reading.id) {
                        Surface(
                            color = if (isEven) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Index Column
                                Text(
                                    text = (index + 1).toString(),
                                    modifier = Modifier.width(30.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                // Data Columns
                                Box(modifier = Modifier.weight(1f).padding(horizontal = 2.dp)) {
                                    GridInput(
                                        value = reading.elapsedTime,
                                        label = "Min",
                                        onValueChange = { onReadingChanged(reading.id, it, reading.hydrometerReading, reading.temperature) }
                                    )
                                }
                                Box(modifier = Modifier.weight(1f).padding(horizontal = 2.dp)) {
                                    GridInput(
                                        value = reading.hydrometerReading,
                                        label = "R",
                                        onValueChange = { onReadingChanged(reading.id, reading.elapsedTime, it, reading.temperature) }
                                    )
                                }
                                Box(modifier = Modifier.weight(1f).padding(horizontal = 2.dp)) {
                                    GridInput(
                                        value = reading.temperature,
                                        label = "°C",
                                        onValueChange = { onReadingChanged(reading.id, reading.elapsedTime, reading.hydrometerReading, it) }
                                    )
                                }

                                // Delete Column
                                IconButton(
                                    onClick = { onRemoveReading(reading.id) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (index < readings.size - 1) {
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
                
                if (readings.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.no_readings_added), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

@Composable
fun UnifiedHydrometerResultPanel(result: HydrometerResult) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(title = stringResource(R.string.grain_size_dist_title), icon = Icons.Outlined.ShowChart) {
            Box(Modifier.fillMaxWidth().height(280.dp).padding(8.dp)) {
                UnifiedHydrometerGraph(result.resultPoints)
            }
        }

        SectionCard(title = stringResource(R.string.calculated_points_title), icon = Icons.Outlined.TableRows) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                result.resultPoints.forEach { point ->
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column {
                            Text("${stringResource(R.string.time_min_col).substringBefore(" ")}: ${point.reading.elapsedTime}", style = MaterialTheme.typography.labelSmall)
                            Text("D: ${String.format("%.4f", point.particleDiameter)} mm", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                        ResultMetric(stringResource(R.string.finer_label), "${String.format("%.1f", point.percentFiner)}%")
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
fun UnifiedHydrometerGraph(points: List<HydrometerResultPoint>) {
    val primary = MaterialTheme.colorScheme.primary.toArgb()
    val onSurface = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val distributionLabel = stringResource(R.string.distribution_legend)

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false; setBackgroundColor(Color.Transparent.toArgb())
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM; textColor = onSurface
                    valueFormatter = object : ValueFormatter() {
                        override fun getAxisLabel(v: Float, axis: com.github.mikephil.charting.components.AxisBase?): String = 
                            String.format(Locale.ROOT, "%.3f", 10f.pow(-v))
                    }
                }
                axisLeft.apply { textColor = onSurface; axisMinimum = 0f; axisMaximum = 100f }
                axisRight.isEnabled = false
            }
        },
        update = { chart ->
            val valid = points.filter { it.particleDiameter > 0 }.sortedByDescending { it.particleDiameter }
            if (valid.isEmpty()) { chart.clear(); return@AndroidView }

            val set = LineDataSet(valid.map { Entry(-log10(it.particleDiameter.toFloat()), it.percentFiner.toFloat()) }, distributionLabel).apply {
                color = primary; lineWidth = 3f; setCircleColor(primary); circleRadius = 4f; setDrawValues(false)
            }
            chart.data = LineData(set)
            chart.invalidate()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
