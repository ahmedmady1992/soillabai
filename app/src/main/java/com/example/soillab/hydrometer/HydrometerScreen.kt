package com.example.soillab.hydrometer

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.* 
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.* 
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.R
import com.example.soillab.data.HydrometerResult
import com.example.soillab.data.HydrometerResultPoint
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerScreen(
    viewModel: HydrometerViewModel,
    projectViewModel: ProjectViewModel,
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
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { 
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.hydrometer_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(AppScreen.HYDROMETER.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    },
                    navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1AEpk5FD3UHV7J33dx9gPLMpceOEWK2UA?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D7928")
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            TextButton(onClick = { context.startActivity(intent) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.LibraryBooks,
                                    contentDescription = "Open Specification",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.specification))
                            }
                        }
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, contentDescription = "Save") }
                        IconButton(onClick = {
                            val activity = context as Activity
                            RewardedAdManager.showAd(activity) {
                                isExporting = true
                                Toast.makeText(context, "Exporting PDF...", Toast.LENGTH_SHORT).show()
                                viewModel.exportToPdf(
                                    onComplete = { uri ->
                                        isExporting = false
                                        Toast.makeText(context, "PDF saved to Downloads", Toast.LENGTH_LONG).show()
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(viewIntent)
                                    },
                                    onError = { errorMsg ->
                                        isExporting = false
                                        Toast.makeText(context, "Error: $errorMsg", Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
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
                            value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.boreholeId != null) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item { 
                    HydrometerSetupPanel(
                        uiState = uiState, 
                        onHydrometerTypeChange = viewModel::onHydrometerTypeChange,
                        onSoilWeightChange = viewModel::onSoilWeightChange,
                        onSpecificGravityChange = viewModel::onSpecificGravityChange,
                        onHygroscopicMoistureChange = viewModel::onHygroscopicMoistureChange,
                        onDispersingAgentCorrectionChange = viewModel::onDispersingAgentCorrectionChange,
                        onMeniscusCorrectionChange = viewModel::onMeniscusCorrectionChange,
                        onZeroCorrectionChange = viewModel::onZeroCorrectionChange,
                        onTestTemperatureChange = viewModel::onTestTemperatureChange
                    ) 
                }
                
                item {
                    Text(
                        stringResource(R.string.hydrometer_readings_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    HydrometerReadingPanel(
                        readings = uiState.readings,
                        onAddReading = viewModel::addReading,
                        onRemoveReading = viewModel::removeReading,
                        onReadingChanged = viewModel::onReadingChanged
                    )
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = viewModel::calculateResults, Modifier.weight(1f)) { Text("Calculate") }
                        OutlinedButton(onClick = viewModel::loadExampleData, Modifier.weight(1f)) { Text("تحميل مثال") }
                    }
                }
                item {
                    AnimatedVisibility(visible = uiState.result != null) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerSetupPanel(
    uiState: HydrometerUiState,
    onHydrometerTypeChange: (HydrometerType) -> Unit,
    onSoilWeightChange: (String) -> Unit,
    onSpecificGravityChange: (String) -> Unit,
    onHygroscopicMoistureChange: (String) -> Unit,
    onDispersingAgentCorrectionChange: (String) -> Unit,
    onMeniscusCorrectionChange: (String) -> Unit,
    onZeroCorrectionChange: (String) -> Unit,
    onTestTemperatureChange: (String) -> Unit
) {
    DataPanel(title = stringResource(R.string.hydrometer_setup_title)) {
        var hydrometerTypeExpanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(expanded = hydrometerTypeExpanded, onExpandedChange = { hydrometerTypeExpanded = !hydrometerTypeExpanded }) {
            OutlinedTextField(
                value = uiState.hydrometerType.name,
                onValueChange = {}, readOnly = true,
                label = { Text("Hydrometer Type") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hydrometerTypeExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = hydrometerTypeExpanded, onDismissRequest = { hydrometerTypeExpanded = false }) {
                HydrometerType.entries.forEach { type ->
                    DropdownMenuItem(text = { Text(type.name) }, onClick = { onHydrometerTypeChange(type); hydrometerTypeExpanded = false })
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        NeuralInput(value = uiState.specificGravity, onValueChange = onSpecificGravityChange, label = "Specific Gravity of Soil (Gs)", keyboardType = KeyboardType.Decimal)
        NeuralInput(value = uiState.soilWeight, onValueChange = onSoilWeightChange, label = "Mass of Dry Soil (g)", keyboardType = KeyboardType.Decimal)
        NeuralInput(value = uiState.dispersingAgentCorrection, onValueChange = onDispersingAgentCorrectionChange, label = "Dispersing Agent Correction", keyboardType = KeyboardType.Decimal)
        NeuralInput(value = uiState.meniscusCorrection, onValueChange = onMeniscusCorrectionChange, label = "Meniscus Correction", keyboardType = KeyboardType.Decimal)
        NeuralInput(value = uiState.zeroCorrection, onValueChange = onZeroCorrectionChange, label = "Zero Correction", keyboardType = KeyboardType.Decimal)
        NeuralInput(value = uiState.testTemperature, onValueChange = onTestTemperatureChange, label = "Calibration Temperature (°C)", keyboardType = KeyboardType.Decimal)
    }
}

@Composable
fun HydrometerReadingPanel(
    readings: List<HydrometerReading>,
    onAddReading: () -> Unit,
    onRemoveReading: (String) -> Unit,
    onReadingChanged: (String, String, String, String) -> Unit
) {
    DataPanel(title = "") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            readings.forEach { reading ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NeuralInput(value = reading.elapsedTime, onValueChange = { onReadingChanged(reading.id, it, reading.hydrometerReading, reading.temperature) }, label = "Time (min)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = reading.hydrometerReading, onValueChange = { onReadingChanged(reading.id, reading.elapsedTime, it, reading.temperature) }, label = "Reading", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = reading.temperature, onValueChange = { onReadingChanged(reading.id, reading.elapsedTime, reading.hydrometerReading, it) }, label = "Temp (°C)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    IconButton(onClick = { onRemoveReading(reading.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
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
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(Modifier.fillMaxSize().padding(12.dp)) {
                HydrometerGraph(result.resultPoints)
            }
        }

        DataPanel(title = stringResource(R.string.analysis_results)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                result.resultPoints.forEach { point ->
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
}


@Composable
fun HydrometerGraph(points: List<HydrometerResultPoint>) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false
                setBackgroundColor(Color.Transparent.toArgb())
                setNoDataText("No data available")
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    textColor = onSurfaceVariantColor.toArgb()
                    gridColor = onSurfaceVariantColor.copy(alpha = 0.1f).toArgb()
                    setLabelCount(6, true)
                    valueFormatter = object : ValueFormatter() {
                        override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String {
                            return String.format(Locale.ROOT, "%.3f", 10f.pow(-value))
                        }
                    }
                }
                axisLeft.apply {
                    textColor = onSurfaceVariantColor.toArgb()
                    gridColor = onSurfaceVariantColor.copy(alpha = 0.1f).toArgb()
                    axisMinimum = 0f
                    axisMaximum = 100f
                }
                axisRight.isEnabled = false
                legend.isEnabled = true
                legend.textColor = onSurfaceVariantColor.toArgb()
            }
        },
        update = { chart ->
            val validPoints = points
                .filter { it.particleDiameter > 0 && it.percentFiner >= 0 }
                .sortedByDescending { it.particleDiameter }

            if (validPoints.isEmpty()) {
                chart.clear()
                return@AndroidView
            }

            val entries = validPoints.map {
                Entry(-log10(it.particleDiameter.toFloat()), it.percentFiner.toFloat())
            }

            val dataSet = LineDataSet(entries, "Grain Size Distribution").apply {
                color = primaryColor.toArgb()
                lineWidth = 3f
                setCircleColor(primaryColor.toArgb())
                circleRadius = 4f
                setDrawValues(false)
                mode = LineDataSet.Mode.LINEAR
            }

            val maxParticleSize = validPoints.first().particleDiameter.toFloat()
            val minParticleSize = validPoints.last().particleDiameter.toFloat()

            chart.xAxis.axisMinimum = -log10(maxParticleSize) - 0.1f
            chart.xAxis.axisMaximum = -log10(minParticleSize) + 0.1f

            chart.data = LineData(dataSet)
            chart.invalidate()
        }
    )
}
