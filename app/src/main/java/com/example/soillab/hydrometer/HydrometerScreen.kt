package com.example.soillab.hydrometer

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerScreen(
    viewModel: HydrometerViewModel,
    projectViewModel: ProjectViewModel,
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var isExporting by remember { mutableStateOf(false) }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
    
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false },
            onBoreholeCreated = { borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false }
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
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.hydrometer_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, contentDescription = "Save") }
                        IconButton(onClick = {
                            isExporting = true
                            viewModel.exportToPdf(
                                onComplete = { uri ->
                                    isExporting = false
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/pdf")
                                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(intent, "Open Report"))
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "No PDF viewer found.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onError = { error ->
                                    isExporting = false
                                    Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                }
                            )
                        }, enabled = !isExporting && uiState.result != null) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.selectedBorehole?.boreholeName ?: uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { viewModel.requestBoreholeLink() },
                            actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                        )
                    }
                }
                item { HydrometerSetupPanel(data = uiState.data, onDataChange = viewModel::onDataChange) }
                
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.hydrometer_readings_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { viewModel.loadExampleData() }) {
                            Text(stringResource(R.string.load_example_btn))
                        }
                    }
                }

                item {
                    HydrometerReadingPanel(
                        readings = uiState.data.hydrometerReadings,
                        onAddReading = viewModel::addReading,
                        onRemoveReading = viewModel::removeReading,
                        onReadingChanged = viewModel::onReadingChanged
                    )
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = viewModel::calculateResults, Modifier.weight(1f)) { Text("Calculate") }
                        OutlinedButton(onClick = viewModel::clearData, Modifier.weight(1f)) { Text("Clear") }
                    }
                }
                item {
                    AnimatedVisibility(visible = uiState.isCalculated && uiState.result != null) {
                        uiState.result?.let { HydrometerResultPanel(result = it) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@Composable
fun HydrometerSetupPanel(data: HydrometerData, onDataChange: (HydrometerData) -> Unit) {
    DataPanel(title = stringResource(R.string.hydrometer_setup_title)) {
        NeuralInput(value = data.specificGravity, onValueChange = { onDataChange(data.copy(specificGravity = it)) }, label = "Specific Gravity of Soil (Gs)")
         NeuralInput(value = data.soilWeight, onValueChange = { onDataChange(data.copy(soilWeight = it)) }, label = "Mass of Dry Soil (g)")
        NeuralInput(value = data.dispersingAgentCorrection, onValueChange = { onDataChange(data.copy(dispersingAgentCorrection = it)) }, label = "Composite Correction")
        NeuralInput(value = data.meniscusCorrection, onValueChange = { onDataChange(data.copy(meniscusCorrection = it)) }, label = "Meniscus Correction")
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HydrometerReadingPanel(
    readings: List<HydrometerReadingPoint>,
    onAddReading: () -> Unit,
    onRemoveReading: (Int) -> Unit,
    onReadingChanged: (Int, String, String, String) -> Unit
) {
    DataPanel(title = "") { // Title removed because it's now handled by the Row above
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Using LazyColumn for a performance-efficient list
            LazyColumn(
                modifier = Modifier.heightIn(max = 300.dp), // A constrained height is crucial inside another scrollable
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = readings,
                    key = { it.id } // The key provides a huge performance boost for list changes
                ) { reading ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.animateItemPlacement() // Animate adds/removes for better UX
                    ) {
                        NeuralInput(value = reading.elapsedTime, onValueChange = { onReadingChanged(reading.id, it, reading.hydrometerReading, reading.temperature) }, label = "Time (min)", modifier = Modifier.weight(1f))
                        NeuralInput(value = reading.hydrometerReading, onValueChange = { onReadingChanged(reading.id, reading.elapsedTime, it, reading.temperature) }, label = "Reading", modifier = Modifier.weight(1f))
                        NeuralInput(value = reading.temperature, onValueChange = { onReadingChanged(reading.id, reading.elapsedTime, reading.hydrometerReading, it) }, label = "Temp (°C)", modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveReading(reading.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            Button(onClick = onAddReading, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Add Reading")
            }
        }
    }
}

@Composable
fun HydrometerResultPanel(result: HydrometerResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            result.hydrometerResultPoints.forEach { point ->
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("Time: ${point.reading.elapsedTime} min", style = MaterialTheme.typography.bodySmall)
                    Text("D: ${String.format("%.4f", point.particleDiameter)} mm", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("Finer: ${String.format("%.1f", point.percentFiner)}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
            }
        }
    }
}
