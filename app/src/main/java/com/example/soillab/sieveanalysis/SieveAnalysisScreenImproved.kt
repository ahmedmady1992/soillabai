package com.example.soillab.sieveanalysis

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.IdentityRow
import com.example.soillab.ui.components.NeuralInput
import com.example.soillab.ui.components.SectionCard
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToAddSpec: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showAddSieveDialog by remember { mutableStateOf(false) }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect {
            showBoreholeSelector = true
        }
    }

    var isExporting by remember { mutableStateOf(false) }
    val openReportString = stringResource(R.string.open_report)
    val noPdfViewerFoundString = stringResource(R.string.no_pdf_viewer_found)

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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SieveDrawerContent(
                testInfo = state.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.sieve_analysis_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save)) }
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
                                        context.startActivity(Intent.createChooser(intent, openReportString))
                                    } catch (_: Exception) {
                                        Toast.makeText(context, noPdfViewerFoundString, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onError = { _ ->
                                    isExporting = false
                                    Toast.makeText(context, context.getString(R.string.export_failed_generic), Toast.LENGTH_LONG).show()
                                }
                            )
                        }, enabled = !isExporting) {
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
                                value = state.selectedBorehole?.boreholeName ?: state.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                                onAction = {
                                    if (state.selectedBorehole == null) {
                                        viewModel.requestBoreholeLink()
                                    } else {
                                        viewModel.onBoreholeUnlink()
                                    }
                                },
                                actionIcon = if (state.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                            )
                            
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeuralInput(
                                    value = state.testInfo.sampleNo,
                                    onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(sampleNo = it)) },
                                    label = stringResource(R.string.sample_no),
                                    modifier = Modifier.weight(1f)
                                )
                                NeuralInput(
                                    value = state.testInfo.depth,
                                    onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(depth = it)) },
                                    label = stringResource(R.string.borehole_depth_m_label),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            
                            NeuralInput(
                                value = state.testInfo.sampleDescription,
                                onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(sampleDescription = it)) },
                                label = stringResource(R.string.sample_description),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item {
                    CollapsibleSection(title = stringResource(R.string.parameters_label), icon = Icons.Outlined.Tune) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SegmentedControl(
                                label = stringResource(R.string.sample_type_label),
                                options = listOf(stringResource(R.string.sample_type_soil), stringResource(R.string.sample_type_aggregate)),
                                selectedIndex = if (state.parameters.sampleType == SampleType.SOIL) 0 else 1,
                                onOptionSelected = { viewModel.onSampleTypeChanged(if (it == 0) SampleType.SOIL else SampleType.AGGREGATE) }
                            )

                            SegmentedControl(
                                label = stringResource(R.string.weighing_method_label),
                                options = listOf(stringResource(R.string.weighing_method_individual), stringResource(R.string.weighing_method_cumulative)),
                                selectedIndex = if (state.parameters.weighingMethod == WeighingMethod.INDIVIDUAL) 0 else 1,
                                onOptionSelected = { viewModel.onParameterChange(state.parameters.copy(weighingMethod = if (it == 0) WeighingMethod.INDIVIDUAL else WeighingMethod.CUMULATIVE)) }
                            )

                            NeuralInput(
                                value = state.parameters.initialWeight,
                                onValueChange = { viewModel.onParameterChange(state.parameters.copy(initialWeight = it)) },
                                label = stringResource(R.string.sieve_initial_weight_g),
                                keyboardType = KeyboardType.Decimal
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = state.parameters.isWashed, onCheckedChange = { viewModel.onParameterChange(state.parameters.copy(isWashed = it)) })
                                Text(stringResource(R.string.washed_sample_question), style = MaterialTheme.typography.bodyMedium)
                            }

                            if (state.parameters.isWashed) {
                                NeuralInput(
                                    value = state.parameters.dryWeightAfterWash,
                                    onValueChange = { viewModel.onParameterChange(state.parameters.copy(dryWeightAfterWash = it)) },
                                    label = stringResource(R.string.dry_weight_after_wash_g),
                                    keyboardType = KeyboardType.Decimal
                                )
                            }

                            if (state.parameters.sampleType == SampleType.SOIL) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NeuralInput(
                                        value = state.parameters.liquidLimit,
                                        onValueChange = { viewModel.onParameterChange(state.parameters.copy(liquidLimit = it)) },
                                        label = stringResource(R.string.liquid_limit_abbr),
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    NeuralInput(
                                        value = state.parameters.plasticLimit,
                                        onValueChange = { viewModel.onParameterChange(state.parameters.copy(plasticLimit = it)) },
                                        label = stringResource(R.string.plastic_limit_abbr),
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SectionCard(title = stringResource(R.string.spec_select), icon = Icons.AutoMirrored.Outlined.Assignment) {
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedTextField(
                                value = state.selectedSpec?.name ?: stringResource(R.string.select_specification_default),
                                onValueChange = {}, readOnly = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                            )
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.fillMaxWidth(0.9f)) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.spec_none)) }, onClick = { viewModel.onSpecSelected(null); expanded = false })
                                state.availableSpecs.forEach { spec ->
                                    DropdownMenuItem(text = { Text(spec.name) }, onClick = { viewModel.onSpecSelected(spec); expanded = false })
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.spec_custom), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
                                    onClick = { onNavigateToAddSpec(); expanded = false },
                                    leadingIcon = { Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary) }
                                )
                            }
                        }
                    }
                }

                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.sieve_data_header), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { viewModel.loadExampleData() }) { Text(stringResource(R.string.load_example_btn)) }
                    }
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
                    OutlinedButton(
                        onClick = { showAddSieveDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.add_sieve_btn))
                    }
                }

                if (state.result != null) {
                    item { AnalysisResultsSection(state.result!!, state.sieves, state.selectedSpec) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSieveDialog(onDismiss: () -> Unit, onSieveAdded: (String, Double) -> Unit) {
    val standardSieves = listOf(
        "3\"" to 75.0, "2\"" to 50.0, "1 1/2\"" to 37.5, "1\"" to 25.0,
        "3/4\"" to 19.0, "1/2\"" to 12.5, "3/8\"" to 9.5,
        "#4" to 4.75, "#8" to 2.36, "#10" to 2.0, "#16" to 1.18,
        "#20" to 0.85, "#30" to 0.60, "#40" to 0.425, "#50" to 0.30,
        "#60" to 0.25, "#100" to 0.15, "#200" to 0.075
    )

    var selectedIndex by remember { mutableIntStateOf(0) }
    var customName by remember { mutableStateOf("") }
    var customSize by remember { mutableStateOf("") }
    var isCustom by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_sieve_btn), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !isCustom, onClick = { isCustom = false })
                    Text("Standard Sieve")
                    Spacer(Modifier.width(16.dp))
                    RadioButton(selected = isCustom, onClick = { isCustom = true })
                    Text("Custom")
                }

                if (!isCustom) {
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedTextField(
                            value = standardSieves[selectedIndex].first,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Sieve") },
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
                        label = { Text("Designation (e.g. #4)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customSize,
                        onValueChange = { customSize = it },
                        label = { Text("Size (mm)") },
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
                Text(stringResource(R.string.add_sieve_btn))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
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

            Text("Project Identification (Editable)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = testInfo.projectName, 
                onValueChange = { onTestInfoChange(testInfo.copy(projectName = it)) },
                label = { Text("Project Name") }, 
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.clientName, 
                onValueChange = { onTestInfoChange(testInfo.copy(clientName = it)) },
                label = { Text("Client") }, 
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.location, 
                onValueChange = { onTestInfoChange(testInfo.copy(location = it)) },
                label = { Text("Location") }, 
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.boreholeNo, 
                onValueChange = { onTestInfoChange(testInfo.copy(boreholeNo = it)) },
                label = { Text("Borehole No") }, 
                modifier = Modifier.fillMaxWidth()
            )
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Stakeholders", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

            OutlinedTextField(
                value = testInfo.consultant,
                onValueChange = { onTestInfoChange(testInfo.copy(consultant = it)) },
                label = { Text("Consultant") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.contractor,
                onValueChange = { onTestInfoChange(testInfo.copy(contractor = it)) },
                label = { Text("Contractor") },
                modifier = Modifier.fillMaxWidth()
            )
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Administrative", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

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

@Composable
fun CollapsibleSection(title: String, icon: ImageVector, content: @Composable () -> Unit) {
    var isExpanded by remember { mutableStateOf(true) }
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Icon(if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
            }
            AnimatedVisibility(visible = isExpanded) {
                Column(Modifier.padding(top = 16.dp)) { content() }
            }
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
fun SieveInputRow(sieve: Sieve, method: WeighingMethod, onWeightChange: (String) -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(0.9f)) {
                Text(sieve.name, fontWeight = FontWeight.ExtraBold)
                if (!sieve.isPan) Text(stringResource(R.string.sieve_size_mm, sieve.sizeMm), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }

            NeuralInput(
                value = sieve.retainedWeight,
                onValueChange = onWeightChange,
                modifier = Modifier.weight(1.5f),
                label = if(method == WeighingMethod.CUMULATIVE) stringResource(R.string.cumul_g_label) else stringResource(R.string.ret_g_label)
            )

            Column(Modifier.weight(0.9f).padding(start = 8.dp), horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.pass_pct_col), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                Text(
                    stringResource(R.string.percent_value_format, sieve.percentPassing),
                    fontWeight = FontWeight.Bold,
                    color = if(sieve.percentPassing < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            if (!sieve.isPan) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun AnalysisResultsSection(result: SieveCalculationResult, sieves: List<Sieve>, spec: SieveSpecification?) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text(stringResource(R.string.results_analysis_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)

        if (!result.isPassingQualityControl) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.quality_alert_material_loss, String.format(Locale.ROOT, "%.2f", result.errorPercent)), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.uscs_label), style = MaterialTheme.typography.labelMedium)
                        Text(result.classification?.uscs?.groupSymbol ?: stringResource(R.string.not_available_abbr), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                    }
                    VerticalDivider(Modifier.height(40.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.aashto_label), style = MaterialTheme.typography.labelMedium)
                        Text(result.classification?.aashto?.groupName ?: stringResource(R.string.not_available_abbr), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                    }
                }
                if (result.classification?.customCommentary?.isNotEmpty() == true) {
                    Spacer(Modifier.height(12.dp))
                    Text(result.classification.customCommentary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(Modifier.fillMaxSize().padding(12.dp)) {
                SieveGraphProfessional(sieves, spec)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultMetricCard(stringResource(R.string.gravel_pct), stringResource(R.string.percent_value_format, result.percentGravel), Modifier.weight(1f))
            ResultMetricCard(stringResource(R.string.sand_pct), stringResource(R.string.percent_value_format, result.percentSand), Modifier.weight(1f))
            ResultMetricCard(stringResource(R.string.fines_pct), stringResource(R.string.percent_value_format, result.percentFines), Modifier.weight(1f))
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp)) {
                 Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    ParamInfo(stringResource(R.string.cu_abbr), result.cu?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "-")
                    ParamInfo(stringResource(R.string.cc_abbr), result.cc?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "-")
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    ParamInfo(stringResource(R.string.d60_abbr), result.d60?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "-")
                    ParamInfo("D30", result.d30?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "-")
                    ParamInfo(stringResource(R.string.d10_abbr), result.d10?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "-")
                }
            }
        }
    }
}

@Composable
fun ResultMetricCard(label: String, value: String, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun ParamInfo(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SieveGraphProfessional(sieves: List<Sieve>, spec: SieveSpecification?) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false
                setBackgroundColor(Color.Transparent.toArgb())
                setNoDataText(ctx.getString(R.string.no_data_available))
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    textColor = onSurfaceVariantColor.toArgb()
                    gridColor = onSurfaceVariantColor.copy(alpha = 0.1f).toArgb()
                    setLabelCount(6, true)
                    valueFormatter = object : ValueFormatter() {
                        override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String {
                            return String.format(Locale.ROOT, "%.2f", 10f.pow(-value))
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
            val validSieves = sieves.filter { it.sizeMm > 0 && it.percentPassing >= 0 }.sortedByDescending { it.sizeMm }
            if (validSieves.isEmpty()) {
                chart.clear()
                return@AndroidView
            }

            val entries = validSieves.map { Entry(-log10(it.sizeMm.toFloat()), it.percentPassing.toFloat()) }
            val dataSet = LineDataSet(entries, chart.context.getString(R.string.gradation_label)).apply {
                color = primaryColor.toArgb()
                lineWidth = 3f
                setCircleColor(primaryColor.toArgb())
                circleRadius = 4f
                setDrawValues(false)
                mode = LineDataSet.Mode.LINEAR
            }

            val dataSets = mutableListOf<ILineDataSet>(dataSet)
            spec?.let {
                val upperLimitEntries = it.limits.map { limit -> Entry(-log10(limit.sizeMm.toFloat()), limit.maxPassing.toFloat()) }.sortedBy { e -> e.x }
                val lowerLimitEntries = it.limits.map { limit -> Entry(-log10(limit.sizeMm.toFloat()), limit.minPassing.toFloat()) }.sortedBy { e -> e.x }

                dataSets.add(LineDataSet(upperLimitEntries, chart.context.getString(R.string.upper_limit_label)).apply {
                    color = tertiaryColor.toArgb()
                    lineWidth = 1.5f
                    enableDashedLine(10f, 10f, 0f)
                    setDrawCircles(false)
                    setDrawValues(false)
                })
                dataSets.add(LineDataSet(lowerLimitEntries, chart.context.getString(R.string.lower_limit_label)).apply {
                    color = tertiaryColor.toArgb()
                    lineWidth = 1.5f
                    enableDashedLine(10f, 10f, 0f)
                    setDrawCircles(false)
                    setDrawValues(false)
                })
            }

            val maxSieveSize = validSieves.first().sizeMm.toFloat()
            val minSieveSize = validSieves.last().sizeMm.toFloat()
            chart.xAxis.axisMinimum = -log10(maxSieveSize) - 0.1f
            chart.xAxis.axisMaximum = -log10(minSieveSize) + 0.1f

            chart.data = LineData(dataSets)
            chart.invalidate()
        }
    )
}