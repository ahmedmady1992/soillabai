package com.example.soillab.hydrometer

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.BoreholeLinker
import com.example.soillab.ui.components.DataPanel
import com.example.soillab.ui.components.NeuralInput
import com.example.soillab.ui.components.TestInfoSection
import kotlinx.coroutines.launch
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerScreen(
    viewModel: HydrometerViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val data = uiState.data
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var isExporting by remember { mutableStateOf(false) }

    // --- User Messages ---
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
    
    // --- Borehole Linking Logic ---
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect {
            showBoreholeSelector = true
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

    // --- Load Report ---
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    // --- UI Structure ---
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
                    title = { Text(stringResource(id = R.string.hydrometer_analysis), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = { viewModel.saveReport() }) {
                            Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save))
                        }
                        IconButton(
                            onClick = {
                                isExporting = true
                                viewModel.exportToPdf(
                                    onComplete = { uri ->
                                        isExporting = false
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        }
                                        try {
                                            context.startActivity(Intent.createChooser(intent, context.getString(R.string.open_report)))
                                        } catch (e: Exception) {
                                            Toast.makeText(context, context.getString(R.string.no_pdf_viewer_found), Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { error ->
                                        isExporting = false
                                        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            enabled = !isExporting
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            } else {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item { Spacer(Modifier.height(8.dp)) }
                
                item {
                    BoreholeLinker(
                        selectedBorehole = uiState.selectedBorehole,
                        onLinkClick = { showBoreholeSelector = true },
                        onUnlinkClick = { viewModel.onBoreholeUnlink() }
                    )
                }
                
                item {
                    HydrometerSetupPanel(
                        data = data,
                        onDataChange = viewModel::onDataChange
                    )
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp)) {
                        Text(
                            text = stringResource(R.string.hydrometer_readings),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.addReading() }) {
                            Icon(Icons.Default.AddCircle, contentDescription = "Add Reading", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.time_min), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                        Text(stringResource(R.string.reading_r), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                        Text(stringResource(R.string.temperature_c), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(40.dp))
                    }
                }

                items(data.hydrometerReadings, key = { it.id }) { reading ->
                    HydrometerReadingInputRow(
                        reading = reading,
                        onValueChange = { time, r, temp ->
                            viewModel.onReadingChanged(reading.id, time, r, temp)
                        },
                        onDelete = { viewModel.removeReading(reading.id) }
                    )
                }
                
                item {
                    Button(
                        onClick = { viewModel.calculateResults() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.calculate_results))
                    }
                }

                if (uiState.isCalculated && uiState.result != null) {
                    item {
                        Text(
                            text = stringResource(R.string.calculated_results),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    item { ResultsHeader(headers = listOf(stringResource(R.string.time), stringResource(R.string.r_corr), stringResource(R.string.d_mm), stringResource(R.string.percent_finer))) }
                    items(uiState.result!!.hydrometerResultPoints) { resultPoint ->
                        HydrometerResultRow(result = resultPoint)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerDrawerContent(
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
fun HydrometerSetupPanel(
    data: HydrometerData,
    onDataChange: (HydrometerData) -> Unit
) {
    var hydrometerTypeExpanded by remember { mutableStateOf(false) }

    DataPanel(title = stringResource(R.string.test_setup)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.soilWeight,
                onValueChange = { onDataChange(data.copy(soilWeight = it)) },
                label = stringResource(R.string.soil_weight_ws)
            )
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.specificGravity,
                onValueChange = { onDataChange(data.copy(specificGravity = it)) },
                label = stringResource(R.string.specific_gravity_gs)
            )
        }

        ExposedDropdownMenuBox(
            expanded = hydrometerTypeExpanded,
            onExpandedChange = { hydrometerTypeExpanded = !hydrometerTypeExpanded },
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = data.hydrometerType.name,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.hydrometer_type)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hydrometerTypeExpanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            ExposedDropdownMenu(
                expanded = hydrometerTypeExpanded,
                onDismissRequest = { hydrometerTypeExpanded = false }
            ) {
                HydrometerType.values().forEach { type ->
                    DropdownMenuItem(
                        text = { Text(type.name) },
                        onClick = {
                            onDataChange(data.copy(hydrometerType = type))
                            hydrometerTypeExpanded = false
                        }
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.corrections),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.meniscusCorrection,
                onValueChange = { onDataChange(data.copy(meniscusCorrection = it)) },
                label = stringResource(R.string.meniscus_cm)
            )
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.zeroCorrection,
                onValueChange = { onDataChange(data.copy(zeroCorrection = it)) },
                label = stringResource(R.string.zero_cz)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.dispersingAgentCorrection,
                onValueChange = { onDataChange(data.copy(dispersingAgentCorrection = it)) },
                label = stringResource(R.string.dispersing_cd)
            )
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.testTemperature,
                onValueChange = { onDataChange(data.copy(testTemperature = it)) },
                label = stringResource(R.string.calib_temp_c)
            )
        }
    }
}


@Composable
fun HydrometerReadingInputRow(
    reading: HydrometerReadingPoint,
    onValueChange: (String, String, String) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = reading.elapsedTime,
            onValueChange = { onValueChange(it, reading.hydrometerReading, reading.temperature) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = reading.hydrometerReading,
            onValueChange = { onValueChange(reading.elapsedTime, it, reading.temperature) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = reading.temperature,
            onValueChange = { onValueChange(reading.elapsedTime, reading.hydrometerReading, it) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Delete Reading", tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun HydrometerResultRow(result: HydrometerResultPoint) {
    val df_time = DecimalFormat("#0.0")
    val df_rc = DecimalFormat("#0.G")
    val df_d = DecimalFormat("#0.0000")
    val df_p = DecimalFormat("#0.0")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = df_time.format(result.reading.elapsedTime.toDoubleOrNull() ?: 0.0), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text(text = df_rc.format(result.correctedReading), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text(text = df_d.format(result.particleDiameter), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text(text = df_p.format(result.percentFiner), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
    }
}

@Composable
fun ResultsHeader(headers: List<String>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        headers.forEach { header ->
            Text(
                text = header,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}