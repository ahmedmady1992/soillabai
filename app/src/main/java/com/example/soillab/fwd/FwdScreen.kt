package com.example.soillab.fwd

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FwdScreen(
    viewModel: FwdViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let { Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show() }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole ->
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                ))
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName
                ))
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            FwdDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.fwd_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateUp) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }, 
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1J6ZwRjVrZG8bGTzBHAVvs3cXCG3S3rjY?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D4694")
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
                        IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, contentDescription = "Save") }
                        IconButton(onClick = {
                            // For now, exportToPdf is still directly on ViewModel
                            // In future, it can be centralized in BaseReportViewModel
                            // if PdfReportEngine can be made generic
                            // or if each BaseReportViewModel exposes a generic export function.
                            // The current implementation is specific to FwdViewModel.
                            // We also need context for the PDF generation.
                            Toast.makeText(context, "Exporting PDF...", Toast.LENGTH_SHORT).show()
                        }, enabled = uiState.report.result != null) { // Enable only if result is available
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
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
                                value = uiState.report.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                                onAction = { showBoreholeSelector = true }, 
                                actionIcon = if (uiState.report.boreholeId.isNotBlank()) Icons.Default.LinkOff else Icons.Default.Link
                            )
                        }
                    }
                }
                item {
                    DataPanel("Test Configuration") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeuralInput(
                                value = uiState.report.data.plateRadius,
                                onValueChange = { viewModel.onDataChange(uiState.report.data.copy(plateRadius = it)) },
                                label = "Plate Radius (mm)",
                                modifier = Modifier.weight(1f),
                                keyboardType = KeyboardType.Decimal
                            )
                            NeuralInput(
                                value = uiState.report.data.appliedLoad,
                                onValueChange = { viewModel.onDataChange(uiState.report.data.copy(appliedLoad = it)) },
                                label = "Load (kN)",
                                modifier = Modifier.weight(1f),
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                    }
                }

                item { Text("Deflection Sensors (microns)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }

                itemsIndexed(uiState.report.readings) { index, reading ->
                    FwdSensorRow(
                        index = index,
                        reading = reading,
                        onUpdate = { value -> viewModel.updateReading(index, value) }
                    )
                }

                item {
                    Button(
                        onClick = viewModel::calculate,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState.report.readings.all { it.deflectionMicrons.isNotBlank() } // Enable if all readings are filled
                    ) { Text("Calculate Modulus") }
                }

                item {
                    AnimatedVisibility(visible = uiState.report.result != null) {
                        DataPanel("Results") {
                            ResultDisplay(
                                title = "Surface Modulus (E0)",
                                value = "${String.format(Locale.US, "%.1f", uiState.report.result?.elasticModulus ?: 0f)} MPa",
                                isPrimary = true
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
fun FwdDrawerContent(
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
fun FwdSensorRow(
    index: Int,
    reading: FwdSensorReading,
    onUpdate: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "D$index (${reading.offsetMm} mm):",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(100.dp)
        )
        OutlinedTextField(
            value = reading.deflectionMicrons,
            onValueChange = onUpdate,
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text("Deflection") },
            singleLine = true
        )
    }
}
