package com.example.soillab.sieveanalysis

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.SampleType
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.Project
import com.example.soillab.project.Borehole
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import android.graphics.Typeface
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.launch
import java.util.*
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToAddSpec: () -> Unit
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
    var showAddSieveDialog by remember { mutableStateOf(false) }
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    var isExporting by remember { mutableStateOf(false) }

    if (showAddSieveDialog) {
        AddSieveDialog(
            onDismiss = { showAddSieveDialog = false },
            onSieveAdded = { name, size ->
                viewModel.addSieve(name, size)
                showAddSieveDialog = false
            }
        )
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
            SieveDrawerContent(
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
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.SieveAnalysis(
                            classification = res.classification?.aashto?.groupName ?: context.getString(R.string.unknown_aashto),
                            gravel = res.percentGravel,
                            sand = res.percentSand,
                            fines = res.percentFines,
                            cu = res.cu,
                            cc = res.cc,
                            sieveData = uiState.sieves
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
                                    Text(stringResource(R.string.sieve_analysis_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.SIEVE_ANALYSIS.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                                }
                                IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, null) }
                                IconButton(onClick = {
                                    val activity = context as Activity
                                    RewardedAdManager.showAd(activity) {
                                        isExporting = true
                                        viewModel.exportToPdf(
                                            onComplete = { uri ->
                                                isExporting = false
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/pdf")
                                                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                }
                                                context.startActivity(Intent.createChooser(intent, context.getString(R.string.open_report)))
                                            },
                                            onError = { isExporting = false }
                                        )
                                    }
                                }, enabled = !isExporting) {
                                    if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    else Icon(Icons.Default.PictureAsPdf, null)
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
                        0 -> InfoTab(uiState, { showBoreholeSelector = true }, { viewModel.onParameterChange(it) }, { viewModel.onSampleTypeChanged(it) })
                        1 -> DataEntryTab(uiState, viewModel, { showAddSieveDialog = true }, onNavigateToAddSpec)
                        2 -> ResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun InfoTab(
    state: SieveUiState,
    onLinkBorehole: () -> Unit,
    onParamChange: (ClassificationParameters) -> Unit,
    onTypeChange: (SampleType) -> Unit
) {
    val notLinked = stringResource(R.string.not_linked)
    
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            onClick = onLinkBorehole,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary,
                    RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.borehole_linked), style = MaterialTheme.typography.labelSmall)
                    Text(state.testInfo.boreholeNo.ifEmpty { notLinked }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Icon(
                    imageVector = if (state.boreholeId.isNullOrEmpty()) Icons.Default.Link else Icons.Default.LinkOff,
                    contentDescription = "Toggle Link",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        SectionCard(title = stringResource(R.string.physical_params_label), icon = Icons.Outlined.Tune) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SegmentedControl(
                    label = stringResource(R.string.sample_type_label),
                    options = listOf(stringResource(R.string.sample_type_soil), stringResource(R.string.sample_type_aggregate)),
                    selectedIndex = if (state.parameters.sampleType == SampleType.SOIL) 0 else 1,
                    onOptionSelected = { onTypeChange(if (it == 0) SampleType.SOIL else SampleType.AGGREGATE) }
                )

                SegmentedControl(
                    label = stringResource(R.string.weighing_method_label),
                    options = listOf(stringResource(R.string.weighing_method_individual), stringResource(R.string.weighing_method_cumulative)),
                    selectedIndex = if (state.parameters.weighingMethod == WeighingMethod.INDIVIDUAL) 0 else 1,
                    onOptionSelected = { onParamChange(state.parameters.copy(weighingMethod = if(it == 0) WeighingMethod.INDIVIDUAL else WeighingMethod.CUMULATIVE)) }
                )

                NeuralInput(
                    value = state.parameters.initialWeight,
                    onValueChange = { onParamChange(state.parameters.copy(initialWeight = it)) },
                    label = stringResource(R.string.initial_weight_label),
                    keyboardType = KeyboardType.Decimal
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.parameters.isWashed, onCheckedChange = { onParamChange(state.parameters.copy(isWashed = it)) })
                    Text(stringResource(R.string.washed_sample_question))
                }

                if (state.parameters.isWashed) {
                    NeuralInput(
                        value = state.parameters.dryWeightAfterWash,
                        onValueChange = { onParamChange(state.parameters.copy(dryWeightAfterWash = it)) },
                        label = stringResource(R.string.dry_weight_after_wash_label),
                        keyboardType = KeyboardType.Decimal
                    )
                }
            }
        }

        // Advanced Classification Data (LL/PI)
        if (state.parameters.sampleType == SampleType.SOIL) {
            SectionCard(
                title = stringResource(R.string.soil_consistency_title),
                icon = Icons.Outlined.Architecture
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val requiresConsistency = (state.result?.percentFines ?: 0.0) > 5.0
                    
                    if (requiresConsistency) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PriorityHigh, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.consistency_hint), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        NeuralInput(
                            value = state.parameters.liquidLimit,
                            onValueChange = { onParamChange(state.parameters.copy(liquidLimit = it)) },
                            label = stringResource(R.string.ll_label),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        NeuralInput(
                            value = state.parameters.plasticLimit,
                            onValueChange = { onParamChange(state.parameters.copy(plasticLimit = it)) },
                            label = stringResource(R.string.pl_label),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("PI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            val pi = state.parameters.getPI()
                            Text(
                                if (pi > 0) String.format("%.1f", pi) else "NP",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DataEntryTab(
    state: SieveUiState,
    viewModel: SieveAnalysisViewModel,
    onAddSieve: () -> Unit,
    onAddCustomSpec: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = stringResource(R.string.spec_select), icon = Icons.Outlined.Assignment) {
                var expanded by remember { mutableStateOf(false) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = state.selectedSpec?.name ?: stringResource(R.string.select_specification_default),
                            onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                        )
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.spec_none)) }, onClick = { viewModel.onSpecSelected(null); expanded = false })
                            state.availableSpecs.forEach { spec ->
                                DropdownMenuItem(text = { Text(spec.name) }, onClick = { viewModel.onSpecSelected(spec); expanded = false })
                            }
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text(stringResource(R.string.spec_custom)) }, onClick = { onAddCustomSpec(); expanded = false }, leadingIcon = { Icon(Icons.Default.Add, null) })
                        }
                    }
                    IconButton(
                        onClick = { viewModel.loadExampleData() },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.Bolt, stringResource(R.string.load_example_sieve), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            Text(stringResource(R.string.sieve_data_header), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(state.sieves) { sieve ->
            SieveInputRow(
                sieve = sieve,
                method = state.parameters.weighingMethod,
                onWeightChange = { viewModel.onSieveWeightChange(sieve.id, it) },
                onDelete = { viewModel.removeSieve(sieve.id) }
            )
        }

        item {
            Button(
                onClick = onAddSieve,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.add_new_sieve))
            }
        }
    }
}

@Composable
fun ResultsTab(state: SieveUiState) {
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
            AnalysisResultsSection(state.result, state.sieves, state.selectedSpec)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSieveDialog(onDismiss: () -> Unit, onSieveAdded: (String, Double) -> Unit) {
    val standardSieves = listOf(
        "3\"" to 75.0, "2\"" to 50.0, "1 1/2\"" to 37.5, "1\"" to 25.0,
        "3/4\"" to 19.0, "1/2\"" to 12.5, "3/8\"" to 9.5,
        "No. 4" to 4.75, "No. 8" to 2.36, "No. 10" to 2.0, "No. 16" to 1.18,
        "No. 20" to 0.85, "No. 30" to 0.60, "No. 40" to 0.425, "No. 50" to 0.30,
        "No. 60" to 0.25, "No. 80" to 0.18, "No. 100" to 0.15, "No. 200" to 0.075
    )

    var selectedIndex by remember { mutableIntStateOf(0) }
    var customName by remember { mutableStateOf("") }
    var customSize by remember { mutableStateOf("") }
    var isCustom by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_new_sieve), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !isCustom, onClick = { isCustom = false })
                    Text(stringResource(R.string.standard_sieve_label))
                    Spacer(Modifier.width(16.dp))
                    RadioButton(selected = isCustom, onClick = { isCustom = true })
                    Text(stringResource(R.string.custom_sieve_label))
                }

                if (!isCustom) {
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedTextField(
                            value = standardSieves[selectedIndex].first,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.select_sieve_label)) },
                            trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            standardSieves.forEachIndexed { index, (name, _) ->
                                DropdownMenuItem(text = { Text(name) }, onClick = { selectedIndex = index; expanded = false })
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text(stringResource(R.string.designation_hint)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customSize,
                        onValueChange = { customSize = it },
                        label = { Text(stringResource(R.string.size_mm_hint)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (isCustom) {
                    val size = customSize.toDoubleOrNull() ?: 0.0
                    if (customName.isNotEmpty() && size > 0) {
                        onSieveAdded(customName, size)
                    }
                } else {
                    val (name, size) = standardSieves[selectedIndex]
                    onSieveAdded(name, size)
                }
            }) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun SieveDrawerContent(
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

@Composable
fun SegmentedControl(label: String, options: List<String>, selectedIndex: Int, onOptionSelected: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline)
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)) {
            options.forEachIndexed { index, title ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { onOptionSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(title, color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun SieveInputRow(sieve: SieveUiModel, method: WeighingMethod, onWeightChange: (String) -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(sieve.name, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                if (!sieve.isPan) Text(stringResource(R.string.sieve_size_mm, sieve.sizeMm), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }

            NeuralInput(
                value = sieve.retainedWeight,
                onValueChange = onWeightChange,
                modifier = Modifier.width(120.dp),
                label = if(method == WeighingMethod.CUMULATIVE) stringResource(R.string.weighing_method_cumulative) else stringResource(R.string.weighing_method_individual)
            )

            Spacer(Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.pass_pct_col), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                Text(
                    stringResource(R.string.percent_value_format, sieve.percentPassing),
                    fontWeight = FontWeight.Bold,
                    color = if(sieve.percentPassing < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            if (!sieve.isPan) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun AnalysisResultsSection(result: SieveResult, sieves: List<SieveUiModel>, spec: SieveSpecification?) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.classification_results), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            if (result.errorPercent > 1.0) {
                 Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(stringResource(R.string.error_pct_label) + ": ${String.format("%.2f", result.errorPercent)}%", modifier = Modifier.padding(6.dp), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.labelSmall)
                 }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.uscs_label), style = MaterialTheme.typography.labelMedium)
                    Text(result.classification?.uscs?.groupSymbol ?: "N/A", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                }
                VerticalDivider(Modifier.height(50.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.aashto_label), style = MaterialTheme.typography.labelMedium)
                    Text(result.classification?.aashto?.groupName ?: "N/A", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                SieveGraphProfessional(sieves, spec, result)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)) {
                Box(Modifier.padding(12.dp)) { ResultMetric(stringResource(R.string.gravel), "${String.format(Locale.US, "%.1f", result.percentGravel)}%") }
            }
            Surface(Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)) {
                Box(Modifier.padding(12.dp)) { ResultMetric(stringResource(R.string.sand), "${String.format(Locale.US, "%.1f", result.percentSand)}%") }
            }
            Surface(Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)) {
                Box(Modifier.padding(12.dp)) { ResultMetric(stringResource(R.string.fines), "${String.format(Locale.US, "%.1f", result.percentFines)}%") }
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp)) {
                 Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    ParamInfo("Cu", result.cu?.let { String.format("%.2f", it) } ?: "-")
                    ParamInfo("Cc", result.cc?.let { String.format("%.2f", it) } ?: "-")
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    ParamInfo("D60", result.d60?.let { String.format("%.2f", it) } ?: "-")
                    ParamInfo("D30", result.d30?.let { String.format("%.2f", it) } ?: "-")
                    ParamInfo("D10", result.d10?.let { String.format("%.2f", it) } ?: "-")
                }
            }
        }
    }
}

@Composable
fun ResultMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
    }
}

@Composable
fun ParamInfo(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SieveGraphProfessional(sieves: List<SieveUiModel>, spec: SieveSpecification?, result: SieveResult?) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val specColor = android.graphics.Color.parseColor("#4CAF50")
    
    val mainEntries by remember(sieves) {
        derivedStateOf {
            sieves.filter { it.sizeMm > 0 && it.percentPassing >= 0 }
                .sortedByDescending { it.sizeMm }
                .map { Entry(-log10(it.sizeMm.toFloat()), it.percentPassing.toFloat()) }
        }
    }

    val upperLimitEntries by remember(spec) {
        derivedStateOf {
            spec?.limits?.map { limit -> Entry(-log10(limit.sizeMm.toFloat()), limit.maxPassing.toFloat()) }
                ?.sortedBy { e -> e.x } ?: emptyList()
        }
    }

    val lowerLimitEntries by remember(spec) {
        derivedStateOf {
            spec?.limits?.map { limit -> Entry(-log10(limit.sizeMm.toFloat()), limit.minPassing.toFloat()) }
                ?.sortedBy { e -> e.x } ?: emptyList()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            LineChart(context).apply {
                description.isEnabled = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setNoDataText(context.getString(R.string.no_data_available))
                
                marker = com.example.soillab.ui.components.CustomChartMarker(context, R.layout.chart_marker_view)
                
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    textColor = onSurfaceVariantColor.toArgb()
                    gridColor = onSurfaceVariantColor.copy(alpha = 0.1f).toArgb()
                    setLabelCount(6, true)
                    valueFormatter = object : ValueFormatter() {
                        val sieveLabels = mapOf(
                            -log10(75.0f) to "3\"", -log10(50.0f) to "2\"", -log10(37.5f) to "1.5\"", 
                            -log10(25.0f) to "1\"", -log10(19.0f) to "3/4\"", -log10(12.5f) to "1/2\"", 
                            -log10(9.5f) to "3/8\"", -log10(4.75f) to "No.4", -log10(2.0f) to "No.10", 
                            -log10(0.425f) to "No.40", -log10(0.075f) to "No.200"
                        )
                        private var lastLabelX = -1000f

                        override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String {
                            // Collision Detection: Don't draw labels if they are too close to each other
                            if (abs(value - lastLabelX) < 0.15f) return ""
                            
                            val entry = sieveLabels.entries.find { abs(it.key - value) < 0.05f }
                            val label = entry?.value ?: String.format(Locale.ROOT, "%.2f", 10f.pow(-value))
                            
                            lastLabelX = value
                            return label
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
                setTouchEnabled(true)
                setPinchZoom(true)
            }
        },
        update = { chart ->
            if (mainEntries.isEmpty()) {
                chart.clear()
                return@AndroidView
            }

            chart.axisLeft.removeAllLimitLines()
            val dataSets = mutableListOf<ILineDataSet>()

            // 2. Main Gradation Curve
            val dataSet = LineDataSet(mainEntries, chart.context.getString(R.string.gradation_label)).apply {
                color = primaryColor.toArgb()
                lineWidth = 3.5f
                setCircleColor(primaryColor.toArgb())
                circleRadius = 4f
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            dataSets.add(dataSet)
            
            // 3. Spec Limits
            if (upperLimitEntries.isNotEmpty() && lowerLimitEntries.isNotEmpty()) {
                val specLabel = chart.context.getString(R.string.spec_limits_label)
                dataSets.add(LineDataSet(upperLimitEntries, specLabel).apply {
                    color = specColor
                    lineWidth = 1.5f
                    enableDashedLine(10f, 10f, 0f)
                    setDrawCircles(false)
                    setDrawValues(false)
                })
                dataSets.add(LineDataSet(lowerLimitEntries, specLabel).apply {
                    color = specColor
                    lineWidth = 1.5f
                    enableDashedLine(10f, 10f, 0f)
                    setDrawCircles(false)
                    setDrawValues(false)
                })
            }

            chart.xAxis.axisMinimum = mainEntries.first().x - 0.1f
            chart.xAxis.axisMaximum = mainEntries.last().x + 0.1f

            chart.data = LineData(dataSets)
            chart.invalidate()
        }
    )
}




