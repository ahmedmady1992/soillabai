package com.example.soillab.cbr
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material3.*
import androidx.compose.material3.MenuAnchorType // Added import
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.util.ChartGenerator
import com.example.soillab.util.RewardedAdManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRTestScreenImproved(
    viewModel: CBRViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isEnabled = !uiState.isApproved
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isExporting by remember { mutableStateOf(false) }
    val openReportString = stringResource(R.string.open_report)
    val noPdfViewerFoundString = stringResource(R.string.no_pdf_viewer_found)

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(uiState.singleSampleState.result) {
        val result = uiState.singleSampleState.result
        if (result != null) {
            val bitmap = ChartGenerator.generateCbrChart(result, context)
            viewModel.setChartBitmap(bitmap)
        }
    }
    LaunchedEffect(uiState.designState.designCbrResult) {
        val designState = uiState.designState
        val targetDensity = designState.targetDensityResult
        val designCbr = designState.designCbrResult
        if (targetDensity != null && designCbr != null) {
            val specimenResults = designState.specimens.mapNotNull {
                it.result?.finalCbrValue?.let { cbr ->
                    it.achievedDryDensity.toDoubleOrNull()?.let { dens ->
                        DesignCbrCalculator.SpecimenResult(dens, cbr)
                    }
                }
            }
            if (specimenResults.isNotEmpty()) {
                val bitmap = ChartGenerator.generateDesignCbrChart(
                    specimenResults,
                    targetDensity,
                    designCbr,
                    context
                )
                viewModel.setChartBitmap(bitmap)
            }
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

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.cbr_title), fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                actions = {
                    IconButton(onClick = {
                        val activity = context as Activity
                        RewardedAdManager.showAd(activity) {
                            isExporting = true
                            viewModel.exportToPdf(
                                onComplete = { uri ->
                                    isExporting = false
                                    val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/pdf")
                                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(pdfIntent, openReportString))
                                    } catch (_: Exception) {
                                        Toast.makeText(context, noPdfViewerFoundString, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onError = { _ ->
                                    isExporting = false
                                    Toast.makeText(context, context.getString(R.string.export_failed_generic), Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                    }, enabled = !isExporting) {
                        if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        else Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
                    }
                    IconButton(onClick = { viewModel.saveReport() }, enabled = isEnabled) {
                        Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save))
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                TestTypeSelector(
                    selectedType = uiState.testType,
                    onTypeSelected = viewModel::onTestTypeChange,
                    isEnabled = isEnabled
                )
            }

            item {
                DataPanel(title = "Test Configuration") {
                    val currentStandard = TestStandard.safeValueOf(uiState.testInfo.testStandard)
                    StandardSelector(
                        currentStandard = currentStandard,
                        onStandardChange = viewModel::onStandardChange,
                        isEnabled = isEnabled
                    )
                    val currentLoadUnit = if (uiState.testType == CbrTestType.SINGLE) uiState.singleSampleState.loadUnit else uiState.designState.loadUnit
                    LoadUnitSelector(
                        currentUnit = currentLoadUnit,
                        onUnitChange = viewModel::onLoadUnitChange,
                        isEnabled = isEnabled
                    )
                    if (currentLoadUnit == LoadUnit.DIAL) {
                        NeuralInput(
                            value = uiState.singleSampleState.provingRingFactor,
                            onValueChange = viewModel::onSingleProvingRingFactorChange,
                            label = stringResource(R.string.proving_ring_factor),
                            keyboardType = KeyboardType.Decimal,
                            isEnabled = isEnabled
                        )
                    }
                }
            }

            when (uiState.testType) {
                CbrTestType.SINGLE -> {
                    item {
                        SingleTestContent(
                            viewModel = viewModel,
                            state = uiState.singleSampleState,
                            errors = uiState.validationErrors,
                            isEnabled = isEnabled
                        )
                    }
                    if (uiState.singleSampleState.result != null) {
                        item { SingleCbrResultsSection(state = uiState.singleSampleState, chartBitmap = uiState.chartBitmap) }
                    }
                }
                CbrTestType.DESIGN -> {
                    item {
                        DesignTestContent(
                            viewModel = viewModel,
                            state = uiState.designState,
                            errors = uiState.validationErrors,
                            isEnabled = isEnabled
                        )
                    }
                    if (uiState.designState.designCbrResult != null) {
                        item { DesignCbrResultsSection(state = uiState.designState, chartBitmap = uiState.chartBitmap) }
                    }
                }
            }

            item {
                ActionButtons(
                    onCompute = viewModel::compute,
                    onLoadExample = viewModel::loadExampleData,
                    isEnabled = isEnabled
                )
            }
        }
    }
}
@Composable
fun DesignCbrResultsSection(state: DesignState, chartBitmap: Bitmap?) {
    DataPanel(title = "Design CBR Results") {
        if (state.targetDensityResult != null && state.designCbrResult != null) {
            ResultDisplay(
                title = "Target Dry Density",
                value = "${"%.3f".format(state.targetDensityResult)} g/cm³"
            )
            ResultDisplay(
                title = "Design CBR Value",
                value = "${"%.1f".format(state.designCbrResult)}%",
                isPrimary = true
            )
        }

        // Display the chart
        chartBitmap?.let {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Density-CBR Relationship", style = MaterialTheme.typography.titleMedium)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .padding(top = 8.dp)
            ) {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "Design CBR Chart",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}
@Composable
fun DesignTestContent(viewModel: CBRViewModel, state: DesignState, errors: Map<String, String>, isEnabled: Boolean) {

    val activeSpecimen = state.specimens[state.activeSpecimenIndex]

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DataPanel(title = "Proctor & Target Compaction") {
            NeuralInput(
                value = state.proctorMDD,
                onValueChange = viewModel::onProctorMDDChange,
                label = "Maximum Dry Density (g/cm³)",
                keyboardType = KeyboardType.Decimal,
                isEnabled = isEnabled,
                error = errors["proctorMDD"]
            )
            Spacer(Modifier.height(8.dp))
            NeuralInput(
                value = state.targetCompaction,
                onValueChange = viewModel::onTargetCompactionChange,
                label = "Target Compaction (%)",
                keyboardType = KeyboardType.Decimal,
                isEnabled = isEnabled,
                error = errors["targetCompaction"]
            )
        }

        TabRow(selectedTabIndex = state.activeSpecimenIndex) {
            state.specimens.forEachIndexed { index, specimen ->
                Tab(
                    selected = state.activeSpecimenIndex == index,
                    onClick = { viewModel.onSpecimenSelected(index) },
                    text = { Text("${specimen.blowCount} Blows") },
                    enabled = isEnabled
                )
            }
        }

        // Content for the active specimen
        Column {
            DataPanel(title = "Specimen ${state.activeSpecimenIndex + 1} Properties") {
                NeuralInput(
                    value = activeSpecimen.achievedDryDensity,
                    onValueChange = { viewModel.onSpecimenAchievedDryDensityChange(state.activeSpecimenIndex, it) },
                    label = "Achieved Dry Density (g/cm³)",
                    keyboardType = KeyboardType.Decimal,
                    isEnabled = isEnabled,
                    error = errors["achievedDryDensity"]
                )
                Spacer(Modifier.height(8.dp))
                NeuralInput(
                    value = activeSpecimen.moistureContent,
                    onValueChange = { viewModel.onSpecimenMoistureContentChange(state.activeSpecimenIndex, it) },
                    label = "Moisture Content (%)",
                    keyboardType = KeyboardType.Decimal,
                    isEnabled = isEnabled,
                    error = errors["moistureContent"]
                )
            }

            DataPanel(title = "Swell Test") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuralInput(
                        value = activeSpecimen.initialSwellReading,
                        onValueChange = { viewModel.onSpecimenInitialSwellReadingChange(state.activeSpecimenIndex, it) },
                        label = "Initial Reading (mm)",
                        keyboardType = KeyboardType.Decimal,
                        isEnabled = isEnabled,
                        modifier = Modifier.weight(1f)
                    )
                    NeuralInput(
                        value = activeSpecimen.finalSwellReading,
                        onValueChange = { viewModel.onSpecimenFinalSwellReadingChange(state.activeSpecimenIndex, it) },
                        label = "Final Reading (mm)",
                        keyboardType = KeyboardType.Decimal,
                        isEnabled = isEnabled,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            DataPanel(title = "Load-Penetration Data") {
                val loadUnitLabel = stringResource(state.loadUnit.displayNameResId)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuralInput(
                        value = activeSpecimen.penetrationInput,
                        onValueChange = { viewModel.onSpecimenPenetrationChange(state.activeSpecimenIndex, it) },
                        label = "Penetration (mm)",
                        keyboardType = KeyboardType.Decimal,
                        isEnabled = isEnabled,
                        modifier = Modifier.weight(1f)
                    )
                    NeuralInput(
                        value = activeSpecimen.dialReadingInput,
                        onValueChange = { viewModel.onSpecimenDialReadingChange(state.activeSpecimenIndex, it) },
                        label = loadUnitLabel,
                        keyboardType = KeyboardType.Decimal,
                        isEnabled = isEnabled,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.addSpecimenPoint() }, enabled = isEnabled) {
                        Icon(Icons.Default.AddCircle, contentDescription = "Add Point")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Data Table Header
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Penetration (mm)", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text(loadUnitLabel, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(48.dp)) // For the delete button
                }
                HorizontalDivider()

                // Data Table Rows
                activeSpecimen.points.forEach { point ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(point.penetration, modifier = Modifier.weight(1f))
                        Text(point.load, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeSpecimenPoint(point) }, enabled = isEnabled) {
                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Remove Point")
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun TestTypeSelector(selectedType: CbrTestType, onTypeSelected: (CbrTestType) -> Unit, isEnabled: Boolean) {
    SegmentedButtonRow {
        SegmentedButton(
            selected = selectedType == CbrTestType.SINGLE,
            onClick = { onTypeSelected(CbrTestType.SINGLE) },
            shape = MaterialTheme.shapes.medium,
            enabled = isEnabled
        ) {
            Text("Single Test")
        }
        SegmentedButton(
            selected = selectedType == CbrTestType.DESIGN,
            onClick = { onTypeSelected(CbrTestType.DESIGN) },
            shape = MaterialTheme.shapes.medium,
            enabled = isEnabled
        ) {
            Text("Design")
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StandardSelector(currentStandard: TestStandard, onStandardChange: (TestStandard) -> Unit, isEnabled: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (isEnabled) expanded = !expanded },
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        OutlinedTextField(
            value = currentStandard.name,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.test_standard)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = isEnabled) // Updated here
                .fillMaxWidth(),
            enabled = isEnabled
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            TestStandard.entries.forEach { standard ->
                DropdownMenuItem(
                    text = { Text(standard.name) },
                    onClick = {
                        onStandardChange(standard)
                        expanded = false
                    }
                )
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoadUnitSelector(currentUnit: LoadUnit, onUnitChange: (LoadUnit) -> Unit, isEnabled: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (isEnabled) expanded = !expanded }
    ) {
        OutlinedTextField(
            value = stringResource(currentUnit.displayNameResId),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.load_unit)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = isEnabled) // Updated here
                .fillMaxWidth(),
            enabled = isEnabled
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            LoadUnit.entries.forEach { unit ->
                DropdownMenuItem(
                    text = { Text(stringResource(unit.displayNameResId)) },
                    onClick = {
                        onUnitChange(unit)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun SingleCbrResultsSection(state: SingleSampleState, chartBitmap: Bitmap?) {
    state.result ?: return
    DataPanel(title = "CBR Results") {
        ResultDisplay(title = "Final CBR Value", value = "${"%.1f".format(state.result.finalCbrValue)}%", isPrimary = true)
        state.result.insights.forEach { insight ->
            Text(
                text = "• $insight",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (state.swellPercent != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            ResultDisplay(title = "Swell", value = "${"%.2f".format(state.swellPercent)}%")
        }

        // Display the chart
        chartBitmap?.let {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Load-Penetration Curve", style = MaterialTheme.typography.titleMedium)
            Card(modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .padding(top = 8.dp)) {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "CBR Chart",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}


@Composable
fun SingleTestContent(
    viewModel: CBRViewModel,
    state: SingleSampleState,
    errors: Map<String, String>,
    isEnabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DataPanel(title = "Sample Properties") {
            NeuralInput(
                value = state.moistureContent,
                onValueChange = viewModel::onSingleMoistureChange,
                label = "Moisture Content (%)",
                keyboardType = KeyboardType.Decimal,
                isEnabled = isEnabled,
                error = errors["moistureContent"]
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeuralInput(
                value = state.dryDensity,
                onValueChange = viewModel::onSingleDensityChange,
                label = "Dry Density (g/cm³)",
                keyboardType = KeyboardType.Decimal,
                isEnabled = isEnabled,
                error = errors["dryDensity"]
            )
        }

        DataPanel(title = "Swell Test") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = state.initialSwellReading,
                    onValueChange = viewModel::onSingleInitialSwellReadingChange,
                    label = "Initial Reading (mm)",
                    keyboardType = KeyboardType.Decimal,
                    isEnabled = isEnabled,
                    modifier = Modifier.weight(1f)
                )
                NeuralInput(
                    value = state.finalSwellReading,
                    onValueChange = viewModel::onSingleFinalSwellReadingChange,
                    label = "Final Reading (mm)",
                    keyboardType = KeyboardType.Decimal,
                    isEnabled = isEnabled,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        DataPanel(title = "Load-Penetration Data") {
            val loadUnitLabel = stringResource(state.loadUnit.displayNameResId)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = state.penetrationInput,
                    onValueChange = viewModel::onSinglePenetrationChange,
                    label = "Penetration (mm)",
                    keyboardType = KeyboardType.Decimal,
                    isEnabled = isEnabled,
                    modifier = Modifier.weight(1f)
                )
                NeuralInput(
                    value = state.dialReadingInput,
                    onValueChange = viewModel::onSingleDialReadingChange,
                    label = loadUnitLabel,
                    keyboardType = KeyboardType.Decimal,
                    isEnabled = isEnabled,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = viewModel::addSinglePoint, enabled = isEnabled) {
                    Icon(Icons.Default.AddCircle, contentDescription = "Add Point")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Data Table Header
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("Penetration (mm)", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(loadUnitLabel, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.calculated_load_kn), modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(48.dp))
            }
            HorizontalDivider()

            // Data Table Rows
            val factor = state.provingRingFactor.toDoubleOrNull() ?: 1.0
            state.points.forEach { point ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(point.penetration, modifier = Modifier.weight(1f))
                    Text(point.load, modifier = Modifier.weight(1f))
                    val calculatedLoad = remember(point.load, state.loadUnit, factor) {
                        val loadReading = point.load.toDoubleOrNull() ?: 0.0
                        when (state.loadUnit) {
                            LoadUnit.DIAL -> loadReading * factor
                            LoadUnit.KG -> loadReading * 9.80665 / 1000.0
                            LoadUnit.N -> loadReading / 1000.0
                            LoadUnit.LB -> loadReading * 4.44822 / 1000.0
                            LoadUnit.KN -> loadReading
                        }.let { "%.3f".format(it) }
                    }
                    Text(calculatedLoad, modifier = Modifier.weight(1f))

                    IconButton(onClick = { viewModel.removeSinglePoint(point) }, enabled = isEnabled) {
                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Remove Point")
                    }
                }
            }
        }
    }
}

// Helper Composables (DataPanel, SectionCard, etc.)
@Composable
fun DataPanel(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SectionCard(title: String, icon: ImageVector, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun IdentityRow(label: String, value: String, onAction: () -> Unit, actionIcon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
            Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        }
        IconButton(onClick = onAction) {
            Icon(imageVector = actionIcon, contentDescription = "Action")
        }
    }
}

@Composable
fun NeuralInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
    error: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        enabled = isEnabled,
        modifier = modifier.fillMaxWidth(),
        isError = error != null,
        supportingText = { if (error != null) Text(error) }
    )
}

@Composable
fun ActionButtons(onCompute: () -> Unit, onLoadExample: () -> Unit, isEnabled: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onLoadExample,
            enabled = isEnabled, // Corrected: Use the isEnabled flag
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text("Load Example")
        }
        Button(
            onClick = onCompute,
            enabled = isEnabled, // Corrected: Use the isEnabled flag
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text("Compute")
        }
    }
}

@Composable
fun ResultDisplay(title: String, value: String, isPrimary: Boolean = false) {
    val textStyle = if (isPrimary) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.bodyLarge
    val fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Normal
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.labelLarge)
        Text(text = value, style = textStyle, fontWeight = fontWeight, color = MaterialTheme.colorScheme.primary)
    }
}
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SegmentedButton(
    selected: Boolean,
    onClick: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape,
    enabled: Boolean,
    content: @Composable () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = shape,
        colors = if (selected) ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) else ButtonDefaults.outlinedButtonColors(),
        enabled = enabled
    ) {
        content()
    }
}

@Composable
private fun SegmentedButtonRow(
    content: @Composable () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        content()
    }
}
