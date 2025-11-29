package com.example.soillab.proctor

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorScreenImproved(
    viewModel: ProctorViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current
    var isExporting by remember { mutableStateOf(false) }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let {
                Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show()
            }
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ProctorDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { newInfo ->
                    viewModel.onTestInfoChange(newInfo)
                },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { 
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.proctor_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(AppScreen.PROCTOR_TEST.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1SwrOepB9bd4ulUV-BP_sKt-w5jH-Dl7A?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, url.toUri()) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D698 / D1557")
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
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save)) }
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
                                            context.startActivity(Intent.createChooser(pdfIntent, "Open Report"))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "No PDF viewer found.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { error ->
                                        isExporting = false
                                        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        }, enabled = !isExporting && uiState.result != null) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.surface),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            IdentityRow(
                                label = stringResource(R.string.location_bh),
                                value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                                onAction = { showBoreholeSelector = true },
                                actionIcon = if (uiState.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                            )
                        }
                    }
                }
                item {
                    ProctorSetupPanel(
                        testType = uiState.testType,
                        moldWeight = uiState.moldWeight,
                        moldVolume = uiState.moldVolume,
                        specificGravity = uiState.specificGravity,
                        onTestTypeChange = viewModel::onTestTypeChange,
                        onMoldWeightChange = viewModel::onMoldWeightChange,
                        onMoldVolumeChange = viewModel::onMoldVolumeChange,
                        onSpecificGravityChange = viewModel::onSpecificGravityChange
                    )
                }
                item {
                    ProctorDataEntryPanel(
                        uiState = uiState,
                        onWetSoilMoldChange = viewModel::onWetSoilMoldChange,
                        onMoistureChange = viewModel::onMoistureChange,
                        onAddPoint = viewModel::addPoint,
                        onRemovePoint = viewModel::removePoint,
                        onShowCalculator = { viewModel.showMoistureCalculator(true) }
                    )
                }
                item {
                    ActionButtons(
                        onCompute = viewModel::calculateProctor,
                        onLoadExample = viewModel::loadExampleData
                    )
                }
                item {
                    AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                        InfoPanel(stringResource(R.string.info_awaiting_data_general))
                    }
                }
                item {
                    AnimatedVisibility(visible = uiState.result != null) {
                        uiState.result?.let { result ->
                            ProctorResultsSection(
                                result = result,
                                points = uiState.dataPoints,
                                fieldMoistureInput = uiState.fieldMoistureInput,
                                onFieldMoistureChange = viewModel::onFieldMoistureChange,
                                requiredCompactionInput = uiState.requiredCompactionInput,
                                onRequiredCompactionChange = viewModel::onRequiredCompactionChange,
                                gsValue = uiState.specificGravity
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorDrawerContent(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                IconButton(onClick = onCloseDrawer) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer))
                }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorSetupPanel(
    testType: ProctorTestType,
    moldWeight: String,
    moldVolume: String,
    specificGravity: String,
    onTestTypeChange: (ProctorTestType) -> Unit,
    onMoldWeightChange: (String) -> Unit,
    onMoldVolumeChange: (String) -> Unit,
    onSpecificGravityChange: (String) -> Unit
) {
    var testTypeExpanded by remember { mutableStateOf(false) }
    DataPanel(title = stringResource(R.string.proctor_setup_title)) {
        ExposedDropdownMenuBox(expanded = testTypeExpanded, onExpandedChange = { testTypeExpanded = !testTypeExpanded }, modifier = Modifier.padding(bottom = 8.dp)) {
            OutlinedTextField(
                value = stringResource(id = testType.displayNameResId),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.proctor_test_type_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = testTypeExpanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            ExposedDropdownMenu(expanded = testTypeExpanded, onDismissRequest = { testTypeExpanded = false }) {
                ProctorTestType.entries.forEach { type ->
                    DropdownMenuItem(text = { Text(stringResource(type.displayNameResId)) }, onClick = { onTestTypeChange(type); testTypeExpanded = false })
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = moldWeight, onValueChange = onMoldWeightChange, label = stringResource(R.string.proctor_mold_weight_g), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = moldVolume, onValueChange = onMoldVolumeChange, label = stringResource(R.string.proctor_mold_volume_cm3), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        }
        NeuralInput(value = specificGravity, onValueChange = onSpecificGravityChange, label = stringResource(R.string.proctor_specific_gravity), infoTitleResId = R.string.info_gs_title, infoContentResId = R.string.info_gs_content, keyboardType = KeyboardType.Decimal)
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
    DataPanel(title = stringResource(R.string.proctor_data_entry_title)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeuralInput(value = uiState.currentWetSoilMold, onValueChange = onWetSoilMoldChange, label = stringResource(R.string.proctor_wet_soil_mold_g), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                NeuralInput(value = uiState.currentMoisture, onValueChange = onMoistureChange, label = stringResource(R.string.proctor_moisture_content_percent), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                IconButton(onClick = onShowCalculator, modifier = Modifier.padding(top = 16.dp)) {
                    Icon(Icons.Default.Calculate, contentDescription = stringResource(R.string.proctor_mc_calculator_title))
                }
            }
        }
        Button(onClick = onAddPoint, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), enabled = uiState.currentWetSoilMold.isNotBlank() && uiState.currentMoisture.isNotBlank()) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.add_point))
        }
        if (uiState.dataPoints.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            Text(stringResource(R.string.data_points), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.heightIn(max = 200.dp)) {
                uiState.dataPoints.forEach { point ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        val mcFormatted = String.format(Locale.US, "%.1f", point.moistureContent.toDoubleOrNull() ?: 0.0)
                        val ddFormatted = String.format(Locale.US, "%.3f", point.dryDensity)
                        Text(text = "MC: $mcFormatted%, Dry Density: $ddFormatted g/cm³", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onRemovePoint(point) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProctorResultsSection(
    result: ProctorResult,
    points: List<ProctorDataPointUiModel>,
    fieldMoistureInput: String,
    onFieldMoistureChange: (String) -> Unit,
    requiredCompactionInput: String,
    onRequiredCompactionChange: (String) -> Unit,
    gsValue: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DataPanel(title = stringResource(R.string.proctor_results_title)) {
            val mddFormatted = String.format(Locale.US, "%.3f", result.maxDryDensity)
            val omcFormatted = String.format(Locale.US, "%.1f", result.optimumMoistureContent)
            val ninetyFiveFormatted = String.format(Locale.US, "%.3f", result.ninetyFivePercentMDD)
            
            ResultDisplay(title = stringResource(R.string.proctor_mdd), value = "$mddFormatted g/cm³", isPrimary = true)
            ResultDisplay(title = stringResource(R.string.proctor_omc), value = "$omcFormatted%", isPrimary = true)
            ResultDisplay(title = "95% MDD", value = "$ninetyFiveFormatted g/cm³")
        }
        ProctorChart(result = result, points = points, gs = gsValue.toDoubleOrNull() ?: 2.70, modifier = Modifier.fillMaxWidth().height(300.dp))
        FieldCompactionPanel(result = result, fieldMoistureInput = fieldMoistureInput, onFieldMoistureChange = onFieldMoistureChange, requiredCompactionInput = requiredCompactionInput, onRequiredCompactionChange = onRequiredCompactionChange)
        DataPanel(title = stringResource(R.string.prediction_panel_title)) {
            result.predictedSoakedCBR?.let { 
                val cbrFormatted = String.format(Locale.US, "%.0f", it)
                ResultDisplayWithInfo(title = stringResource(R.string.proctor_predicted_cbr), value = "~ $cbrFormatted%", infoTitleResId = R.string.info_prediction_title, infoContentResId = R.string.info_prediction_content) 
            }
            result.swellPotential?.let { ResultDisplayWithInfo(title = stringResource(R.string.proctor_swell_potential), value = it.name, infoTitleResId = R.string.info_swell_title, infoContentResId = R.string.info_swell_content) }
        }
    }
}

@Composable
fun FieldCompactionPanel(
    result: ProctorResult,
    fieldMoistureInput: String,
    onFieldMoistureChange: (String) -> Unit,
    requiredCompactionInput: String,
    onRequiredCompactionChange: (String) -> Unit
) {
    DataPanel(title = stringResource(R.string.proctor_field_sim_title)) {
        NeuralInput(value = fieldMoistureInput, onValueChange = onFieldMoistureChange, label = stringResource(R.string.proctor_field_mc_percent), keyboardType = KeyboardType.Decimal)
        result.achievableDryDensity?.let { 
            val densityFormatted = String.format(Locale.US, "%.3f", it)
            ResultDisplay(title = stringResource(R.string.proctor_achievable_density), value = "$densityFormatted g/cm³", valueColor = MaterialTheme.colorScheme.secondary) 
        }
        Spacer(Modifier.height(8.dp))
        NeuralInput(value = requiredCompactionInput, onValueChange = onRequiredCompactionChange, label = stringResource(R.string.proctor_required_compaction), keyboardType = KeyboardType.Decimal)
        result.compactionBand?.let { (minVal, maxVal) -> 
            val minFormatted = String.format(Locale.US, "%.1f", minVal)
            val maxFormatted = String.format(Locale.US, "%.1f", maxVal)
            ResultDisplay(title = stringResource(R.string.proctor_acceptable_mc_range), value = "$minFormatted% - $maxFormatted%", valueColor = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
fun ProctorChart(result: ProctorResult, points: List<ProctorDataPointUiModel>, gs: Double, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    AndroidView(
        factory = {
            LineChart(context).apply {
                description.text = "Compaction Curve"; description.textColor = onSurfaceVariant.toArgb(); setBackgroundColor(Color.Transparent.toArgb()); setNoDataText("No data for chart."); setNoDataTextColor(onSurfaceVariant.toArgb())
                xAxis.apply { textColor = onSurfaceVariant.toArgb(); position = XAxis.XAxisPosition.BOTTOM; isGranularityEnabled = true; axisMinimum = 0f; axisMaximum = 30f }
                axisLeft.apply { textColor = onSurfaceVariant.toArgb() }
                axisRight.isEnabled = false
                legend.apply { textColor = onSurfaceVariant.toArgb(); verticalAlignment = Legend.LegendVerticalAlignment.TOP; horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER; orientation = Legend.LegendOrientation.HORIZONTAL; setDrawInside(false) }
            }
        },
        update = { chart ->
            val curveEntries = result.fittedCurvePoints.map { Entry(it.mc, it.dd) }
            val curveDataSet = LineDataSet(curveEntries, "Compaction Curve").apply { color = primaryColor.toArgb(); lineWidth = 2.5f; setDrawCircles(false); setDrawValues(false) }
            val pointEntries = points.map { Entry(it.moistureContent.toFloatOrNull() ?: 0f, it.dryDensity.toFloat()) }
            val pointDataSet = LineDataSet(pointEntries, "Data Points").apply { color = primaryColor.toArgb(); setCircleColor(primaryColor.toArgb()); circleRadius = 4f; setDrawValues(false); lineWidth = 0f }
            val zavEntries = result.zavCurvePoints.map { Entry(it.mc, it.dd) }
            val zavDataSet = LineDataSet(zavEntries, "ZAV Curve (Gs=%.2f)".format(gs)).apply { color = secondaryColor.toArgb(); lineWidth = 1.5f; enableDashedLine(10f, 5f, 0f); setDrawCircles(false); setDrawValues(false) }
            chart.axisLeft.removeAllLimitLines()
            val mddLine = LimitLine(result.maxDryDensity, "MDD").apply { lineColor = primaryColor.toArgb(); lineWidth = 1f; enableDashedLine(10f, 5f, 0f); textColor = primaryColor.toArgb(); labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP }
            chart.axisLeft.addLimitLine(mddLine)
            chart.xAxis.removeAllLimitLines()
            val omcLine = LimitLine(result.optimumMoistureContent, "OMC").apply { lineColor = primaryColor.toArgb(); lineWidth = 1f; enableDashedLine(10f, 5f, 0f); textColor = primaryColor.toArgb(); labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP }
            chart.xAxis.addLimitLine(omcLine)
            chart.data = LineData(mutableListOf<ILineDataSet>(curveDataSet, pointDataSet, zavDataSet))
            val minY = (points.minOfOrNull { it.dryDensity } ?: 1.5).toFloat() * 0.95f
            val maxY = (result.zavCurvePoints.maxOfOrNull { it.dd } ?: 2.4f) * 1.05f
            chart.axisLeft.axisMinimum = minY; chart.axisLeft.axisMaximum = maxY
            chart.invalidate()
        },
        modifier = modifier
    )
}
