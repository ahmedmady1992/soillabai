package com.example.soillab.hydrometer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.R
import com.example.soillab.data.HydrometerData
import com.example.soillab.data.HydrometerReadingPoint
import com.example.soillab.data.HydrometerResult
import com.example.soillab.data.HydrometerResultPoint
import com.example.soillab.data.HydrometerType
import com.example.soillab.di.AppViewModelProvider
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.text.DecimalFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerScreen(
    viewModel: HydrometerViewModel = viewModel(factory = AppViewModelProvider.Factory),
    projectViewModel: ProjectViewModel = viewModel(factory = AppViewModelProvider.Factory),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val data = uiState.data // اختصار للوصول إلى البيانات

    // --- منطق ربط الجسّة ---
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
    // --- نهاية منطق الربط ---

    // تحميل التقرير (يتم تمريره من MainActivity)
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.hydrometer_analysis)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.clearData() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear Data")
                    }
                    IconButton(onClick = { viewModel.saveReport() }) {
                        Icon(Icons.Default.Save, contentDescription = "Save Report")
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // --- 0. ربط الجسّة ومعلومات العينة ---
            item {
                BoreholeLinker(
                    selectedBorehole = uiState.selectedBorehole,
                    onLinkClick = { showBoreholeSelector = true },
                    onUnlinkClick = { viewModel.onBoreholeUnlink() }
                )
            }
            item {
                TestInfoSection(
                    info = uiState.testInfo,
                    onInfoChange = viewModel::onTestInfoChange,
                    isEnabled = uiState.selectedBorehole == null
                )
            }

            // --- 1. قسم الإعداد الأولي ---
            item {
                HydrometerSetupPanel(
                    data = data,
                    onDataChange = viewModel::onDataChange
                )
            }

            // --- 2. قسم القراءات ---
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp)) {
                    Text(
                        text = "2. Hydrometer Readings",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.addReading() }) {
                        Icon(Icons.Default.AddCircle, contentDescription = "Add Reading")
                    }
                }
            }

            // رؤوس جدول القراءات
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Time (min)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Text("Reading (R)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Text("Temp (°C)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(40.dp)) // For delete icon
                }
            }

            // قائمة القراءات الديناميكية
            items(data.hydrometerReadings, key = { it.id }) { reading ->
                HydrometerReadingInputRow(
                    reading = reading,
                    onValueChange = { time, r, temp ->
                        viewModel.onReadingChanged(reading.id, time, r, temp)
                    },
                    onDelete = { viewModel.removeReading(reading.id) }
                )
            }

            // --- 3. زر الحساب ---
            item {
                Button(
                    onClick = { viewModel.calculateResults() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Text("Calculate Results")
                }
            }

            // --- 4. عرض النتائج ---
            if (uiState.isCalculated && uiState.result != null) {
                item {
                    Text(
                        text = "3. Calculated Results",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                item { ResultsHeader(headers = listOf("Time", "R (corr)", "D (mm)", "% Finer")) }
                items(uiState.result!!.hydrometerResultPoints) { resultPoint ->
                    HydrometerResultRow(result = resultPoint)
                }
            }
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

    DataPanel(title = "1. Test Setup") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.soilWeight,
                onValueChange = { onDataChange(data.copy(soilWeight = it)) },
                label = "Soil Weight (Ws)"
            )
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.specificGravity,
                onValueChange = { onDataChange(data.copy(specificGravity = it)) },
                label = "Specific Gravity (Gs)"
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
                label = { Text("Hydrometer Type") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hydrometerTypeExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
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
            text = "Corrections",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.meniscusCorrection,
                onValueChange = { onDataChange(data.copy(meniscusCorrection = it)) },
                label = "Meniscus (Cm)"
            )
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.zeroCorrection,
                onValueChange = { onDataChange(data.copy(zeroCorrection = it)) },
                label = "Zero (Cz)"
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.dispersingAgentCorrection,
                onValueChange = { onDataChange(data.copy(dispersingAgentCorrection = it)) },
                label = "Dispersing (Cd)"
            )
            NeuralInput(
                modifier = Modifier.weight(1f),
                value = data.testTemperature,
                onValueChange = { onDataChange(data.copy(testTemperature = it)) },
                label = "Calib. Temp (°C)"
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
            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Delete Reading")
        }
    }
}

@Composable
fun HydrometerResultRow(result: HydrometerResultPoint) {
    val df_time = DecimalFormat("#0.0")
    val df_rc = DecimalFormat("#0.0")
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