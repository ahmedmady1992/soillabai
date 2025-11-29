package com.example.soillab.cbr

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRTestScreenImproved(
    viewModel: CBRViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current
    val isEnabled = !uiState.isApproved
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.userMessage) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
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
            ModalDrawerSheet {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { scope.launch { drawerState.close() } }) { Icon(Icons.Default.Close, "Close") }
                    }
                    HorizontalDivider()
                    TestInfoSection(info = uiState.testInfo, onInfoChange = { viewModel.onTestInfoChange(it) }, isEnabled = isEnabled)
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.cbr_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1_XppFIOG1X7fGOC0l4sSG-wzaLz7RKYg?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        IconButton(onClick = { context.startActivity(intent) }) { Icon(Icons.AutoMirrored.Filled.LibraryBooks, "Specification") }
                        
                        IconButton(onClick = viewModel::saveReport, enabled = isEnabled) { Icon(Icons.Default.Save, "Save") }
                        
                        IconButton(onClick = {
                            isExporting = true
                            viewModel.exportToPdf(
                                onComplete = { uri ->
                                    isExporting = false
                                    val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/pdf")
                                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    }
                                    context.startActivity(Intent.createChooser(pdfIntent, context.getString(R.string.open_report)))
                                },
                                onError = { error ->
                                    isExporting = false
                                    Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                }
                            )
                        }, enabled = !isExporting) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, "Export PDF")
                        }

                        IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Outlined.EditNote, "Edit Header") }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { TestTypeSelector(selectedType = uiState.testType, onSelect = viewModel::onTestTypeChange, isEnabled = isEnabled) }
                
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }

                item {
                    DataPanel(title = "Test Equipment") {
                        NeuralInput(
                            value = uiState.singleSampleState.provingRingFactor,
                            onValueChange = viewModel::onSingleProvingRingFactorChange,
                            label = "Proving Ring Factor (kN/div)",
                            keyboardType = KeyboardType.Decimal,
                            isEnabled = isEnabled
                        )
                    }
                }

                if (uiState.testType == CbrTestType.SINGLE) {
                    item { SingleTestContent(viewModel = viewModel, state = uiState.singleSampleState, isEnabled = isEnabled) }
                } else {
                    item { DesignTestContent(viewModel = viewModel, state = uiState.designState, isEnabled = isEnabled) }
                }

                item {
                    ActionButtons(
                        onCompute = viewModel::compute,
                        onLoadExample = viewModel::loadExampleData,
                        computeEnabled = isEnabled
                    )
                }
                
                // RESULTS SECTION
                if (uiState.testType == CbrTestType.SINGLE && uiState.singleSampleState.result != null) {
                    item {
                        SingleCbrResultsSection(
                            state = uiState.singleSampleState,
                            onChartReady = { viewModel.setSingleChartBitmap(it) }
                        )
                    }
                } else if (uiState.testType == CbrTestType.DESIGN && uiState.designState.designCbrResult != null) {
                    item {
                        DesignCbrResultsSection(
                            designState = uiState.designState,
                            onChartReady = { viewModel.setDesignChartBitmap(it) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestTypeSelector(selectedType: CbrTestType, onSelect: (CbrTestType) -> Unit, isEnabled: Boolean) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
            onClick = { onSelect(CbrTestType.SINGLE) },
            selected = selectedType == CbrTestType.SINGLE,
            enabled = isEnabled
        ) { Text("Single Point") }
        SegmentedButton(
            shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
            onClick = { onSelect(CbrTestType.DESIGN) },
            selected = selectedType == CbrTestType.DESIGN,
            enabled = isEnabled
        ) { Text("Design (3-Point)") }
    }
}

@Composable
fun SingleTestContent(viewModel: CBRViewModel, state: SingleSampleState, isEnabled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DataPanel(title = "Sample Properties") {
             NeuralInput(value = state.moistureContent, onValueChange = viewModel::onSingleMoistureChange, label = "Moisture Content (%)", keyboardType = KeyboardType.Decimal, isEnabled = isEnabled)
             NeuralInput(value = state.dryDensity, onValueChange = viewModel::onSingleDensityChange, label = "Dry Density (g/cm³)", keyboardType = KeyboardType.Decimal, isEnabled = isEnabled)
        }
        CBRDataEntryPanel(
            penetrationInput = state.penetrationInput, dialReadingInput = state.dialReadingInput,
            points = state.points, onPenChange = viewModel::onSinglePenetrationChange,
            onDialChange = viewModel::onSingleDialReadingChange, onAddPoint = viewModel::addSinglePoint,
            onRemovePoint = viewModel::removeSinglePoint, isEnabled = isEnabled
        )
    }
}

@Composable
fun DesignTestContent(viewModel: CBRViewModel, state: DesignState, isEnabled: Boolean) {
    val activeSpecimen = state.specimens[state.activeSpecimenIndex]
    
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DataPanel("Design Parameters") {
            NeuralInput(value = state.proctorMDD, onValueChange = viewModel::onProctorMDDChange, label = "Proctor Max Dry Density (g/cm³)", keyboardType = KeyboardType.Decimal, isEnabled = isEnabled)
            NeuralInput(value = state.targetCompaction, onValueChange = viewModel::onTargetCompactionChange, label = "Target Compaction (%)", keyboardType = KeyboardType.Decimal, isEnabled = isEnabled)
        }

        TabRow(selectedTabIndex = state.activeSpecimenIndex) {
            state.specimens.forEachIndexed { index, specimen ->
                Tab(
                    selected = state.activeSpecimenIndex == index,
                    onClick = { viewModel.onActiveSpecimenChange(index) },
                    text = { Text("${specimen.blowCount} Blows") },
                    enabled = isEnabled
                )
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))

        DataPanel("Specimen Properties") {
            NeuralInput(value = activeSpecimen.moistureContent, onValueChange = { viewModel.onSpecimenMoistureContentChange(state.activeSpecimenIndex, it) }, label = "Moisture Content (%)", keyboardType = KeyboardType.Decimal, isEnabled = isEnabled)
            NeuralInput(value = activeSpecimen.achievedDryDensity, onValueChange = { viewModel.onSpecimenAchievedDryDensityChange(state.activeSpecimenIndex, it) }, label = "Achieved Dry Density (g/cm³)", keyboardType = KeyboardType.Decimal, isEnabled = isEnabled)
        }

        CBRDataEntryPanel(
            penetrationInput = activeSpecimen.penetrationInput, dialReadingInput = activeSpecimen.dialReadingInput,
            points = activeSpecimen.points, onPenChange = viewModel::onSpecimenPenetrationChange,
            onDialChange = viewModel::onSpecimenDialReadingChange, onAddPoint = viewModel::addSpecimenPoint,
            onRemovePoint = viewModel::removeSpecimenPoint, isEnabled = isEnabled
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRDataEntryPanel(
    penetrationInput: String, dialReadingInput: String, points: List<CbrUiDataPoint>,
    onPenChange: (String) -> Unit, onDialChange: (String) -> Unit, onAddPoint: () -> Unit,
    onRemovePoint: (CbrUiDataPoint) -> Unit, isEnabled: Boolean
) {
    val penetrationOptions = listOf(
        "0.64", "1.27", "1.91", "2.54", "3.81", "5.08", "7.62", "10.16", "12.7"
    )
    var expanded by remember { mutableStateOf(false) }

    DataPanel(title = stringResource(R.string.data_points)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = penetrationInput,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.penetration_mm)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor(),
                    enabled = isEnabled
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    penetrationOptions.forEach { selectionOption ->
                        DropdownMenuItem(
                            text = { Text(selectionOption) },
                            onClick = {
                                onPenChange(selectionOption)
                                expanded = false
                            }
                        )
                    }
                }
            }

            NeuralInput(
                value = dialReadingInput,
                onValueChange = onDialChange,
                label = stringResource(R.string.dial_reading),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Decimal,
                isEnabled = isEnabled
            )
        }
        Button(
            onClick = onAddPoint, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = isEnabled && penetrationInput.isNotBlank() && dialReadingInput.isNotBlank()
        ) { Text(stringResource(R.string.add_point)) }
        if (points.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Column(modifier = Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
                points.forEach { point ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Pen: ${point.penetration} mm, Dial: ${point.load}", modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemovePoint(point) }, enabled = isEnabled) { Icon(Icons.Default.Delete, "Delete") }
                    }
                }
            }
        }
    }
}

@Composable
fun SingleCbrResultsSection(state: SingleSampleState, onChartReady: (android.graphics.Bitmap) -> Unit = {}) {
    state.result ?: return
    DataPanel(title = "CBR Results") {
        ResultDisplay(title = "Final CBR Value", value = "${"%.1f".format(state.result.finalCbrValue)}%", isPrimary = true)
        
        Spacer(modifier = Modifier.height(16.dp))
        
        val factor = state.provingRingFactor.toDoubleOrNull() ?: 1.0
        val chartData = state.points.mapNotNull {
            val penetration = it.penetration.toFloatOrNull()
            val load = it.load.toFloatOrNull()
            if (penetration != null && load != null) {
                Entry(penetration, load * factor.toFloat())
            } else {
                null
            }
        }


        if (chartData.isNotEmpty()) {
            val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
            val onSurfaceColor = MaterialTheme.colorScheme.onSurface.toArgb()

            AndroidView(
                factory = { context -> LineChart(context) },
                modifier = Modifier.fillMaxWidth().height(250.dp),
                update = { chart ->
                    val dataSet = LineDataSet(chartData, "Stress vs. Penetration").apply {
                        color = primaryColor
                        valueTextColor = onSurfaceColor
                        lineWidth = 2.5f
                        setCircleColor(primaryColor)
                        circleRadius = 5f
                        setDrawFilled(true)
                        fillAlpha = 40
                        fillColor = primaryColor
                    }
                    chart.data = LineData(dataSet)
                    chart.axisLeft.axisMinimum = 0f
                    chart.axisRight.isEnabled = false
                    chart.xAxis.apply {
                        position = XAxis.XAxisPosition.BOTTOM
                        granularity = 1f
                    }
                    chart.description.text = "Penetration (mm)"
                    chart.axisLeft.axisLineColor = onSurfaceColor
                    chart.axisLeft.textColor = onSurfaceColor
                    chart.xAxis.axisLineColor = onSurfaceColor
                    chart.xAxis.textColor = onSurfaceColor
                    chart.legend.textColor = onSurfaceColor

                    chart.invalidate()
                    chart.post {
                        if (chart.width > 0 && chart.height > 0) {
                            onChartReady(chart.chartBitmap)
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun DesignCbrResultsSection(designState: DesignState, onChartReady: (android.graphics.Bitmap) -> Unit = {}) {
    DataPanel(title = "Design CBR Results") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Summary Table
            Column {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Specimen", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text("Density", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text("CBR (%)", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                }
                HorizontalDivider()
                designState.specimens.forEach { spec ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("${spec.blowCount} Blows", modifier = Modifier.weight(1f))
                        Text(spec.achievedDryDensity, modifier = Modifier.weight(1f))
                        Text(spec.result?.finalCbrValue?.let { "%.1f".format(it) } ?: "-", modifier = Modifier.weight(1f))
                    }
                }
            }

            HorizontalDivider()

            if (designState.designCbrResult != null && designState.targetDensityResult != null) {
                val title = "Design CBR at ${designState.targetCompaction}% (${"%.2f".format(designState.targetDensityResult)} g/cm³)"
                val value = "${"%.1f".format(designState.designCbrResult)}%"
                ResultDisplay(
                    title = title,
                    value = value,
                    isPrimary = true
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Density vs Log CBR Chart
            val chartData = designState.specimens.mapNotNull { spec ->
                spec.result?.let {
                    spec.achievedDryDensity.toDoubleOrNull()?.let { density ->
                        Entry(density.toFloat(), it.finalCbrValue.toFloat())
                    }
                }
            }
            
            if (chartData.size > 1) {
                val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
                val onSurfaceColor = MaterialTheme.colorScheme.onSurface.toArgb()
                 AndroidView(
                    factory = { context -> 
                        LineChart(context)
                    },
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    update = { chart ->
                        val dataSet = LineDataSet(chartData, "Density vs. CBR").apply {
                            color = primaryColor
                            valueTextColor = onSurfaceColor
                            lineWidth = 2.5f
                            setCircleColor(primaryColor)
                            circleRadius = 5f
                            setDrawFilled(true)
                            fillAlpha = 40
                            fillColor = primaryColor
                        }
                        chart.data = LineData(dataSet)
                        chart.axisLeft.axisMinimum = 0f
                        chart.axisRight.isEnabled = false
                        chart.xAxis.position = XAxis.XAxisPosition.BOTTOM
                        chart.description.isEnabled = false
                        chart.invalidate()
                        chart.post {
                            if (chart.width > 0 && chart.height > 0) {
                                onChartReady(chart.chartBitmap)
                            }
                        }
                    }
                )
            }
        }
    }
}
