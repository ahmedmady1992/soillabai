package com.example.soillab.sieveanalysis

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.ui.components.*
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToReportSettings: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(uiState.result) {
        if (uiState.result != null) scrollState.animateScrollTo(scrollState.maxValue)
    }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel, sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false },
            onBoreholeCreated = { borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false }
        )
    }

    if (uiState.showingCustomSpecDialog) {
        CustomSpecDialog(
            sieves = uiState.sieves.filter { it.opening > 0 },
            onDismiss = { viewModel.showCustomSpecDialog(false) },
            onSave = { name, limits -> viewModel.saveCustomSpec(name, limits) }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sieve_analysis_title)) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                actions = { IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, "Save") } }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp).verticalScroll(scrollState)
            ) {
                BoreholeLinker(uiState.selectedBorehole, { showBoreholeSelector = true }, { viewModel.onBoreholeUnlink() })
                TestInfoSection(uiState.testInfo, viewModel::onTestInfoChange, uiState.selectedBorehole == null)

                DataPanel(title = stringResource(R.string.sieve_classification_params)) {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(
                            value = stringResource(uiState.sampleType.displayNameResId),
                            onValueChange = {}, readOnly = true, label = { Text("Sample Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            SampleType.values().forEach { type ->
                                DropdownMenuItem(text = { Text(stringResource(type.displayNameResId)) }, onClick = { viewModel.onSampleTypeChange(type); expanded = false })
                            }
                        }
                    }
                    NeuralInput(uiState.parameters.initialWeight, { viewModel.onParamsChange(uiState.parameters.copy(initialWeight = it)) }, stringResource(R.string.sieve_initial_weight_g))
                    if (uiState.sampleType == SampleType.SOIL) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeuralInput(uiState.parameters.liquidLimit, { viewModel.onParamsChange(uiState.parameters.copy(liquidLimit = it)) }, stringResource(R.string.liquid_limit), Modifier.weight(1f))
                            NeuralInput(uiState.parameters.plasticLimit, { viewModel.onParamsChange(uiState.parameters.copy(plasticLimit = it)) }, stringResource(R.string.plastic_limit), Modifier.weight(1f))
                        }
                    }
                }

                DataPanel(title = stringResource(R.string.sieve_data_header)) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Text("Size", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text("Cum. Ret. (g)", Modifier.weight(1.2f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text("% Pass", Modifier.weight(1f), fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                    }
                    uiState.sieves.forEachIndexed { index, sieve ->
                        if (sieve.opening > 0) SieveInputRow(sieve, index, viewModel::updateSieveWeight)
                    }
                    uiState.sieves.find { it.name == "Pan" }?.let { pan ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text("Pan", Modifier.weight(1f))
                            Text(String.format(Locale.US, "%.1f", pan.cumulativeRetained), Modifier.weight(1.2f), textAlign = TextAlign.Center)
                            Text("0.0", Modifier.weight(1f), textAlign = TextAlign.End)
                        }
                    }
                }

                ActionButtons(onCompute = viewModel::calculate, onLoadExample = viewModel::loadExampleData)
                AnimatedVisibility(visible = uiState.result != null) { uiState.result?.let { SieveResultsSection(viewModel, uiState) } }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun SieveInputRow(sieve: Sieve, index: Int, onUpdate: (Int, String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(sieve.name, Modifier.weight(1f))
        OutlinedTextField(
            value = sieve.retainedWeight, onValueChange = { onUpdate(index, it) }, modifier = Modifier.weight(1.2f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            singleLine = true, textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center)
        )
        Text(text = String.format(Locale.US, "%.1f", sieve.percentPassing), modifier = Modifier.weight(1f), textAlign = TextAlign.End, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SieveResultsSection(viewModel: SieveAnalysisViewModel, uiState: SieveUiState) {
    uiState.result?.let { result ->
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SpecificationPanel(viewModel, uiState)
            GradationChart(result.sieves, uiState.selectedSpec)
            result.classification?.let {
                DataPanel(title = "Classification") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ResultDisplay("AASHTO", it.aashto.group, true)
                        ResultDisplay("USCS", it.uscs.groupSymbol, true)
                    }
                }
            }
            Button(onClick = { viewModel.exportReport() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Print, null); Spacer(Modifier.width(8.dp)); Text("Export PDF Report")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificationPanel(viewModel: SieveAnalysisViewModel, uiState: SieveUiState) {
    var expanded by remember { mutableStateOf(false) }
    val specs: List<Specification> = listOf(Specification("1", "AASHTO M147 Grade A", 0, listOf(SpecificationLimit(25.0, 25.0, 100f, 100f))), Specification("2", "AASHTO M147 Grade B", 0, emptyList())) + uiState.customSpecs
    DataPanel(title = stringResource(R.string.spec_compare_title)) {
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
            OutlinedTextField(
                value = uiState.selectedSpec?.name ?: stringResource(R.string.spec_select),
                onValueChange = {}, readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(text = { Text("None") }, onClick = { viewModel.updateSpec(null); expanded = false })
                specs.forEach { spec -> DropdownMenuItem(text = { Text(spec.name) }, onClick = { viewModel.updateSpec(spec); expanded = false }) }
                DropdownMenuItem(text = { Text("Create Custom...") }, onClick = { viewModel.showCustomSpecDialog(true); expanded = false })
            }
        }
    }
}

@Composable
fun CustomSpecDialog(sieves: List<Sieve>, onDismiss: () -> Unit, onSave: (String, List<SpecificationLimit>) -> Unit) {
    var name by remember { mutableStateOf("") }
    val limits = remember { mutableStateMapOf<Double, Pair<String, String>>() }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("Custom Specification") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                Spacer(Modifier.height(8.dp))
                sieves.forEach { sieve ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(sieve.name, Modifier.width(60.dp), style = MaterialTheme.typography.bodySmall)
                        val limit = limits[sieve.opening] ?: ("0" to "100")
                        OutlinedTextField(value = limit.first, onValueChange = { limits[sieve.opening] = it to limit.second }, label = { Text("Min") }, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(4.dp))
                        OutlinedTextField(value = limit.second, onValueChange = { limits[sieve.opening] = limit.first to it }, label = { Text("Max") }, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(name, limits.map { SpecificationLimit(it.key, it.key, it.value.first.toFloatOrNull() ?: 0f, it.value.second.toFloatOrNull() ?: 100f) }) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun GradationChart(sieves: List<Sieve>, spec: Specification?) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary.toArgb()
    val error = MaterialTheme.colorScheme.error.toArgb()
    val surface = MaterialTheme.colorScheme.onSurface.toArgb()
    AndroidView(
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false; setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setTouchEnabled(true); setPinchZoom(true)
                xAxis.position = XAxis.XAxisPosition.BOTTOM; xAxis.textColor = surface
                xAxis.valueFormatter = object : ValueFormatter() { override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String = "%.2f".format(10.0.pow(value.toDouble())) }
                axisLeft.textColor = surface; axisLeft.axisMinimum = 0f; axisLeft.axisMaximum = 100f; axisRight.isEnabled = false
            }
        },
        update = { chart ->
            val entries = sieves.filter { it.opening > 0.001 }.map { Entry(log10(it.opening).toFloat(), it.percentPassing.toFloat()) }.sortedBy { it.x }
            val set = LineDataSet(entries, "Gradation").apply { color = primary; setCircleColor(primary); lineWidth = 2f; circleRadius = 4f; setDrawValues(false); mode = LineDataSet.Mode.CUBIC_BEZIER }
            val dataSets = mutableListOf<ILineDataSet>(set)
            spec?.limits?.let { limits ->
                val minEntries = limits.map { Entry(log10(it.sieveOpening).toFloat(), it.minPassing) }.sortedBy { it.x }
                val maxEntries = limits.map { Entry(log10(it.sieveOpening).toFloat(), it.maxPassing) }.sortedBy { it.x }
                dataSets.add(LineDataSet(minEntries, "Min").apply { color = error; lineWidth = 1f; enableDashedLine(10f, 5f, 0f); setDrawCircles(false) })
                dataSets.add(LineDataSet(maxEntries, "Max").apply { color = error; lineWidth = 1f; enableDashedLine(10f, 5f, 0f); setDrawCircles(false) })
            }
            chart.data = LineData(dataSets); chart.invalidate()
        },
        modifier = Modifier.fillMaxWidth().height(300.dp).padding(16.dp)
    )
}