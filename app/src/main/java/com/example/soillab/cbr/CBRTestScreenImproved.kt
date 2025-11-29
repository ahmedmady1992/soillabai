
package com.example.soillab.cbr

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.reports.CBRReportRenderer
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import com.example.soillab.ui.theme.Yellow500
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRTestScreenImproved(
    viewModel: CBRViewModel,
    projectViewModel: ProjectViewModel,
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val chart = remember { mutableStateOf<LineChart?>(null) }


    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
     LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msgId ->
            msgId?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            }
        )
    }

    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            CBRDrawerContent(
                testInfo = uiState.parameters.testInfo,
                onTestInfoChange = { newInfo ->
                    viewModel.onParamsChange(uiState.parameters.copy(testInfo = newInfo))
                },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("CBR Test", fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, "Edit Header")
                        }
                        IconButton(onClick = { viewModel.saveReport() }) {
                            Icon(Icons.Default.Save, "Save")
                        }
                        IconButton(onClick = {
                            val report = viewModel.getCurrentReport()
                            if(report != null) {
                                val chartBitmap = chart.value?.chartBitmap
                                CBRReportRenderer.createPdf(context, report, projectViewModel.uiState.value.currentProject, chartBitmap)
                            } else {
                                Toast.makeText(context, "Please save the report first", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.PictureAsPdf, "Export PDF")
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                     SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                         IdentityRow(
                             label = stringResource(R.string.location_bh),
                             value = uiState.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked),
                             onAction = { viewModel.requestBoreholeLink() },
                             actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                         )
                    }
                }
                item { InputAndParametersSection(viewModel, uiState) }

                if (uiState.points.isNotEmpty()) {
                    item { DataPointsList(uiState.points, viewModel::removePoint) }
                }

                item { ActionButtons(onCompute = viewModel::computeCBR, onLoadExample = viewModel::loadExampleData) }

                if (uiState.result != null) {
                    item {
                        CbrChart(
                            points = uiState.points,
                            correctedPoints = uiState.correctedPoints,
                            onValueSelected = viewModel::onChartValueSelected,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .padding(vertical = 16.dp),
                            onChartInitialized = { chart.value = it }
                        )
                    }
                    item {
                        ResultSection(uiState.result!!, uiState.requiredCbr, viewModel::onRequiredCbrChange)
                    }
                    uiState.result?.insights?.let { insights ->
                       item { EngineeringPropertiesPanel(insights, uiState.result!!) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRDrawerContent(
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
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, "Close") }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputAndParametersSection(viewModel: CBRViewModel, uiState: CBRUiState) {
    var purposeMenuExpanded by remember { mutableStateOf(false) }

    SectionCard(title = stringResource(R.string.cbr_input_parameters), icon = Icons.Outlined.Tune) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
             ExposedDropdownMenuBox(
                expanded = purposeMenuExpanded,
                onExpandedChange = { purposeMenuExpanded = !purposeMenuExpanded }
            ) {
                OutlinedTextField(
                    value = stringResource(id = uiState.parameters.testPurpose.displayNameResId),
                    onValueChange = {}, readOnly = true,
                    label = { Text(stringResource(R.string.test_purpose_label)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = purposeMenuExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = purposeMenuExpanded, onDismissRequest = { purposeMenuExpanded = false }) {
                    TestPurpose.entries.forEach { purpose ->
                        DropdownMenuItem(
                            text = { Text(stringResource(purpose.displayNameResId)) },
                            onClick = { viewModel.onTestPurposeChange(purpose); purposeMenuExpanded = false }
                        )
                    }
                }
            }

            NeuralInput(uiState.parameters.provingRingFactor, { viewModel.onParamsChange(uiState.parameters.copy(provingRingFactor = it)) }, stringResource(R.string.proving_ring_factor))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(uiState.parameters.moistureContent, { viewModel.onParamsChange(uiState.parameters.copy(moistureContent = it)) }, stringResource(R.string.moisture_percent), Modifier.weight(1f))
                NeuralInput(uiState.parameters.dryDensity, { viewModel.onParamsChange(uiState.parameters.copy(dryDensity = it)) }, stringResource(R.string.dry_density), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(uiState.parameters.surchargeWeight, { viewModel.onParamsChange(uiState.parameters.copy(surchargeWeight = it)) }, stringResource(R.string.surcharge_kg), Modifier.weight(1f))
                NeuralInput(uiState.parameters.soakingTime, { viewModel.onParamsChange(uiState.parameters.copy(soakingTime = it)) }, stringResource(R.string.soaking_days), Modifier.weight(1f))
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NeuralInput(uiState.penetrationInput, viewModel::onPenetrationChange, stringResource(R.string.penetration_mm), Modifier.weight(1f))
                NeuralInput(uiState.dialReadingInput, viewModel::onDialReadingChange, stringResource(R.string.dial_reading), Modifier.weight(1f))
                Button(onClick = viewModel::addPoint, modifier = Modifier.padding(top = 20.dp)) {
                    Icon(Icons.Default.Add, stringResource(R.string.add_point))
                }
            }
        }
    }
}


@Composable
fun DataPointsList(points: List<CBRDataPoint>, onRemove: (CBRDataPoint) -> Unit) {
    SectionCard(title = stringResource(R.string.data_points), icon = Icons.AutoMirrored.Outlined.ListAlt) {
        Column {
            points.forEach { point ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.data_point_display, point.penetration, point.load),
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { onRemove(point) }) {
                        Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun ResultSection(result: CBRCalculationResult, requiredCbr: String, onRequiredCbrChange: (String) -> Unit) {
    val requiredCbrValue = requiredCbr.toDoubleOrNull()
    val isPass = requiredCbrValue != null && result.finalCbrValue >= requiredCbrValue
    SectionCard(title = stringResource(R.string.cbr_analysis_results), icon = Icons.Default.Analytics) {
         Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeuralInput(requiredCbr, onRequiredCbrChange, stringResource(R.string.required_cbr), Modifier.weight(1f))
            if (requiredCbrValue != null) {
                val (text, color) = if (isPass) (stringResource(R.string.pass) to Green500) else (stringResource(R.string.fail) to MaterialTheme.colorScheme.error)
                Text(text, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.background(color, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        ResultDisplayWithInfo(
            title = stringResource(R.string.final_cbr_value),
            value = "${String.format(Locale.US, "%.1f", result.finalCbrValue)} %%",
            infoTitleResId = R.string.info_final_cbr_title,
            infoContentResId = R.string.info_final_cbr_content,
            isPrimary = true,
            valueColor = MaterialTheme.colorScheme.primary
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))
        Text(stringResource(result.messageResId), color = if (result.messageResId == R.string.cbr_calc_warning_5mm) Yellow500 else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        ResultDisplay(stringResource(R.string.cbr_at_2_5), "${String.format(Locale.US, "%.1f", result.cbrAt2_5)} %%")
        ResultDisplay(stringResource(R.string.cbr_at_5_0), "${String.format(Locale.US, "%.1f", result.cbrAt5_0)} %%")
        ResultDisplay(stringResource(R.string.load_at_2_5), "${String.format(Locale.US, "%.3f", result.loadAt2_5)} kN")
        ResultDisplay(stringResource(R.string.load_at_5_0), "${String.format(Locale.US, "%.3f", result.loadAt5_0)} kN")
        ResultDisplayWithInfo(
            title = stringResource(R.string.curve_corrected),
            value = if (result.isCorrected) stringResource(R.string.yes) else stringResource(R.string.no),
            infoTitleResId = R.string.info_corrected_title,
            infoContentResId = R.string.info_corrected_content,
            valueColor = if(result.isCorrected) Yellow500 else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun EngineeringPropertiesPanel(insights: CBRInsights, result: CBRCalculationResult) {
    SectionCard(title = stringResource(R.string.cbr_engineering_properties), icon = Icons.Outlined.Science) {
        val ratingColor = try { Color(android.graphics.Color.parseColor(insights.ratingColorHex)) } catch (_: Exception) { MaterialTheme.colorScheme.primary }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.soil_quality_rating), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.weight(1f))
            Text(stringResource(insights.qualityRatingResId), style = MaterialTheme.typography.titleMedium, color = Color.Black, modifier = Modifier.background(ratingColor, MaterialTheme.shapes.medium).padding(horizontal = 12.dp, vertical = 4.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))
        ResultDisplayWithInfo(insights.estimatedResilientModulus, stringResource(R.string.est_resilient_modulus), R.string.info_mr_title, R.string.info_mr_content)
        if (insights.estimatedShearStrength != "0 - 0 kPa") {
            ResultDisplayWithInfo(insights.estimatedShearStrength, stringResource(R.string.est_shear_strength), R.string.info_su_title, R.string.info_su_content)
        }
        result.predictedKValue?.let { kValue ->
            ResultDisplayWithInfo("${String.format(Locale.US, "%.0f", kValue)} MN/m³", stringResource(R.string.est_subgrade_modulus), R.string.info_k_title, R.string.info_k_content)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))
        InsightCard(Icons.Default.Analytics, stringResource(R.string.curve_interpretation), stringResource(insights.curveInterpretationResId))
        InsightCard(Icons.Default.Checklist, stringResource(R.string.primary_recommendation), stringResource(insights.primaryRecommendationResId))
    }
}

@Composable
fun CbrChart(
    points: List<CBRDataPoint>,
    correctedPoints: List<CBRDataPoint>?,
    onValueSelected: (Entry?) -> Unit,
    modifier: Modifier = Modifier,
    onChartInitialized: (LineChart) -> Unit
) {
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val context = LocalContext.current

    AndroidView(
        factory = { ctx ->
            LineChart(ctx).apply {
                description.text = context.getString(R.string.cbr_chart_title); description.textColor = onSurfaceVariantColor.toArgb()
                axisRight.isEnabled = false; legend.textColor = onSurfaceVariantColor.toArgb()
                setBackgroundColor(Color.Transparent.toArgb()); setNoDataText(context.getString(R.string.no_data_cbr_chart)); setNoDataTextColor(onSurfaceVariantColor.toArgb())
                setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                    override fun onValueSelected(e: Entry?, h: Highlight?) { onValueSelected(e) }
                    override fun onNothingSelected() { onValueSelected(null) }
                })
                axisLeft.apply { textColor = onSurfaceVariantColor.toArgb(); gridColor = onSurfaceVariantColor.copy(alpha = 0.2f).toArgb(); axisLineColor = onSurfaceVariantColor.toArgb(); axisMinimum = 0f }
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM; textColor = onSurfaceVariantColor.toArgb(); gridColor = onSurfaceVariantColor.copy(alpha = 0.2f).toArgb(); axisLineColor = onSurfaceVariantColor.toArgb(); granularity = 1f; axisMinimum = 0f
                    val ll25 = LimitLine(2.5f, "2.5 مم").apply { lineColor = Yellow500.toArgb(); lineWidth = 1.5f; enableDashedLine(10f, 10f, 0f); textColor = Yellow500.toArgb(); labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP }
                    val ll50 = LimitLine(5.0f, "5.0 مم").apply { lineColor = Yellow500.toArgb(); lineWidth = 1.5f; enableDashedLine(10f, 10f, 0f); textColor = Yellow500.toArgb(); labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP }
                    removeAllLimitLines(); addLimitLine(ll25); addLimitLine(ll50)
                }
                onChartInitialized(this)
            }
        },
        update = { chart ->
            val originalEntries = points.map { Entry(it.penetration.toFloat(), it.load.toFloat()) }
            val originalDataSet = LineDataSet(originalEntries, context.getString(R.string.cbr_original_curve)).apply {
                lineWidth = 2f; circleRadius = 4f; setDrawValues(false); color = primaryColor.toArgb(); setCircleColor(primaryColor.toArgb())
            }
            val dataSets = mutableListOf<ILineDataSet>(originalDataSet)
            correctedPoints?.let { corrected ->
                val correctedEntries = corrected.map { p -> Entry(p.penetration.toFloat(), p.load.toFloat()) }
                val correctedDataSet = LineDataSet(correctedEntries, context.getString(R.string.cbr_corrected_curve)).apply {
                    lineWidth = 2.0f; circleRadius = 3f; setDrawValues(false); color = primaryColor.toArgb(); setCircleColor(primaryColor.toArgb()); enableDashedLine(10f, 5f, 0f)
                }
                dataSets.add(correctedDataSet)
            }
            chart.data = LineData(dataSets)
            chart.invalidate()
        },
        modifier = modifier
    )
}
