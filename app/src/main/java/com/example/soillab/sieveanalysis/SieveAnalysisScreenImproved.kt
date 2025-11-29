package com.example.soillab.sieveanalysis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import java.util.Locale
import kotlin.math.log10

// 🟢 استيراد Sieve و SieveSpecification من الحزمة الصحيحة
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveSpecification

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sieve_analysis_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.saveReport() }) {
                        Text(stringResource(R.string.save), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                BoreholeLinker(
                    selectedBorehole = uiState.selectedBorehole,
                    onLinkClick = { viewModel.requestBoreholeLink() },
                    onUnlinkClick = { viewModel.onBoreholeUnlink() }
                )
                TestInfoSection(
                    info = uiState.testInfo,
                    onInfoChange = viewModel::onTestInfoChange,
                    isEnabled = uiState.selectedBorehole == null
                )
            }

            item {
                DataPanel(title = "Parameters") {
                    NeuralInput(
                        value = uiState.parameters.initialWeight,
                        onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(initialWeight = it)) },
                        label = "Total Sample Weight (g)",
                        keyboardType = KeyboardType.Number
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = uiState.parameters.isWashed,
                            onCheckedChange = { viewModel.onParameterChange(uiState.parameters.copy(isWashed = it)) }
                        )
                        Text("Washed Sample?")
                    }
                    if (uiState.parameters.isWashed) {
                        NeuralInput(
                            value = uiState.parameters.dryWeightAfterWash,
                            onValueChange = { viewModel.onParameterChange(uiState.parameters.copy(dryWeightAfterWash = it)) },
                            label = "Dry Weight After Wash (g)"
                        )
                    }
                }
            }

            item {
                DataPanel(title = stringResource(R.string.sieve_data_header)) {
                    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(8.dp)) {
                        Text("Sieve", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text("Size(mm)", Modifier.weight(0.8f), fontWeight = FontWeight.Bold)
                        Text("Ret.(g)", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(32.dp))
                    }

                    uiState.sieves.forEach { sieve ->
                        SieveRow(
                            sieve = sieve,
                            onWeightChange = { viewModel.onSieveWeightChange(sieve.id, it) },
                            onDelete = { viewModel.removeSieve(sieve) }
                        )
                    }

                    Button(onClick = { viewModel.addSieve("New", 1.0) }) {
                        Icon(Icons.Default.Add, null)
                        Text("Add Sieve")
                    }
                }
            }

            item {
                ActionButtons(
                    onCompute = viewModel::calculate,
                    onLoadExample = viewModel::loadExampleData
                )
            }

            if (uiState.result != null) {
                item {
                    SieveResultSection(
                        result = uiState.result!!,
                        spec = uiState.selectedSpec
                    )
                }
            }
        }
    }
}

@Composable
fun SieveRow(sieve: Sieve, onWeightChange: (String) -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(sieve.name, Modifier.weight(1f))
        Text(sieve.sizeMm.toString(), Modifier.weight(0.8f))
        NeuralInput(
            value = sieve.retainedWeight,
            onValueChange = onWeightChange,
            label = "",
            modifier = Modifier.weight(1f)
        )
        if (!sieve.isPan) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
            }
        } else {
            Spacer(Modifier.width(48.dp))
        }
    }
}

@Composable
fun SieveResultSection(result: SieveCalculationResult, spec: SieveSpecification?) {
    AndroidView(
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                xAxis.setDrawGridLines(true)
                axisRight.isEnabled = false
                axisLeft.axisMinimum = 0f
                axisLeft.axisMaximum = 100f
                legend.isEnabled = true
                legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
            }
        },
        update = { chart ->
            val entries = result.sieves
                .filter { it.sizeMm > 0 }
                .map { Entry(log10(it.sizeMm).toFloat(), it.percentPassing.toFloat()) }
                .sortedBy { it.x }

            val dataSet = LineDataSet(entries, "Passing %").apply {
                color = Color.Blue.toArgb()
                lineWidth = 2f
                setDrawCircles(true)
                circleRadius = 4f
                setDrawValues(false)
            }

            chart.data = LineData(dataSet)
            chart.invalidate()
        },
        modifier = Modifier.fillMaxWidth().height(300.dp)
    )

    DataPanel(title = "Results") {
        ResultDisplay("Gravel %", String.format(Locale.US, "%.1f", result.percentGravel))
        ResultDisplay("Sand %", String.format(Locale.US, "%.1f", result.percentSand))
        ResultDisplay("Fines %", String.format(Locale.US, "%.1f", result.percentFines))
        Divider()
        ResultDisplay("Classification", result.classification?.uscs?.groupSymbol ?: "N/A", isPrimary = true)
    }
}