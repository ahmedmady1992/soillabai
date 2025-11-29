package com.example.soillab.resilientmodulus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import kotlinx.coroutines.launch
import java.util.*
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResilientScreen(
    viewModel: ResilientViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)


    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            ResilientDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.resilient_modulus_test), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = { viewModel.saveReport() }) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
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
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            IdentityRow(
                                label = stringResource(R.string.location_bh),
                                value = uiState.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked),
                                onAction = { viewModel.requestBoreholeLink() },
                                actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                            )
                        }
                    }
                }
                item {
                    SampleParametersPanel(
                        uiState = uiState,
                        onSampleHeightChange = { h -> viewModel.onDimsChange(h, uiState.sampleDiameter) },
                        onSampleDiameterChange = { d -> viewModel.onDimsChange(uiState.sampleHeight, d) },
                        onTestTypeChange = viewModel::onTestTypeChange
                    )
                }

                item {
                    SequenceDataPanel(
                        sequences = uiState.sequences,
                        onDeformationChange = viewModel::onSequenceUpdate
                    )
                }

                item {
                    ActionButtons(
                        onCompute = viewModel::calculate,
                        onLoadExample = viewModel::loadExampleData
                    )
                }

                if (uiState.result != null) {
                    item {
                        ResultsPanel(result = uiState.result!!)
                    }
                }
            }

            if (uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResilientDrawerContent(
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

            OutlinedTextField(
                value = testInfo.sampleNo,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleNo = it)) },
                label = { Text(stringResource(R.string.sample_no)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.depth,
                onValueChange = { onTestInfoChange(testInfo.copy(depth = it)) },
                label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.sampleDescription,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleDescription = it)) },
                label = { Text(stringResource(R.string.sample_description)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.testDate,
                onValueChange = { onTestInfoChange(testInfo.copy(testDate = it)) },
                label = { Text(stringResource(R.string.test_date)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.testedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(testedBy = it)) },
                label = { Text(stringResource(R.string.tested_by)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.checkedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(checkedBy = it)) },
                label = { Text(stringResource(R.string.checked_by)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SampleParametersPanel(
    uiState: ResilientModulusUiState,
    onSampleHeightChange: (String) -> Unit,
    onSampleDiameterChange: (String) -> Unit,
    onTestTypeChange: (ModulusTestType) -> Unit
) {
    var testTypeExpanded by remember { mutableStateOf(false) }

    DataPanel(title = stringResource(R.string.mr_setup_title)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                value = uiState.sampleHeight,
                onValueChange = onSampleHeightChange,
                label = stringResource(R.string.mr_sample_height),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Number
            )
            NeuralInput(
                value = uiState.sampleDiameter,
                onValueChange = onSampleDiameterChange,
                label = stringResource(R.string.mr_sample_diameter),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Number
            )
        }

        ExposedDropdownMenuBox(
            expanded = testTypeExpanded,
            onExpandedChange = { testTypeExpanded = !testTypeExpanded },
            modifier = Modifier.padding(top = 8.dp)
        ) {
            OutlinedTextField(
                value = if (uiState.testType == ModulusTestType.SUBGRADE)
                    stringResource(R.string.mr_type_subgrade)
                else stringResource(R.string.mr_type_base),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.mr_test_type_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = testTypeExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors()
            )
            ExposedDropdownMenu(
                expanded = testTypeExpanded,
                onDismissRequest = { testTypeExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.mr_type_subgrade)) },
                    onClick = {
                        onTestTypeChange(ModulusTestType.SUBGRADE)
                        testTypeExpanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.mr_type_base)) },
                    onClick = {
                        onTestTypeChange(ModulusTestType.BASE_AGGREGATE)
                        testTypeExpanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun SequenceDataPanel(
    sequences: List<ModulusTestPoint>,
    onDeformationChange: (Int, String) -> Unit
) {
    DataPanel(title = stringResource(R.string.mr_sequence_title)) {
        // نستخدم Column عادي بدلاً من LazyColumn داخل ScrollView لتجنب مشاكل التمرير المتداخل
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            sequences.forEachIndexed { index, sequence ->
                key(sequence.sequenceNo) { // مهم للأداء
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), shape = MaterialTheme.shapes.small)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.mr_sequence_label, sequence.sequenceNo),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ResultDisplay(
                                title = stringResource(R.string.mr_confining_stress),
                                value = "${sequence.confiningStress} kPa",
                                modifier = Modifier.weight(1f)
                            )
                            ResultDisplay(
                                title = stringResource(R.string.mr_cyclic_stress),
                                value = "${sequence.cyclicStress} kPa",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        NeuralInput(
                            value = sequence.resilientDeformation_mm,
                            onValueChange = { onDeformationChange(index, it) },
                            label = stringResource(R.string.mr_resilient_deformation),
                            modifier = Modifier.padding(top = 8.dp),
                            keyboardType = KeyboardType.Number
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResultsPanel(result: ResilientModulusResult) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DataPanel(title = stringResource(R.string.mr_results_title)) {
            ResultDisplay(
                title = stringResource(R.string.mr_k1),
                value = String.format(Locale.US, "%.0f", result.k1),
                isPrimary = true
            )
            ResultDisplay(
                title = stringResource(R.string.mr_k2),
                value = String.format(Locale.US, "%.3f", result.k2),
                isPrimary = true
            )
            ResultDisplay(
                title = stringResource(R.string.mr_r_squared),
                value = String.format(Locale.US, "%.3f", result.rSquared)
            )
            ResultDisplay(
                title = stringResource(R.string.mr_equation),
                value = "Mr = ${String.format(Locale.US, "%.0f", result.k1)} * (θ)^${String.format(Locale.US, "%.3f", result.k2)}"
            )
        }

        MrChart(result = result)
    }
}

@Composable
fun MrChart(result: ResilientModulusResult, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    AndroidView(
        factory = {
            LineChart(context).apply {
                description.text = context.getString(R.string.mr_chart_title)
                description.textColor = onSurfaceVariant.toArgb()
                setBackgroundColor(Color.Transparent.toArgb())
                setNoDataText("No data for chart.")
                setNoDataTextColor(onSurfaceVariant.toArgb())

                xAxis.apply {
                    textColor = onSurfaceVariant.toArgb()
                    position = XAxis.XAxisPosition.BOTTOM
                    isGranularityEnabled = true
                    valueFormatter = object : ValueFormatter() {
                        override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String {
                            return String.format(Locale.US, "%.0f", 10f.pow(value))
                        }
                    }
                }
                axisLeft.apply {
                    textColor = onSurfaceVariant.toArgb()
                    valueFormatter = object : ValueFormatter() {
                        override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String {
                            return String.format(Locale.US, "%.0f", 10f.pow(value))
                        }
                    }
                }
                axisRight.isEnabled = false
                legend.textColor = onSurfaceVariant.toArgb()
                legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
                legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            }
        },
        update = { chart ->
            val pointEntries = result.calculatedPoints.mapNotNull {
                if(it.bulkStress_kPa > 0 && it.mr_MPa > 0) {
                    Entry(log10(it.bulkStress_kPa.toFloat()), log10(it.mr_MPa.toFloat()))
                } else null
            }

            if (pointEntries.isNotEmpty()) {
                val pointDataSet = LineDataSet(pointEntries, context.getString(R.string.mr_chart_points)).apply {
                    color = primaryColor.toArgb()
                    setCircleColor(primaryColor.toArgb())
                    circleRadius = 4f
                    setDrawValues(false)
                    lineWidth = 0f
                }

                val minLogTheta = pointEntries.minOfOrNull { it.x } ?: 0f
                val maxLogTheta = pointEntries.maxOfOrNull { it.x } ?: 1f

                val logK1 = log10(result.k1.toFloat())
                val k2 = result.k2.toFloat()

                val lineEntries = listOf(
                    Entry(minLogTheta, logK1 + k2 * minLogTheta),
                    Entry(maxLogTheta, logK1 + k2 * maxLogTheta)
                )

                val lineDataSet = LineDataSet(lineEntries, context.getString(R.string.mr_chart_fit_line)).apply {
                    color = primaryColor.toArgb()
                    lineWidth = 2f
                    enableDashedLine(10f, 5f, 0f)
                    setDrawCircles(false)
                    setDrawValues(false)
                }

                val dataSets = mutableListOf<ILineDataSet>(pointDataSet, lineDataSet)
                chart.data = LineData(dataSets)
                chart.invalidate()
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp)
            .padding(vertical = 16.dp)
    )
}